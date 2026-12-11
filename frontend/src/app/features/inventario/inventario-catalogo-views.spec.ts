import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import {
  ConteoFisicoItem,
  ExistenciaItem,
  ProductoItem,
} from '../../core/models/catalogo-inventario.models';
import { CatalogoProductosComponent } from './catalogo/catalogo-productos.component';
import { ConteosFisicosComponent } from './conteos/conteos-fisicos.component';
import { ExistenciasMovimientosComponent } from './existencias/existencias-movimientos.component';
import { KardexAlertasComponent } from './kardex/kardex-alertas.component';
import { ListasPreciosComponent } from './precios/listas-precios.component';

const PROD_DEMO: ProductoItem = {
  id: 1,
  nombre: 'Lector 2D Industrial',
  descripcion: 'USB',
  categoriaId: 2,
  categoriaRuta: '/Tecnologia/Hardware POS',
  unidadMedida: 'UND',
  tipo: 'ALMACENABLE',
  esKit: false,
  impuestoId: 1,
  impuestoCodigo: 'IGV18',
  impuestoTasa: 18,
  precioVenta: 320,
  ctrlLote: true,
  ctrlSerie: false,
  activo: true,
  variantes: [
    {
      id: 1,
      productoId: 1,
      productoNombre: 'Lector 2D Industrial',
      sku: 'POS-LEC-2D-USB',
      codigoBarras: '7750001000011',
      nombreVariante: 'Negro USB',
      atributos: { color: 'Negro' },
      precioVenta: 320,
      costoPromedio: 185,
      porDefecto: true,
      activo: true,
    },
  ],
  componentesKit: [],
  fechaActualizacion: '2026-12-11T10:00:00Z',
};

const EXISTENCIA_DEMO: ExistenciaItem = {
  id: 1,
  varianteId: 1,
  sku: 'POS-LEC-2D-USB',
  productoNombre: 'Lector 2D Industrial',
  varianteNombre: 'Negro USB',
  almacenId: 1,
  almacenNombre: 'Almacen Principal Lima',
  ubicacionId: 1,
  ubicacionCodigo: 'A1-STOCK',
  loteId: null,
  loteCodigo: null,
  loteVencimiento: null,
  cantFisica: 25,
  cantReservada: 5,
  cantDisponible: 20,
  costoPromedio: 185,
  valorizado: 4625,
};

const CONTEO_DEMO: ConteoFisicoItem = {
  id: 1,
  codigoDocumento: 'CNT01-000001',
  almacenId: 1,
  almacenNombre: 'Almacen Principal Lima',
  estado: 'EN_CONTEO',
  observaciones: 'Conteo trimestral',
  aprobadoPorNombre: null,
  fechaAprobacion: null,
  lineas: [
    {
      id: 1,
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      ubicacionId: 1,
      ubicacionCodigo: 'A1-STOCK',
      loteId: null,
      cantSistema: 25,
      cantContada: 27,
      diferencia: 2,
    },
  ],
  fechaCreacion: '2026-12-11T10:00:00Z',
};

