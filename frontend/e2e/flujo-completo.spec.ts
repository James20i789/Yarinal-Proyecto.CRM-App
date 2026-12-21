import { expect, test, type APIResponse } from '@playwright/test';

interface ImportacionCsvResponse {
  validasOCreadas: number;
  errores: number;
  filas: Array<{ leadId: number | null; estado: string }>;
}

interface ConversionLeadResponse {
  contactoId: number;
  empresaId: number;
  contactoCreado: boolean;
  empresaCreada: boolean;
}

interface TableroKanbanResponse {
  pipelineId: number;
  columnas: Array<{
    etapa: { id: number; nombre: string };
  }>;
}

interface OportunidadResponse {
  id: number;
  nombre: string;
}

interface ProductoPageResponse {
  content: Array<{
    id: number;
    nombre: string;
    variantes: Array<{ id: number; sku: string }>;
  }>;
}

interface AlmacenResponse {
  id: number;
  codigo: string;
}

interface CotizacionResponse {
  id: number;
  codigoDocumento: string;
  estado: string;
  total: number;
}

interface PedidoResponse {
  id: number;
  codigoDocumento: string;
  estado: string;
  total: number;
  lineas: Array<{ id: number; cantidad: number }>;
}

interface EntregaVentaResponse {
  id: number;
  codigoDocumento: string;
  estadoPedidoActualizado: string;
}

interface FacturaResponse {
  id: number;
  codigoDocumento: string;
  estado: string;
  total: number;
  saldo: number;
}

interface PagoResponse {
  id: number;
  montoAplicado: number;
  montoRecibido: number;
  vuelto: number;
  saldoRestanteFactura: number;
}

interface DashboardComercialResponse {
  kpis: {
    totalLeads: number;
    leadsConvertidos: number;
    ventasConfirmadasTotal: number;
  };
}

interface DashboardCobranzaResponse {
  kpis: {
    totalCobradoPeriodo: number;
  };
  cobrosPorMetodoPago: Array<{ metodoPago: string; montoRecibidoTotal: number }>;
}

async function leerJsonOk<T>(resp: APIResponse, contexto: string): Promise<T> {
  if (!resp.ok()) {
    const cuerpo = await resp.text();
    throw new Error(`Fallo ${contexto} (HTTP ${resp.status()}): ${cuerpo}`);
  }
  return (await resp.json()) as T;
}

