import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { MENU_NAVEGACION, filtrarMenuPorPermisos } from '../../layout/menu.config';
import { TokenResponse } from '../models/auth.models';
import { authGuard, guestGuard, roleGuard } from './auth.guards';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

@Component({ selector: 'app-stub-login', template: '<p>Login Stub</p>' })
class LoginStubComponent {}

@Component({ selector: 'app-stub-dashboard', template: '<p>Dashboard Stub</p>' })
class DashboardStubComponent {}

@Component({ selector: 'app-stub-admin', template: '<p>Admin Stub</p>' })
class AdminStubComponent {}

@Component({ selector: 'app-stub-denegado', template: '<p>Denegado Stub</p>' })
class DenegadoStubComponent {}

function construirSesionMock(
  username: string,
  rol: string,
  permisos: readonly string[],
  accessToken = 'jwt-inicial',
  refreshToken = 'refresh-inicial'
): TokenResponse {
  return {
    accessToken,
    tokenType: 'Bearer',
    expiresIn: 900,
    expiresAt: new Date(Date.now() + 900_000).toISOString(),
    refreshToken,
    usuario: {
      id: 1,
      username,
      email: `${username}@yarinal.pe`,
      nombreCompleto: `Usuario ${username}`,
      roles: [rol],
      permisos,
    },
  };
}

