import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import {
  CotizacionItem,
  OrdenCompraItem,
  PedidoItem,
} from '../../core/models/compra-venta.models';
import { OrdenesCompraComponent } from './compras/ordenes-compra.component';
import { CotizacionesVentaComponent } from './cotizaciones/cotizaciones-venta.component';
import { PedidosEntregasComponent } from './pedidos/pedidos-entregas.component';
import { ProveedoresCompraComponent } from './proveedores/proveedores-compra.component';

const COT_DEMO: CotizacionItem = {
  id: 1,
  codigoDocumento: 'COT01-000001',
  versionDoc: 1,
  tokenPublico: 'tok123',
  contactoId: 1,
  contactoNombre: 'Mariana Villanueva',
  empresaId: 1,
  empresaRazonSocial: 'Agroindustrias Andinas S.A.C.',
  oportunidadId: null,
  listaPrecioId: null,
  estado: 'ACEPTADA',
  moneda: 'PEN',
  fechaVigencia: '2026-12-30',
  descuentoGlobalPct: 10,
  subtotal: 2700,
  descuentoTotal: 300,
  impuestoTotal: 486,
  total: 3186,
  propietarioNombre: 'Diego Quispe',
  observaciones: null,
  lineas: [
    {
      id: 1,
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      descripcion: 'Lector 2D',
      cantidad: 6,
      precioUnitario: 500,
      descuentoPct: 0,
      tasaImpuesto: 18,
      subtotal: 2700,
      impuestoMonto: 486,
      totalLinea: 3186,
    },
  ],
  fechaCreacion: '2026-12-11T10:00:00Z',
};

const PED_DEMO: PedidoItem = {
  id: 10,
  codigoDocumento: 'PED01-000001',
  cotizacionId: 1,
  contactoId: 1,
  contactoNombre: 'Mariana Villanueva',
  empresaId: 1,
  empresaRazonSocial: 'Agroindustrias Andinas S.A.C.',
  almacenId: 1,
  almacenNombre: 'Almacen Principal Lima',
  estado: 'BORRADOR',
  moneda: 'PEN',
  descuentoGlobalPct: 10,
  subtotal: 2700,
  descuentoTotal: 300,
  impuestoTotal: 486,
  total: 3186,
  propietarioNombre: 'Diego Quispe',
  observaciones: null,
  lineas: [
    {
      id: 100,
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      descripcion: 'Lector 2D',
      cantidad: 6,
      cantEntregada: 0,
      cantPendienteEntrega: 6,
      precioUnitario: 500,
      descuentoPct: 0,
      tasaImpuesto: 18,
      subtotal: 2700,
      impuestoMonto: 486,
      totalLinea: 3186,
    },
  ],
  fechaCreacion: '2026-12-11T10:00:00Z',
};

const OC_DEMO: OrdenCompraItem = {
  id: 5,
  codigoDocumento: 'OC01-000001',
  proveedorId: 1,
  proveedorRazonSocial: 'TecnoPacifico S.A.C.',
  almacenDestinoId: 1,
  almacenDestinoNombre: 'Almacen Principal Lima',
  estado: 'CONFIRMADA',
  moneda: 'PEN',
  fechaEmision: '2026-12-11',
  fechaEsperada: '2026-12-18',
  subtotal: 2500,
  impuestoTotal: 450,
  total: 2950,
  observaciones: null,
  lineas: [
    {
      id: 50,
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      descripcion: 'Lector 2D',
      cantidad: 10,
      cantRecibida: 0,
      cantPendiente: 10,
      costoUnitario: 250,
      tasaImpuesto: 18,
      subtotal: 2500,
      impuestoMonto: 450,
      totalLinea: 2950,
    },
  ],
  fechaCreacion: '2026-12-11T10:00:00Z',
};