test.describe('Flujo E2E completo de negocio (M1 a M12)', () => {
  test('login -> importar lead CSV -> convertir -> pipeline -> cotizacion -> pedido -> entrega -> factura -> pago -> reportes', async ({
    page,
    request,
  }) => {
    const sufijo = Date.now().toString().slice(-6);
    const emailLead = `e2e.${sufijo}@cliente-yarinal.pe`;
    const rucEmpresa = `2060${sufijo}1`;

    // 1. Login real en la SPA Angular y obtencion del token emitido por el backend
    await page.goto('/login');
    await expect(page.getByRole('heading', { name: /Yarinal CRM/i })).toBeVisible();

    const loginResponsePromise = page.waitForResponse(
      (res) => res.url().includes('/api/v1/auth/login') && res.request().method() === 'POST'
    );
    await page.locator('#login-username').fill('admin');
    await page.locator('#login-password').fill('YarinalDemo2026!');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();

    const loginRes = await loginResponsePromise;
    expect(loginRes.status()).toBe(200);
    const loginJson = (await loginRes.json()) as { accessToken: string };
    expect(loginJson.accessToken).toBeTruthy();

    await expect(page).toHaveURL(/\/dashboard/);

    const authHeaders = {
      Authorization: `Bearer ${loginJson.accessToken}`,
      'Content-Type': 'application/json',
    };

    // 2. Importar lead por CSV (M1)
    const csvContenido = [
      'nombres,apellidos,email,telefono,empresa,cargo,fuente',
      `Lucia,Quispe E2E,${emailLead},+51988${sufijo},Corporacion E2E ${sufijo} S.A.C.,Gerente de Compras,WEB`,
    ].join('\n');

    const importResp = await request.post('/api/v1/leads/importar', {
      headers: authHeaders,
      data: {
        contenidoCsv: csvContenido,
        delimitador: ',',
        mapeoColumnas: {
          nombres: 'nombres',
          apellidos: 'apellidos',
          email: 'email',
          telefono: 'telefono',
          empresaNombre: 'empresa',
          cargo: 'cargo',
          fuente: 'fuente',
        },
        fuentePorDefecto: 'WEB',
        asignarRoundRobin: false,
        omitirDuplicados: false,
      },
    });
    const importado = await leerJsonOk<ImportacionCsvResponse>(importResp, 'importacion CSV de lead');
    expect(importado.validasOCreadas).toBe(1);
    expect(importado.errores).toBe(0);
    const leadId = importado.filas[0]?.leadId;
    expect(leadId).toBeTruthy();

    // Verificar en UI que el lead importado aparece en la bandeja M1
    await page.locator('a[href="/leads"]').first().click();
    await expect(page).toHaveURL(/\/leads/);
    await expect(page.getByText(emailLead).first()).toBeVisible();

    // 3. Calificar (NUEVO -> CONTACTADO -> CALIFICADO) y convertir lead atomicamente a Contacto + Empresa
    await leerJsonOk(
      await request.patch(`/api/v1/leads/${leadId}/estado`, {
        headers: authHeaders,
        data: { estado: 'CONTACTADO', motivo: 'Contacto inicial E2E' },
      }),
      'lead a CONTACTADO'
    );
    await leerJsonOk(
      await request.patch(`/api/v1/leads/${leadId}/estado`, {
        headers: authHeaders,
        data: { estado: 'CALIFICADO', motivo: 'Calificado en flujo E2E' },
      }),
      'lead a CALIFICADO'
    );
    const conversion = await leerJsonOk<ConversionLeadResponse>(
      await request.post(`/api/v1/leads/${leadId}/convertir`, {
        headers: authHeaders,
        data: {
          crearEmpresa: true,
          empresaRazonSocial: `Corporacion E2E ${sufijo} S.A.C.`,
          empresaRuc: rucEmpresa,
          empresaRubro: 'Tecnologia',
          rolEnEmpresa: 'Gerente de Compras',
          cicloVidaContacto: 'OPORTUNIDAD',
          notasConversion: 'Conversion atomica verificada por Playwright',
        },
      }),
      'conversion atomica de lead'
    );
    expect(conversion.contactoId).toBeGreaterThan(0);
    expect(conversion.empresaId).toBeGreaterThan(0);

    // 4. Crear oportunidad en Pipeline (M3) y verificar en el Tablero Kanban
    const kanban = await leerJsonOk<TableroKanbanResponse>(
      await request.get('/api/v1/oportunidades/kanban', { headers: authHeaders }),
      'lectura de kanban'
    );
    const primeraEtapaId = kanban.columnas[0]?.etapa.id;
    expect(primeraEtapaId).toBeTruthy();

    const vigencia = new Date(Date.now() + 15 * 24 * 3600 * 1000).toISOString().slice(0, 10);
    const nombreOportunidad = `Proyecto Hardware POS E2E ${sufijo}`;
    const oportunidad = await leerJsonOk<OportunidadResponse>(
      await request.post('/api/v1/oportunidades', {
        headers: authHeaders,
        data: {
          nombre: nombreOportunidad,
          pipelineId: kanban.pipelineId,
          etapaId: primeraEtapaId,
          contactoId: conversion.contactoId,
          empresaId: conversion.empresaId,
          leadOrigenId: leadId,
          monto: 1500.0,
          moneda: 'PEN',
          fechaCierreEsp: vigencia,
          notas: 'Oportunidad creada en prueba E2E Playwright',
        },
      }),
      'creacion de oportunidad'
    );
    expect(oportunidad.id).toBeGreaterThan(0);

    await page.locator('a[href="/pipeline"]').first().click();
    await expect(page).toHaveURL(/\/pipeline/);
    await expect(page.getByText(nombreOportunidad).first()).toBeVisible();

    // Localizar variante almacenable con stock semilla (POS-LEC-2D-USB) y almacen principal
    const productos = await leerJsonOk<ProductoPageResponse>(
      await request.post('/api/v1/catalogo/productos/buscar', {
        headers: authHeaders,
        data: { page: 0, size: 20 },
      }),
      'busqueda de productos'
    );
    const varianteConStock = productos.content
      .flatMap((p) => p.variantes)
      .find((v) => v.sku === 'POS-LEC-2D-USB');
    expect(varianteConStock).toBeTruthy();

    const almacenes = await leerJsonOk<AlmacenResponse[]>(
      await request.get('/api/v1/inventario/almacenes', { headers: authHeaders }),
      'listado de almacenes'
    );
    const almacenPrincipal = almacenes.find((a) => a.codigo === 'ALM-PRI') ?? almacenes[0];
    const almacenId = almacenPrincipal?.id;
    expect(almacenId).toBeTruthy();

    // 5. Crear cotizacion (M9), enviarla, aceptarla y convertirla a pedido
    const cotizacion = await leerJsonOk<CotizacionResponse>(
      await request.post('/api/v1/ventas/cotizaciones', {
        headers: authHeaders,
        data: {
          contactoId: conversion.contactoId,
          empresaId: conversion.empresaId,
          oportunidadId: oportunidad.id,
          moneda: 'PEN',
          fechaVigencia: vigencia,
          descuentoGlobalPct: 0,
          observaciones: `Cotizacion E2E ${sufijo}`,
          lineas: [
            {
              varianteId: varianteConStock!.id,
              cantidad: 2,
              descuentoPct: 0,
            },
          ],
        },
      }),
      'creacion de cotizacion'
    );
    expect(cotizacion.estado).toBe('BORRADOR');

    await leerJsonOk(
      await request.patch(`/api/v1/ventas/cotizaciones/${cotizacion.id}/estado?estado=ENVIADA`, {
        headers: authHeaders,
      }),
      'cotizacion a ENVIADA'
    );
    await leerJsonOk(
      await request.patch(`/api/v1/ventas/cotizaciones/${cotizacion.id}/estado?estado=ACEPTADA`, {
        headers: authHeaders,
      }),
      'cotizacion a ACEPTADA'
    );

    // 6. Convertir a pedido, confirmar (reserva stock) y entregar (descuenta stock)
    const pedido = await leerJsonOk<PedidoResponse>(
      await request.post(`/api/v1/ventas/cotizaciones/${cotizacion.id}/convertir-pedido`, {
        headers: authHeaders,
        data: {
          almacenId,
          observaciones: `Pedido E2E ${sufijo}`,
        },
      }),
      'conversion cotizacion a pedido'
    );
    expect(pedido.estado).toBe('BORRADOR');

    const pedidoConfirmado = await leerJsonOk<PedidoResponse>(
      await request.post(`/api/v1/ventas/pedidos/${pedido.id}/confirmar`, {
        headers: authHeaders,
      }),
      'confirmacion de pedido'
    );
    expect(pedidoConfirmado.estado).toBe('CONFIRMADO');

    // 7. Registrar entrega total del pedido
    const entrega = await leerJsonOk<EntregaVentaResponse>(
      await request.post(`/api/v1/ventas/pedidos/${pedido.id}/entregar`, {
        headers: authHeaders,
        data: {
          observaciones: `Entrega E2E ${sufijo}`,
          lineas: pedidoConfirmado.lineas.map((l) => ({
            pedidoLineaId: l.id,
            cantidadEntregar: l.cantidad,
          })),
        },
      }),
      'entrega de pedido'
    );
    expect(entrega.estadoPedidoActualizado).toBe('ENTREGADO');

    await page.locator('a[href="/ventas"]').first().click();
    await expect(page).toHaveURL(/\/ventas/);
    await expect(page.getByText(pedido.codigoDocumento).first()).toBeVisible();

    // 8. Emitir comprobante interno (M10) desde el pedido entregado
    const factura = await leerJsonOk<FacturaResponse>(
      await request.post('/api/v1/facturacion/facturas', {
        headers: authHeaders,
        data: {
          pedidoId: pedido.id,
          observaciones: `Factura E2E ${sufijo}`,
        },
      }),
      'emision de factura interna'
    );
    expect(factura.estado).toBe('EMITIDA');
    expect(factura.saldo).toBeCloseTo(factura.total, 2);

    // 9. Registrar pago mixto (TRANSFERENCIA + EFECTIVO con vuelto exacto)
    const mitad = Number((factura.total / 2).toFixed(2));
    const restoConVuelto = Number((factura.total - mitad + 10).toFixed(2));
    const pago = await leerJsonOk<PagoResponse>(
      await request.post(`/api/v1/facturacion/facturas/${factura.id}/pagos`, {
        headers: authHeaders,
        data: {
          observaciones: `Pago mixto E2E ${sufijo}`,
          detalles: [
            { metodo: 'TRANSFERENCIA', monto: mitad, referencia: `OP-E2E-${sufijo}` },
            { metodo: 'EFECTIVO', monto: restoConVuelto, referencia: 'CAJA-E2E' },
          ],
        },
      }),
      'registro de pago mixto'
    );
    expect(pago.vuelto).toBeCloseTo(10, 2);
    expect(pago.saldoRestanteFactura).toBeCloseTo(0, 2);

    await page.locator('a[href="/facturacion"]').first().click();
    await expect(page).toHaveURL(/\/facturacion/);
    await expect(page.getByText(factura.codigoDocumento).first()).toBeVisible();

    // 10. Verificar reportes SQL (M12) reflejando las operaciones del flujo completo
    const comercial = await leerJsonOk<DashboardComercialResponse>(
      await request.get('/api/v1/reportes/comercial', { headers: authHeaders }),
      'reporte comercial SQL'
    );
    expect(comercial.kpis.totalLeads).toBeGreaterThanOrEqual(3);
    expect(comercial.kpis.leadsConvertidos).toBeGreaterThanOrEqual(1);

    const cobranza = await leerJsonOk<DashboardCobranzaResponse>(
      await request.get('/api/v1/reportes/cobranza', { headers: authHeaders }),
      'reporte cobranza SQL'
    );
    expect(cobranza.kpis.totalCobradoPeriodo).toBeGreaterThanOrEqual(factura.total);

    await page.locator('a[href="/reportes"]').first().click();
    await expect(page).toHaveURL(/\/reportes/);
    await expect(page.getByRole('heading', { name: /Reportes/i }).first()).toBeVisible();
  });
});