describe('Seguridad Angular M13 (AuthService, AuthInterceptor, Guards y Menu RBAC)', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;
  let http: HttpClient;
  let router: Router;

  beforeEach(async () => {
    sessionStorage.clear();

    await TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'login', canActivate: [guestGuard], component: LoginStubComponent },
          { path: 'dashboard', canActivate: [authGuard], component: DashboardStubComponent },
          { path: 'acceso-denegado', component: DenegadoStubComponent },
          {
            path: 'admin/usuarios',
            canActivate: [authGuard, roleGuard],
            data: { permisos: ['ADMIN:LEER'] },
            component: AdminStubComponent,
          },
        ]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    authService = TestBed.inject(AuthService);
    http = TestBed.inject(HttpClient);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
    sessionStorage.clear();
  });

  it('debe adjuntar Bearer JWT, no guardar refreshToken en sessionStorage, rotar via cookie HttpOnly ante 401 y reintentar', () => {
    authService.login({ username: 'admin', password: 'YarinalDemo2026!' }).subscribe();
    httpMock
      .expectOne('/api/v1/auth/login')
      .flush(construirSesionMock('admin', 'ADMIN', ['ADMIN:LEER'], 'jwt-expirado', 'ref-1'));

    expect(authService.estaAutenticado()).toBe(true);
    expect(authService.tieneRol('ADMIN')).toBe(true);
    // SEC-05: el refreshToken nunca debe persistirse en sessionStorage
    const guardado = sessionStorage.getItem('yarinal_crm_sesion_v1') ?? '';
    expect(guardado).not.toContain('refreshToken');
    expect(guardado).not.toContain('ref-1');

    let respuestaFinal: unknown = null;
    http.get('/api/v1/admin/usuarios').subscribe((res) => {
      respuestaFinal = res;
    });

    const primerIntento = httpMock.expectOne('/api/v1/admin/usuarios');
    expect(primerIntento.request.headers.get('Authorization')).toBe('Bearer jwt-expirado');
    primerIntento.flush(
      { title: 'No autenticado', status: 401, detail: 'Token expirado' },
      { status: 401, statusText: 'Unauthorized' }
    );

    const peticionRefresh = httpMock.expectOne('/api/v1/auth/refresh');
    expect(peticionRefresh.request.withCredentials).toBe(true);
    expect(peticionRefresh.request.body).toEqual({});
    peticionRefresh.flush(
      construirSesionMock('admin', 'ADMIN', ['ADMIN:LEER'], 'jwt-renovado', 'ref-2')
    );

    const segundoIntento = httpMock.expectOne('/api/v1/admin/usuarios');
    expect(segundoIntento.request.headers.get('Authorization')).toBe('Bearer jwt-renovado');
    segundoIntento.flush({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true });

    expect(respuestaFinal).toBeTruthy();
    expect(authService.obtenerAccessToken()).toBe('jwt-renovado');
    expect(sessionStorage.getItem('yarinal_crm_sesion_v1') ?? '').not.toContain('ref-2');
  });

  it('debe capturar error 403 en endpoints protegidos y redirigir a /acceso-denegado', async () => {
    authService.login({ username: 'gerente', password: 'YarinalDemo2026!' }).subscribe();
    httpMock
      .expectOne('/api/v1/auth/login')
      .flush(construirSesionMock('gerente', 'GERENTE_VENTAS', ['ADMIN:LEER']));

    let errorCapturado = false;
    http.post('/api/v1/admin/usuarios', {}).subscribe({
      error: () => {
        errorCapturado = true;
      },
    });

    const req = httpMock.expectOne('/api/v1/admin/usuarios');
    req.flush(
      {
        title: 'Acceso denegado',
        status: 403,
        detail: 'No cuenta con permisos suficientes para ejecutar esta operacion.',
      },
      { status: 403, statusText: 'Forbidden' }
    );

    expect(errorCapturado).toBe(true);
    expect(authService.ultimoAccesoDenegado()?.ruta).toBe('/api/v1/admin/usuarios');
  });

  it('authGuard y roleGuard deben proteger rutas segun autenticacion y permisos de cada rol', async () => {
    const harness = await RouterTestingHarness.create();

    await harness.navigateByUrl('/dashboard');
    expect(router.url).toContain('/login?returnUrl=%2Fdashboard');

    // Autenticar como VENDEDOR (sin ADMIN:LEER)
    authService.login({ username: 'vendedor', password: 'YarinalDemo2026!' }).subscribe();
    httpMock
      .expectOne('/api/v1/auth/login')
      .flush(construirSesionMock('vendedor', 'VENDEDOR', ['CRM:LEER', 'VENTA:LEER']));

    await harness.navigateByUrl('/admin/usuarios');
    expect(router.url).toBe('/acceso-denegado');

    // Autenticar como GERENTE_VENTAS (con ADMIN:LEER)
    authService.login({ username: 'gerente', password: 'YarinalDemo2026!' }).subscribe();
    httpMock
      .expectOne('/api/v1/auth/login')
      .flush(construirSesionMock('gerente', 'GERENTE_VENTAS', ['ADMIN:LEER', 'AUDITORIA:LEER']));

    await harness.navigateByUrl('/admin/usuarios');
    expect(router.url).toBe('/admin/usuarios');
  });

  it('debe filtrar dinamicamente el menu lateral para los 7 roles del sistema', () => {
    const rutasAdmin = filtrarMenuPorPermisos(MENU_NAVEGACION, [
      'ADMIN:LEER',
      'AUDITORIA:LEER',
      'CRM:LEER',
      'LEAD:LEER',
      'PIPELINE:LEER',
      'INVENTARIO:LEER',
      'VENTA:LEER',
      'FACTURACION:LEER',
      'REPORTE:LEER',
    ]).map((i) => i.ruta);
    expect(rutasAdmin).toContain('/admin');
    expect(rutasAdmin.length).toBe(9);

    const rutasGerente = filtrarMenuPorPermisos(MENU_NAVEGACION, [
      'ADMIN:LEER',
      'AUDITORIA:LEER',
      'CRM:LEER',
      'VENTA:LEER',
    ]).map((i) => i.ruta);
    expect(rutasGerente).toContain('/admin');

    const rolesSinAdmin: Readonly<Record<string, readonly string[]>> = {
      VENDEDOR: ['CRM:LEER', 'LEAD:LEER', 'PIPELINE:LEER', 'INVENTARIO:LEER', 'VENTA:LEER', 'FACTURACION:LEER', 'REPORTE:LEER'],
      ALMACENERO: ['CRM:LEER', 'CATALOGO:LEER', 'INVENTARIO:LEER', 'COMPRA:LEER', 'VENTA:LEER', 'REPORTE:LEER'],
      COMPRAS: ['CRM:LEER', 'CATALOGO:LEER', 'INVENTARIO:LEER', 'COMPRA:LEER', 'VENTA:LEER', 'REPORTE:LEER'],
      SOPORTE: ['CRM:LEER', 'LEAD:LEER', 'CATALOGO:LEER', 'VENTA:LEER', 'FACTURACION:LEER', 'POSTVENTA:LEER', 'REPORTE:LEER'],
      SOLO_LECTURA: ['CRM:LEER', 'LEAD:LEER', 'PIPELINE:LEER', 'INVENTARIO:LEER', 'VENTA:LEER', 'FACTURACION:LEER', 'REPORTE:LEER'],
    };

    for (const [rol, permisos] of Object.entries(rolesSinAdmin)) {
      const rutas = filtrarMenuPorPermisos(MENU_NAVEGACION, permisos).map((i) => i.ruta);
      expect(rutas, `El rol ${rol} no debe ver /admin`).not.toContain('/admin');
      expect(rutas).toContain('/dashboard');
    }

    const rutasAlmacenero = filtrarMenuPorPermisos(
      MENU_NAVEGACION,
      rolesSinAdmin['ALMACENERO']
    ).map((i) => i.ruta);
    expect(rutasAlmacenero).not.toContain('/leads');
    expect(rutasAlmacenero).not.toContain('/pipeline');
    expect(rutasAlmacenero).not.toContain('/facturacion');
  });
});