describe('Vistas M6 Catalogo de Productos y M7 Inventario estilo Odoo', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [
        CatalogoProductosComponent,
        ListasPreciosComponent,
        ExistenciasMovimientosComponent,
        KardexAlertasComponent,
        ConteosFisicosComponent,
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

  it('CatalogoProductosComponent muestra categorias, SKUs y respeta modo solo lectura', () => {
    autenticar('SOLO_LECTURA', ['CATALOGO:LEER']);
    const fixture = TestBed.createComponent(CatalogoProductosComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/catalogo/categorias').flush([
      { id: 2, nombre: 'Hardware POS', padreId: 1, ruta: '/Tecnologia/Hardware POS', activo: true },
    ]);
    httpMock.expectOne('/api/v1/catalogo/productos/buscar').flush({
      content: [PROD_DEMO],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    fixture.detectChanges();

    const html = fixture.nativeElement.textContent as string;
    expect(html).toContain('POS-LEC-2D-USB');
    expect(html).not.toContain('+ Nuevo producto');
  });

  it('ListasPreciosComponent resuelve precio por volumen mediante simulador interactivo', () => {
    autenticar('ADMIN', ['CATALOGO:LEER', 'CATALOGO:EDITAR']);
    const fixture = TestBed.createComponent(ListasPreciosComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/catalogo/listas-precios').flush([
      {
        id: 2,
        codigo: 'LP-MAYORISTA',
        nombre: 'Lista Mayorista',
        segmento: 'MAYORISTA',
        moneda: 'PEN',
        vigenteDesde: null,
        vigenteHasta: null,
        prioridad: 20,
        activo: true,
        items: [],
      },
    ]);

    const comp = fixture.componentInstance;
    comp.simVarianteId = 1;
    comp.simCantidad = 10;
    comp.simularPrecio();

    const req = httpMock.expectOne('/api/v1/catalogo/precio-resuelto?varianteId=1&cantidad=10&listaPrecioId=2');
    req.flush({
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      listaPrecioId: 2,
      listaPrecioCodigo: 'LP-MAYORISTA',
      cantidad: 10,
      precioBase: 320,
      descuentoAplicadoPorcentaje: 12,
      precioUnitarioFinal: 281.6,
      subtotalFinal: 2816,
    });
    expect(comp.precioResuelto()?.subtotalFinal).toBe(2816);
  });

  it('ExistenciasMovimientosComponent y KardexAlertasComponent muestran valorizado y conciliacion exacta', () => {
    autenticar('ALMACENERO', ['INVENTARIO:LEER', 'INVENTARIO:CREAR']);
    const fixtureEx = TestBed.createComponent(ExistenciasMovimientosComponent);
    fixtureEx.detectChanges();

    httpMock.expectOne('/api/v1/inventario/almacenes').flush([]);
    httpMock.expectOne('/api/v1/inventario/ubicaciones').flush([]);
    httpMock.expectOne('/api/v1/inventario/existencias').flush([EXISTENCIA_DEMO]);
    fixtureEx.detectChanges();

    expect(fixtureEx.componentInstance.totalDisponible()).toBe(20);
    expect(fixtureEx.componentInstance.totalValorizado()).toBe(4625);

    const fixtureKar = TestBed.createComponent(KardexAlertasComponent);
    fixtureKar.detectChanges();
    httpMock.expectOne('/api/v1/inventario/reabastecimiento?soloBajoStock=false').flush([]);
    httpMock.expectOne('/api/v1/inventario/kardex?page=0&size=20').flush({
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
      first: true,
      last: true,
    });

    fixtureKar.componentInstance.filtroVarianteId = 1;
    fixtureKar.componentInstance.verificarConciliacion();
    httpMock.expectOne('/api/v1/inventario/conciliacion/1').flush({
      varianteId: 1,
      sku: 'POS-LEC-2D-USB',
      sumaMovimientos: 25,
      existenciaFisicaTotal: 25,
      conciliado: true,
    });
    expect(fixtureKar.componentInstance.conciliacion()?.conciliado).toBe(true);
  });

  it('ConteosFisicosComponent oculta aprobacion para ALMACENERO y la permite para ADMIN', () => {
    autenticar('ALMACENERO', ['INVENTARIO:LEER', 'INVENTARIO:CREAR']);
    const fixtureAlm = TestBed.createComponent(ConteosFisicosComponent);
    fixtureAlm.detectChanges();
    httpMock.expectOne('/api/v1/inventario/almacenes').flush([]);
    httpMock.expectOne('/api/v1/inventario/ubicaciones').flush([]);
    httpMock.expectOne('/api/v1/inventario/conteos').flush([CONTEO_DEMO]);
    fixtureAlm.detectChanges();

    expect(fixtureAlm.nativeElement.textContent).not.toContain('Aprobar y ajustar stock');

    autenticar('ADMIN', ['INVENTARIO:LEER', 'INVENTARIO:CREAR', 'INVENTARIO:APROBAR']);
    const fixtureAdmin = TestBed.createComponent(ConteosFisicosComponent);
    fixtureAdmin.detectChanges();
    httpMock.expectOne('/api/v1/inventario/almacenes').flush([]);
    httpMock.expectOne('/api/v1/inventario/ubicaciones').flush([]);
    httpMock.expectOne('/api/v1/inventario/conteos').flush([CONTEO_DEMO]);
    fixtureAdmin.detectChanges();

    expect(fixtureAdmin.nativeElement.textContent).toContain('Aprobar y ajustar stock');
    fixtureAdmin.componentInstance.aprobarConteo(CONTEO_DEMO);
    const reqAprob = httpMock.expectOne('/api/v1/inventario/conteos/1/aprobar');
    expect(reqAprob.request.method).toBe('POST');
    reqAprob.flush({ ...CONTEO_DEMO, estado: 'APROBADO', aprobadoPorNombre: 'Admin' });
    httpMock.expectOne('/api/v1/inventario/conteos').flush([{ ...CONTEO_DEMO, estado: 'APROBADO' }]);
    expect(fixtureAdmin.componentInstance.mensajeExito()).toContain('aprobado');
  });
});
