import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import {
  AntiguedadSaldosResponse,
  FacturaItem,
  TicketItem,
} from '../../core/models/facturacion-postventa.models';
import { MENU_NAVEGACION, filtrarMenuPorPermisos } from '../../layout/menu.config';
import { CuentasPorCobrarComponent } from './antiguedad/cuentas-por-cobrar.component';
import { ComprobantesPagosComponent } from './comprobantes/comprobantes-pagos.component';
import { TicketsPostventaComponent } from './tickets/tickets-postventa.component';

const FAC_DEMO: FacturaItem = {
  id: 1,
  codigoDocumento: 'B001-000001',
  pedidoId: 10,
  pedidoCodigo: 'PED01-000001',
  contactoId: 1,
  contactoNombre: 'Mariana Villanueva',
  empresaId: 1,
  empresaNombre: 'Agroindustrias Andinas S.A.C.',
  estado: 'EMITIDA',
  moneda: 'PEN',
  fechaEmision: '2026-12-10',
  fechaVencimiento: '2027-01-09',
  subtotal: 270,
  impuestoTotal: 48.6,
  total: 318.6,
  saldo: 318.6,
  observaciones: null,
  motivoAnulacion: null,
  fechaAnulacion: null,
  lineas: [
    {
      id: 11,
      pedidoLineaId: 100,
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      descripcion: 'Lector 2D',
      cantidad: 1,
      precioUnitario: 270,
      descuentoPct: 0,
      tasaImpuesto: 18,
      subtotal: 270,
      impuestoMonto: 48.6,
      totalLinea: 318.6,
    },
  ],
  fechaCreacion: '2026-12-10T10:00:00Z',
};

const AGING_DEMO: AntiguedadSaldosResponse = {
  fechaCorte: '2026-12-17',
  totalPorCobrar: 2950,
  tramo0a30: 295,
  tramo31a60: 590,
  tramo61a90: 885,
  tramoMas90: 1180,
  items: [
    {
      facturaId: 1,
      codigoDocumento: 'B001-000001',
      clienteNombre: 'Agroindustrias Andinas S.A.C.',
      fechaEmision: '2026-11-15',
      fechaVencimiento: '2026-12-05',
      diasVencidos: 12,
      tramo: '0-30',
      moneda: 'PEN',
      total: 295,
      saldo: 295,
    },
    {
      facturaId: 4,
      codigoDocumento: 'B001-000004',
      clienteNombre: 'Minera Sur S.A.',
      fechaEmision: '2026-07-10',
      fechaVencimiento: '2026-08-10',
      diasVencidos: 129,
      tramo: '+90',
      moneda: 'PEN',
      total: 1180,
      saldo: 1180,
    },
  ],
};

const TICKET_DEMO: TicketItem = {
  id: 9,
  codigoDocumento: 'TKT01-900001',
  asunto: 'Configuración de lector 2D en Almacén Norte',
  descripcion: 'Requiere enlace Bluetooth',
  categoria: 'SOPORTE_TECNICO',
  prioridad: 'ALTA',
  estado: 'EN_PROCESO',
  contactoId: 1,
  contactoNombre: 'Mariana Villanueva',
  empresaId: 1,
  empresaNombre: 'Agroindustrias Andinas S.A.C.',
  pedidoId: 10,
  pedidoCodigo: 'PED01-000001',
  responsableId: 6,
  responsableNombre: 'Sofía Mendoza',
  limiteRespuesta: '2026-12-17T14:00:00Z',
  limiteResolucion: '2026-12-18T00:00:00Z',
  primeraRespuestaEn: '2026-12-17T12:20:00Z',
  resueltoEn: null,
  cerradoEn: null,
  slaPausado: false,
  slaPausadoDesde: null,
  slaPausaSegundos: 0,
  slaRespuestaVencido: false,
  slaResolucionVencido: false,
  resolucionDetalle: null,
  fechaCreacion: '2026-12-17T12:00:00Z',
};

