import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import {
  DashboardCobranzaResponse,
  DashboardComercialResponse,
  DashboardInventarioResponse,
  PlantillaCorreoItem,
  ReglaAutomatizacionItem,
  ReglaEjecucionItem,
} from '../../core/models/automatizacion-reporte.models';
import { MENU_NAVEGACION, filtrarMenuPorPermisos } from '../../layout/menu.config';
import { AutomatizacionReglasComponent } from './automatizacion/automatizacion-reglas.component';
import { ReporteCobranzaComponent } from './cobranza/reporte-cobranza.component';
import { ReporteComercialComponent } from './comercial/reporte-comercial.component';
import { ReporteInventarioComponent } from './inventario/reporte-inventario.component';

const COMERCIAL_DEMO: DashboardComercialResponse = {
  desde: '2026-06-20',
  hasta: '2026-12-17',
  kpis: {
    totalLeads: 20,
    leadsConvertidos: 8,
    tasaConversionLeadClientePct: 40,
    oportunidadesGanadas: 6,
    oportunidadesPerdidas: 2,
    winRatePct: 75,
    cicloVentaPromedioDias: 9.5,
    ventasConfirmadasTotal: 24500,
    forecastPonderadoTotal: 18250,
  },
  embudoPorEtapa: [
    {
      etapaId: 1,
      etapaNombre: 'Prospeccion',
      orden: 1,
      probabilidadPct: 10,
      cantidadOportunidades: 3,
      montoTotal: 30000,
      forecastPonderado: 3000,
    },
  ],
  motivosPerdida: [
    {
      codigo: 'PER_PRECIO',
      motivo: 'Precio fuera de presupuesto',
      cantidad: 2,
      montoPerdido: 12000,
    },
  ],
  ventasPorPeriodo: [{ periodo: '2026-12', cantidadPedidos: 5, montoTotal: 24500 }],
  ventasPorVendedor: [
    { vendedorId: 3, vendedorNombre: 'Diego Quispe', cantidadPedidos: 5, montoTotal: 24500 },
  ],
  ventasPorProducto: [
    {
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      productoNombre: 'Lector 2D',
      cantidadVendida: 14,
      montoTotal: 24500,
    },
  ],
  ventasPorCategoria: [
    { categoriaId: 1, categoriaNombre: 'Equipos POS', cantidadVendida: 14, montoTotal: 24500 },
  ],
  ventasPorFuente: [{ fuente: 'WEB', cantidadPedidos: 5, montoTotal: 24500 }],
};

const INVENTARIO_DEMO: DashboardInventarioResponse = {
  desde: '2026-06-20',
  hasta: '2026-12-17',
  kpis: {
    stockValorizadoTotal: 14800,
    totalUnidadesFisicas: 74,
    totalSkusConStockBajo: 1,
    totalProductosSinMovimiento: 1,
  },
  stockValorizadoPorAlmacen: [
    {
      almacenId: 1,
      almacenCodigo: 'ALM-PRI',
      almacenNombre: 'Almacen Principal Lima',
      unidadesFisicas: 74,
      unidadesDisponibles: 68,
      valorizadoTotal: 14800,
    },
  ],
  rotacionInventario: [
    {
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      nombreVariante: 'Lector 2D',
      salidasPeriodo: 14,
      stockActual: 5,
      indiceRotacion: 2.8,
    },
  ],
  productosSinMovimiento: [
    {
      varianteId: 2,
      sku: 'SRV-SOP-ANUAL',
      nombreVariante: 'Soporte Anual',
      stockActual: 0,
      valorizado: 0,
    },
  ],
  alertasStockBajo: [
    {
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      almacenNombre: 'Almacen Principal Lima',
      stockDisponible: 5,
      stockMinimo: 10,
      cantidadReorden: 20,
    },
  ],
  resumenKardexPorTipo: [
    { tipoMovimiento: 'ENTRADA', cantidadMovimientos: 3, unidadesTotales: 88 },
    { tipoMovimiento: 'SALIDA', cantidadMovimientos: 2, unidadesTotales: 14 },
  ],
};

const COBRANZA_DEMO: DashboardCobranzaResponse = {
  desde: '2026-06-20',
  hasta: '2026-12-17',
  kpis: {
    fechaCorte: '2026-12-17',
    totalPorCobrar: 2950,
    tramo0a30: 295,
    tramo31a60: 590,
    tramo61a90: 885,
    tramoMas90: 1180,
    totalCobradoPeriodo: 1450,
  },
  cobrosPorMetodoPago: [
    { metodoPago: 'TARJETA', cantidadPagos: 2, montoRecibidoTotal: 900 },
    { metodoPago: 'EFECTIVO', cantidadPagos: 2, montoRecibidoTotal: 550 },
  ],
  actividadPorVendedor: [
    {
      usuarioId: 3,
      username: 'vendedor',
      nombreCompleto: 'Diego Quispe',
      actividadesRegistradas: 18,
      tareasCompletadas: 9,
      tareasPendientes: 2,
    },
  ],
};