describe('Vistas M8 Compras y M9 Ventas (Cotizaciones, Pedidos, Entregas y Proveedores)', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [
        CotizacionesVentaComponent,
        PedidosEntregasComponent,
        OrdenesCompraComponent,
        ProveedoresCompraComponent,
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
      expiraEnSegundos: 900,
      usuario: {
        id: 1,
        username: rol.toLowerCase(),
        email: `${rol.toLowerCase()}@yarinal.pe`,
        nombres: 'Usuario',
        apellidos: rol,
        nombreCompleto: `Usuario ${rol}`,
        roles: [rol],
        permisos,
        equipos: [],
      },
    });
  }

  it('CotizacionesVentaComponent convierte cotizacion ACEPTADA en Pedido', () => {
    autenticar('VENDEDOR', ['VENTA:LEER', 'VENTA:CREAR', 'VENTA:EDITAR']);
    const fixture = TestBed.createComponent(CotizacionesVentaComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/ventas/cotizaciones').flush([COT_DEMO]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('COT01-000001');
    expect(fixture.nativeElement.textContent).toContain('Convertir a Pedido');

    const comp = fixture.componentInstance;
    comp.cotConvirtiendo.set(COT_DEMO);
    comp.almacenConversionId = 1;
    comp.confirmarConversion();

    const reqConv = httpMock.expectOne('/api/v1/ventas/cotizaciones/1/convertir-pedido');
    expect(reqConv.request.method).toBe('POST');
    reqConv.flush(PED_DEMO);
    httpMock.expectOne('/api/v1/ventas/cotizaciones').flush([COT_DEMO]);
    expect(comp.mensajeExito()).toContain('PED01-000001');
  });

  it('PedidosEntregasComponent confirma pedido (reserva) y registra entrega total', () => {
    autenticar('ADMIN', ['VENTA:LEER', 'VENTA:CREAR', 'VENTA:EDITAR', 'VENTA:ELIMINAR']);
    const fixture = TestBed.createComponent(PedidosEntregasComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/ventas/pedidos').flush([PED_DEMO]);
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    comp.confirmarPedido(PED_DEMO);
    const reqConf = httpMock.expectOne('/api/v1/ventas/pedidos/10/confirmar');
    expect(reqConf.request.method).toBe('POST');
    const pedConf: PedidoItem = { ...PED_DEMO, estado: 'CONFIRMADO' };
    reqConf.flush(pedConf);
    httpMock.expectOne('/api/v1/ventas/pedidos').flush([pedConf]);

    comp.entregarTodoPendiente(pedConf);
    const reqEnt = httpMock.expectOne('/api/v1/ventas/pedidos/10/entregar');
    expect(reqEnt.request.method).toBe('POST');
    reqEnt.flush({
      id: 1,
      codigoDocumento: 'ENT01-000001',
      pedidoId: 10,
      pedidoCodigo: 'PED01-000001',
      estadoPedidoActualizado: 'ENTREGADO',
      observaciones: null,
      username: 'admin',
      fechaEntrega: '2026-12-11T12:00:00Z',
    });
    httpMock.expectOne('/api/v1/ventas/pedidos').flush([{ ...pedConf, estado: 'ENTREGADO' }]);
    expect(comp.mensajeExito()).toContain('ENT01-000001');
  });

  it('OrdenesCompraComponent registra recepcion y respeta RBAC solo lectura', () => {
    autenticar('SOLO_LECTURA', ['COMPRA:LEER']);
    const fixtureLect = TestBed.createComponent(OrdenesCompraComponent);
    fixtureLect.detectChanges();
    httpMock.expectOne('/api/v1/compras/proveedores').flush([]);
    httpMock.expectOne('/api/v1/compras/ordenes').flush([OC_DEMO]);
    fixtureLect.detectChanges();

    expect(fixtureLect.nativeElement.textContent).toContain('OC01-000001');
    expect(fixtureLect.nativeElement.textContent).not.toContain('+ Nueva orden de compra');
    expect(fixtureLect.componentInstance.puedeEditar()).toBe(false);

    autenticar('COMPRAS', ['COMPRA:LEER', 'COMPRA:CREAR', 'COMPRA:EDITAR', 'COMPRA:ELIMINAR']);
    const fixtureComp = TestBed.createComponent(OrdenesCompraComponent);
    fixtureComp.detectChanges();
    httpMock.expectOne('/api/v1/compras/proveedores').flush([]);
    httpMock.expectOne('/api/v1/compras/ordenes').flush([OC_DEMO]);
    fixtureComp.detectChanges();

    const comp = fixtureComp.componentInstance;
    comp.ocRecibiendo.set(OC_DEMO);
    comp.ubicacionRecepcionId = 1;
    comp.confirmarRecepcionTotal();

    const reqRec = httpMock.expectOne('/api/v1/compras/ordenes/5/recibir');
    expect(reqRec.request.method).toBe('POST');
    reqRec.flush({
      id: 1,
      codigoDocumento: 'REC01-000001',
      ordenCompraId: 5,
      ordenCompraCodigo: 'OC01-000001',
      estadoOrdenActualizado: 'RECIBIDA',
      ubicacionId: 1,
      ubicacionCodigo: 'A1-STOCK',
      observaciones: null,
      username: 'compras',
      fechaRecepcion: '2026-12-11T12:00:00Z',
    });
    httpMock.expectOne('/api/v1/compras/ordenes').flush([{ ...OC_DEMO, estado: 'RECIBIDA' }]);
    expect(comp.mensajeExito()).toContain('REC01-000001');
  });
});