describe('Vistas M10 Facturación/Cobranza y M11 Postventa Tickets SLA', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [ComprobantesPagosComponent, CuentasPorCobrarComponent, TicketsPostventaComponent],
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

  it('ComprobantesPagosComponent calcula vuelto exacto en tiempo real en pagos mixtos y ejecuta anulacion atomica', () => {
    autenticar('GERENTE_VENTAS', [
      'FACTURACION:LEER',
      'FACTURACION:CREAR',
      'FACTURACION:ELIMINAR',
    ]);
    const fixture = TestBed.createComponent(ComprobantesPagosComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/facturacion/facturas').flush([FAC_DEMO]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('B001-000001');

    const comp = fixture.componentInstance;
    comp.abrirModalPago(FAC_DEMO);

    // Rechaza sobrepago electrónico sin efectivo
    comp.lineasPago.set([{ metodo: 'TRANSFERENCIA', monto: 400, referencia: 'OP-99' }]);
    expect(comp.resumenPago().sobrepagoElectronicoInvalido).toBe(true);

    // Pago mixto TARJETA 200.00 + EFECTIVO 150.00 = 350.00 sobre saldo 318.60 -> vuelto exacto 31.40
    comp.lineasPago.set([
      { metodo: 'TARJETA', monto: 200, referencia: 'POS-01' },
      { metodo: 'EFECTIVO', monto: 150, referencia: '' },
    ]);
    fixture.detectChanges();

    expect(comp.resumenPago().sobrepagoElectronicoInvalido).toBe(false);
    expect(comp.resumenPago().montoRecibido).toBe(350);
    expect(comp.resumenPago().montoAplicado).toBe(318.6);
    expect(comp.resumenPago().vueltoExacto).toBe(31.4);

    const nodoVuelto = fixture.nativeElement.querySelector('[data-testid="vuelto-tiempo-real"]');
    expect(nodoVuelto?.textContent).toContain('31.40');

    comp.confirmarPago();
    const reqPago = httpMock.expectOne('/api/v1/facturacion/facturas/1/pagos');
    expect(reqPago.request.method).toBe('POST');
    reqPago.flush({
      id: 70,
      codigoDocumento: 'PAG01-000001',
      facturaId: 1,
      facturaCodigo: 'B001-000001',
      estadoFacturaActualizado: 'PAGADA',
      moneda: 'PEN',
      montoAplicado: 318.6,
      montoRecibido: 350,
      vuelto: 31.4,
      saldoRestanteFactura: 0,
      revertido: false,
      observaciones: null,
      username: 'gerente',
      fechaPago: '2026-12-17T12:00:00Z',
      detalles: [
        { id: 1, metodo: 'TARJETA', monto: 200, referencia: 'POS-01' },
        { id: 2, metodo: 'EFECTIVO', monto: 150, referencia: null },
      ],
    });
    const facPagada: FacturaItem = { ...FAC_DEMO, estado: 'PAGADA', saldo: 0 };
    httpMock.expectOne('/api/v1/facturacion/facturas').flush([facPagada]);
    expect(comp.mensajeExito()).toContain('31.40');

    // Anulación atómica requiere confirmación explícita
    comp.abrirModalAnular(facPagada);
    comp.motivoAnulacion.set('Devolución total de equipos');
    comp.confirmacionAnulacionExplicita.set(false);
    comp.confirmarAnulacion();
    httpMock.expectNone('/api/v1/facturacion/facturas/1/anular');

    comp.confirmacionAnulacionExplicita.set(true);
    comp.confirmarAnulacion();
    const reqAnu = httpMock.expectOne('/api/v1/facturacion/facturas/1/anular');
    expect(reqAnu.request.method).toBe('POST');
    expect(reqAnu.request.body.revertirStock).toBe(true);
    reqAnu.flush({ ...facPagada, estado: 'ANULADA', motivoAnulacion: 'Devolución total de equipos' });
    httpMock.expectOne('/api/v1/facturacion/facturas').flush([{ ...facPagada, estado: 'ANULADA' }]);
    expect(comp.mensajeExito()).toContain('anulado atómicamente');
  });

  it('CuentasPorCobrarComponent muestra los 4 tramos de antiguedad y filtra por tramo', () => {
    autenticar('SOLO_LECTURA', ['FACTURACION:LEER']);
    const fixture = TestBed.createComponent(CuentasPorCobrarComponent);
    fixture.detectChanges();

    const req = httpMock.expectOne(
      (r) => r.url === '/api/v1/facturacion/cuentas-por-cobrar/antiguedad'
    );
    req.flush(AGING_DEMO);
    fixture.detectChanges();

    expect(fixture.componentInstance.puedeActualizarVencidas()).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('2,950.00');
    expect(fixture.nativeElement.textContent).toContain('1,180.00');
    expect(fixture.componentInstance.itemsFiltrados().length).toBe(2);

    fixture.componentInstance.tramoFiltro.set('+90');
    fixture.detectChanges();
    expect(fixture.componentInstance.itemsFiltrados().length).toBe(1);
    expect(fixture.componentInstance.itemsFiltrados()[0].codigoDocumento).toBe('B001-000004');
  });

  it('TicketsPostventaComponent pausa SLA en ESPERANDO_CLIENTE y consulta eventos en linea de tiempo', () => {
    autenticar('SOPORTE', ['POSTVENTA:LEER', 'POSTVENTA:CREAR', 'POSTVENTA:EDITAR', 'CRM:LEER']);
    const fixture = TestBed.createComponent(TicketsPostventaComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/tickets').flush([TICKET_DEMO]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('TKT01-900001');
    expect(fixture.nativeElement.textContent).toContain('Pausar SLA (Esperar cliente)');

    const comp = fixture.componentInstance;
    comp.abrirModalTransicion(TICKET_DEMO, 'ESPERANDO_CLIENTE');
    comp.comentarioTransicion.set('Solicitando número de serie al cliente');
    comp.confirmarTransicion();

    const reqEst = httpMock.expectOne('/api/v1/tickets/9/estado');
    expect(reqEst.request.method).toBe('PATCH');
    const pausado: TicketItem = {
      ...TICKET_DEMO,
      estado: 'ESPERANDO_CLIENTE',
      slaPausado: true,
      slaPausadoDesde: '2026-12-17T12:35:00Z',
    };
    reqEst.flush(pausado);
    httpMock.expectOne('/api/v1/tickets').flush([pausado]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('SLA PAUSADO · Esperando cliente');

    comp.alternarTimelineContacto(pausado);
    const reqTl = httpMock.expectOne('/api/v1/crm/contactos/1/linea-tiempo?page=0&size=15');
    reqTl.flush({
      content: [
        {
          id: 501,
          tipo: 'CAMBIO_ESTADO',
          entidadTipo: 'TICKET',
          entidadId: 9,
          contactoId: 1,
          empresaId: 1,
          resumen: 'Ticket TKT01-900001: EN_PROCESO -> ESPERANDO_CLIENTE',
          detalle: 'Solicitando número de serie al cliente',
          metadata: null,
          usuarioId: 6,
          username: 'soporte',
          fechaEvento: '2026-12-17T12:35:00Z',
        },
      ],
      page: 0,
      size: 15,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(
      'Ticket TKT01-900001: EN_PROCESO -> ESPERANDO_CLIENTE'
    );
  });

  it('Menu lateral habilita /facturacion en Fase 8 para FACTURACION:LEER, POSTVENTA:LEER y TICKET:LEER', () => {
    const itemFac = MENU_NAVEGACION.find((i) => i.ruta === '/facturacion');
    expect(itemFac?.habilitadoEnFaseActual).toBe(true);

    expect(
      filtrarMenuPorPermisos(MENU_NAVEGACION, ['FACTURACION:LEER']).some(
        (i) => i.ruta === '/facturacion'
      )
    ).toBe(true);
    expect(
      filtrarMenuPorPermisos(MENU_NAVEGACION, ['POSTVENTA:LEER']).some(
        (i) => i.ruta === '/facturacion'
      )
    ).toBe(true);
    expect(
      filtrarMenuPorPermisos(MENU_NAVEGACION, ['TICKET:LEER']).some(
        (i) => i.ruta === '/facturacion'
      )
    ).toBe(true);
    expect(
      filtrarMenuPorPermisos(MENU_NAVEGACION, ['INVENTARIO:LEER']).some(
        (i) => i.ruta === '/facturacion'
      )
    ).toBe(false);
  });
});