const REGLA_DEMO: ReglaAutomatizacionItem = {
  id: 1,
  codigo: 'REG_LEAD_NUEVO',
  nombre: 'Asignar y crear tarea para lead nuevo',
  descripcion: 'Regla demo idempotente',
  disparador: 'LEAD_NUEVO',
  condiciones: { scoreMinimo: 0 },
  acciones: { asignarUsername: 'vendedor', crearTarea: true, enviarCorreo: true },
  plantillaId: 1,
  plantillaCodigo: 'PLT_LEAD_BIENVENIDA',
  activo: true,
  fechaActualizacion: '2026-12-17T10:00:00Z',
};

const PLANTILLA_DEMO: PlantillaCorreoItem = {
  id: 1,
  codigo: 'PLT_LEAD_BIENVENIDA',
  nombre: 'Bienvenida Lead',
  asunto: 'Bienvenido {{nombre}}',
  cuerpo: 'Hola {{nombre}}, origen {{fuente}}.',
  variables: ['nombre', 'fuente'],
  activo: true,
  fechaActualizacion: '2026-12-17T10:00:00Z',
};

const EJECUCION_DEMO: ReglaEjecucionItem = {
  id: 55,
  reglaId: 1,
  reglaCodigo: 'REG_LEAD_NUEVO',
  reglaNombre: 'Asignar y crear tarea para lead nuevo',
  claveIdemp: 'REG:1:LEAD:101',
  entidadTipo: 'LEAD',
  entidadId: 101,
  resultado: 'EXITOSA',
  detalle: 'Lead NUEVO procesado; tarea asignada a vendedor',
  fechaEjecucion: '2026-12-17T10:05:00Z',
};

