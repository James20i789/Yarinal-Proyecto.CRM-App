import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { ConfiguracionAdminComponent } from './configuracion/configuracion-admin.component';
import { RolesAdminComponent } from './roles/roles-admin.component';
import { UsuariosAdminComponent } from './usuarios/usuarios-admin.component';

describe('Vistas de Administracion M13 (Usuarios, Roles y Configuracion)', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();

    await TestBed.configureTestingModule({
      imports: [UsuariosAdminComponent, RolesAdminComponent, ConfiguracionAdminComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    authService = TestBed.inject(AuthService);
  });

  afterEach(() => {
    httpMock.verify();
    sessionStorage.clear();
  });

  function autenticarConPermisos(rol: string, permisos: readonly string[]): void {
    authService.login({ username: rol.toLowerCase(), password: 'YarinalDemo2026!' }).subscribe();
    httpMock.expectOne('/api/v1/auth/login').flush({
      accessToken: 'jwt-test',
      tokenType: 'Bearer',
      expiresIn: 900,
      expiresAt: new Date(Date.now() + 900_000).toISOString(),
      refreshToken: 'ref-test',
      usuario: {
        id: 1,
        username: rol.toLowerCase(),
        email: 'user@yarinal.pe',
        nombreCompleto: 'Usuario Prueba',
        roles: [rol],
        permisos,
      },
    });
  }

  it('UsuariosAdminComponent debe mostrar listado paginado y ocultar alta en modo solo lectura', () => {
    autenticarConPermisos('GERENTE_VENTAS', ['ADMIN:LEER']);

    const fixture = TestBed.createComponent(UsuariosAdminComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/admin/roles').flush([
      { id: 1, codigo: 'ADMIN', nombre: 'Admin', descripcion: null, esSistema: true, permisos: [] },
    ]);
    httpMock.expectOne('/api/v1/admin/usuarios?page=0&size=10').flush({
      content: [
        {
          id: 1,
          username: 'admin',
          email: 'admin@yarinal.pe',
          nombreCompleto: 'Carlos Mendoza',
          telefono: null,
          activo: true,
          intentosFallidos: 0,
          bloqueadoHasta: null,
          ultimoAcceso: '2026-12-09T20:00:00Z',
          roles: ['ADMIN'],
          fechaCreacion: '2026-12-09T19:00:00Z',
        },
      ],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    fixture.detectChanges();
    const html = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(html).toContain('Carlos Mendoza');
    expect(html).not.toContain('+ Nuevo usuario');
  });

  it('RolesAdminComponent debe proteger los permisos nucleares del rol ADMIN', () => {
    autenticarConPermisos('ADMIN', ['ADMIN:LEER', 'ADMIN:EDITAR']);

    const fixture = TestBed.createComponent(RolesAdminComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/admin/roles').flush([
      {
        id: 1,
        codigo: 'ADMIN',
        nombre: 'Administrador General',
        descripcion: null,
        esSistema: true,
        permisos: ['ADMIN:LEER', 'CRM:LEER'],
      },
    ]);
    httpMock.expectOne('/api/v1/admin/permisos').flush([
      { id: 1, codigo: 'ADMIN:LEER', modulo: 'ADMIN', accion: 'LEER', descripcion: 'Leer admin' },
      { id: 2, codigo: 'CRM:LEER', modulo: 'CRM', accion: 'LEER', descripcion: 'Leer CRM' },
    ]);

    fixture.detectChanges();
    const comp = fixture.componentInstance;
    expect(comp.esPermisoProtegido('ADMIN', 'ADMIN:LEER')).toBe(true);
    comp.alternarPermiso('ADMIN:LEER');
    expect(comp.permisosMarcados()).toContain('ADMIN:LEER');

    comp.alternarPermiso('CRM:LEER');
    expect(comp.permisosMarcados()).not.toContain('CRM:LEER');
  });

  it('ConfiguracionAdminComponent debe cargar empresa, impuestos y series documentales', () => {
    autenticarConPermisos('ADMIN', ['ADMIN:LEER', 'ADMIN:CREAR', 'ADMIN:EDITAR']);

    const fixture = TestBed.createComponent(ConfiguracionAdminComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/admin/configuracion-empresa').flush({
      id: 1,
      nombreComercial: 'Yarinal CRM App',
      razonSocial: 'Yarinal Comercial S.A.C.',
      ruc: '20601234567',
      direccionFiscal: null,
      telefono: null,
      emailContacto: null,
      moneda: 'PEN',
      zonaHoraria: 'America/Lima',
      impuestoDefecto: {
        id: 1,
        codigo: 'IGV18',
        nombre: 'IGV 18%',
        tasa: 18,
        tipo: 'AFECTO',
        porDefecto: true,
        activo: true,
      },
      logoUrl: null,
      fechaActualizacion: '2026-12-09T20:00:00Z',
    });
    httpMock.expectOne('/api/v1/admin/impuestos?page=0&size=50').flush({
      content: [
        {
          id: 1,
          codigo: 'IGV18',
          nombre: 'IGV 18%',
          tasa: 18,
          tipo: 'AFECTO',
          porDefecto: true,
          activo: true,
        },
      ],
      page: 0,
      size: 50,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    httpMock.expectOne('/api/v1/admin/series?page=0&size=50').flush({
      content: [
        {
          id: 1,
          tipoDocumento: 'FAC',
          serie: 'B001',
          correlativoActual: 0,
          longitudCorrelativo: 6,
          proximoEjemplo: 'B001-000001',
          activo: true,
        },
      ],
      page: 0,
      size: 50,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    fixture.detectChanges();
    const html = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(html).toContain('IGV 18%');
    expect(html).toContain('B001-000001');
  });
});