describe('Vistas M5 Automatización Idempotente y M12 Reportes SQL / Dashboards', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [
        ReporteComercialComponent,
        ReporteInventarioComponent,
        ReporteCobranzaComponent,
        AutomatizacionReglasComponent,
      ],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    authService = TestBed.inject(AuthService);
  });

  afterEach(() => {
    httpMock.verify();
    sessionStorage.clear();
  });

  function autenticar(rol: string, permisos: readonly string[]): void {
    authService.login({ username: rol.toLowerCase(), password: 'YarinalDemo2026!' }).subscribe();
    httpMock.expectOne('/api/v1/auth/login').flush({
      accessToken: 'jwt-access-demo',
      refreshToken: 'jwt-refresh-demo',
      tokenType: 'Bearer',
      expiresIn: 900,
      expiresAt: new Date(Date.now() + 900_000).toISOString(),
      usuario: {
        id: 1,
        username: rol.toLowerCase(),
        email: `${rol.toLowerCase()}@yarinal.pe`,
        nombreCompleto: `Usuario ${rol}`,
        roles: [rol],
        permisos,
      },
    });
  }

  it('ReporteComercialComponent muestra KPIs SQL, cambia dimensiones y protege exportacion CSV por RBAC', () => {
    autenticar('VENDEDOR', ['REPORTE:LEER']);
    const fixVend = TestBed.createComponent(ReporteComercialComponent);
    fixVend.detectChanges();

    httpMock
      .expectOne((r) => r.url === '/api/v1/reportes/comercial')
      .flush(COMERCIAL_DEMO);
    fixVend.detectChanges();

    expect(fixVend.nativeElement.textContent).toContain('75.00%');
    expect(fixVend.nativeElement.textContent).toContain('24,500.00');
    expect(fixVend.componentInstance.puedeExportar()).toBe(false);
    expect(fixVend.nativeElement.textContent).not.toContain('Exportar CSV Comercial');

    fixVend.componentInstance.dimension.set('FUENTE');
    fixVend.detectChanges();
    expect(fixVend.nativeElement.textContent).toContain('WEB');

    // GERENTE_VENTAS con REPORTE:EXPORTAR puede exportar CSV
    autenticar('GERENTE_VENTAS', ['REPORTE:LEER', 'REPORTE:EXPORTAR']);
    const fixGer = TestBed.createComponent(ReporteComercialComponent);
    fixGer.detectChanges();
    httpMock.expectOne((r) => r.url === '/api/v1/reportes/comercial').flush(COMERCIAL_DEMO);
    fixGer.detectChanges();

    expect(fixGer.componentInstance.puedeExportar()).toBe(true);
    fixGer.componentInstance.exportarCsv();
    const reqCsv = httpMock.expectOne(
      (r) => r.url === '/api/v1/reportes/exportar-csv' && r.params.get('tipo') === 'COMERCIAL'
    );
    expect(reqCsv.request.method).toBe('GET');
    reqCsv.flush('seccion,clave,cantidad,monto\nKPI,VENTAS_CONFIRMADAS,0,24500.00\n');
    expect(fixGer.componentInstance.mensajeExito()).toContain('CSV comercial');
  });

  it('ReporteInventarioComponent y ReporteCobranzaComponent renderizan valorizado, rotacion, aging y metodos de pago', () => {
    autenticar('ADMIN', ['REPORTE:LEER', 'REPORTE:EXPORTAR']);

    const fixInv = TestBed.createComponent(ReporteInventarioComponent);
    fixInv.detectChanges();
    httpMock.expectOne((r) => r.url === '/api/v1/reportes/inventario').flush(INVENTARIO_DEMO);
    fixInv.detectChanges();
    expect(fixInv.nativeElement.textContent).toContain('14,800.00');
    expect(fixInv.nativeElement.textContent).toContain('POS-LEC-2D-USB');

    const fixCob = TestBed.createComponent(ReporteCobranzaComponent);
    fixCob.detectChanges();
    httpMock.expectOne((r) => r.url === '/api/v1/reportes/cobranza').flush(COBRANZA_DEMO);
    fixCob.detectChanges();
    expect(fixCob.nativeElement.textContent).toContain('2,950.00');
    expect(fixCob.nativeElement.textContent).toContain('TARJETA');
    expect(fixCob.nativeElement.textContent).toContain('Diego Quispe');
  });

  it('AutomatizacionReglasComponent activa/desactiva reglas, ejecuta ciclo idempotente y muestra clave_idemp', () => {
    autenticar('GERENTE_VENTAS', [
      'AUTOMATIZACION:LEER',
      'AUTOMATIZACION:CREAR',
      'AUTOMATIZACION:EDITAR',
    ]);
    const fixture = TestBed.createComponent(AutomatizacionReglasComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/automatizacion/reglas').flush([REGLA_DEMO]);
    httpMock.expectOne('/api/v1/automatizacion/plantillas').flush([PLANTILLA_DEMO]);
    httpMock.expectOne('/api/v1/automatizacion/ejecuciones').flush([EJECUCION_DEMO]);
    httpMock.expectOne('/api/v1/automatizacion/correos-log').flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('REG_LEAD_NUEVO');

    const comp = fixture.componentInstance;

    // 1. Interruptor desactivar regla
    comp.alternarEstadoRegla(REGLA_DEMO);
    const reqToggle = httpMock.expectOne('/api/v1/automatizacion/reglas/1/estado?activo=false');
    expect(reqToggle.request.method).toBe('PATCH');
    reqToggle.flush({ ...REGLA_DEMO, activo: false });
    expect(comp.reglas()[0].activo).toBe(false);

    // 2. Ejecutar ciclo manual idempotente
    comp.ejecutarCicloAhora();
    const reqCiclo = httpMock.expectOne('/api/v1/automatizacion/ejecutar-ciclo');
    expect(reqCiclo.request.method).toBe('POST');
    reqCiclo.flush({
      reglasEvaluadas: 4,
      nuevasEjecuciones: 0,
      ejecucionesOmitidasPorIdempotencia: 4,
      tareasGeneradas: 0,
      correosRegistrados: 0,
      ejecutadoEn: '2026-12-17T11:00:00Z',
    });
    httpMock.expectOne('/api/v1/automatizacion/ejecuciones').flush([EJECUCION_DEMO]);
    httpMock.expectOne('/api/v1/automatizacion/correos-log').flush([]);
    expect(comp.mensajeExito()).toContain('4 omitidas por clave de deduplicación');

    // 3. Historial paginado mostrando clave_idemp
    comp.subvista.set('EJECUCIONES');
    fixture.detectChanges();
    const nodoClave = fixture.nativeElement.querySelector('[data-testid="clave-deduplicacion"]');
    expect(nodoClave?.textContent).toBe('REG:1:LEAD:101');
  });

  it('Menu lateral habilita /reportes en Fase 9 para REPORTE:LEER y AUTOMATIZACION:LEER', () => {
    const itemRep = MENU_NAVEGACION.find((i) => i.ruta === '/reportes');
    expect(itemRep?.habilitadoEnFaseActual).toBe(true);
    expect(MENU_NAVEGACION.every((i) => i.habilitadoEnFaseActual)).toBe(true);

    expect(
      filtrarMenuPorPermisos(MENU_NAVEGACION, ['REPORTE:LEER']).some((i) => i.ruta === '/reportes')
    ).toBe(true);
    expect(
      filtrarMenuPorPermisos(MENU_NAVEGACION, ['AUTOMATIZACION:LEER']).some(
        (i) => i.ruta === '/reportes'
      )
    ).toBe(true);
    expect(
      filtrarMenuPorPermisos(MENU_NAVEGACION, ['CRM:LEER']).some((i) => i.ruta === '/reportes')
    ).toBe(false);
  });
});
