import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { ContactoItem, EmpresaItem } from '../../core/models/crm.models';
import { ActividadesCrmComponent } from './actividades/actividades-crm.component';
import { ContactosCrmComponent } from './contactos/contactos-crm.component';
import { EmpresasCrmComponent } from './empresas/empresas-crm.component';

const CONTACTO_DEMO: ContactoItem = {
  id: 1,
  nombres: 'Mariana',
  apellidos: 'Villanueva Soto',
  nombreCompleto: 'Mariana Villanueva Soto',
  tipoDoc: 'DNI',
  numDoc: '45891234',
  cargo: 'Jefa de Abastecimiento',
  fechaNacimiento: '1990-05-12',
  canalPreferido: 'EMAIL',
  cicloVida: 'CLIENTE',
  segmentoRfm: 'VIP',
  propietarioId: 3,
  propietarioNombre: 'Diego Quispe',
  notas: 'Cuenta prioritaria',
  emailPrincipal: 'mariana.villanueva@agroandina.pe',
  telefonoPrincipal: '+51 987 654 321',
  emails: [{ id: 1, email: 'mariana.villanueva@agroandina.pe', principal: true }],
  telefonos: [{ id: 1, telefono: '+51 987 654 321', etiqueta: 'Móvil', principal: true }],
  direcciones: [],
  empresas: [
    {
      empresaId: 10,
      empresaRazonSocial: 'Agroindustrias Andinas S.A.C.',
      empresaRuc: '20550111222',
      rol: 'Decisora de Compras',
      principal: true,
      fechaVinculo: '2026-12-10T10:00:00Z',
    },
  ],
  etiquetas: [{ id: 1, nombre: 'Corporativo', color: '#0F766E' }],
  propiedadesPersonalizadas: { presupuesto_anual: '45000' },
  ultimaActividadEn: '2026-12-10T12:00:00Z',
  ultimaCompraEn: '2026-12-09T18:00:00Z',
  totalComprasCant: 5,
  totalComprasMonto: 12500,
  anonimizado: false,
  archivado: false,
  fechaCreacion: '2026-12-01T10:00:00Z',
  fechaActualizacion: '2026-12-10T12:00:00Z',
};

const EMPRESA_FILIAL_DEMO: EmpresaItem = {
  id: 11,
  razonSocial: 'Agroindustrias Andinas Sucursal Norte S.A.C.',
  nombreComercial: 'AgroAndina Norte',
  ruc: '20550111338',
  rubro: 'Agroindustria',
  tamano: 'MEDIANA',
  sitioWeb: 'https://agroandina.pe',
  telefono: '+51 1 4401100',
  email: 'norte@agroandina.pe',
  matrizId: 10,
  matrizRazonSocial: 'Agroindustrias Andinas S.A.C.',
  propietarioId: 3,
  propietarioNombre: 'Diego Quispe',
  cicloVida: 'OPORTUNIDAD',
  notas: null,
  direcciones: [],
  etiquetas: [],
  propiedadesPersonalizadas: { credito_aprobado: 'true' },
  ultimaActividadEn: '2026-12-10T12:00:00Z',
  archivado: false,
  fechaCreacion: '2026-12-01T10:00:00Z',
  fechaActualizacion: '2026-12-10T12:00:00Z',
};

describe('Vistas CRM Core M2 (Contactos, Empresas con Jerarquia, Ficha 360 y Timeline)', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();

    await TestBed.configureTestingModule({
      imports: [ContactosCrmComponent, EmpresasCrmComponent, ActividadesCrmComponent],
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
      accessToken: 'jwt-crm',
      tokenType: 'Bearer',
      expiresIn: 900,
      expiresAt: new Date(Date.now() + 900_000).toISOString(),
      refreshToken: 'ref-crm',
      usuario: {
        id: 1,
        username: rol.toLowerCase(),
        email: 'crm@yarinal.pe',
        nombreCompleto: 'Usuario CRM',
        roles: [rol],
        permisos,
      },
    });
  }

  it('ContactosCrmComponent debe listar contactos, respetar modo SOLO_LECTURA y abrir Ficha 360 lateral', () => {
    autenticar('SOLO_LECTURA', ['CRM:LEER']);

    const fixture = TestBed.createComponent(ContactosCrmComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/crm/etiquetas').flush([]);
    httpMock
      .expectOne('/api/v1/crm/propiedades?entidadTipo=CONTACTO&soloActivas=true')
      .flush([]);
    httpMock.expectOne('/api/v1/crm/vistas-guardadas?entidad=CONTACTO').flush([]);
    httpMock.expectOne('/api/v1/crm/contactos/buscar').flush({
      content: [CONTACTO_DEMO],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    fixture.detectChanges();
    const htmlTabla = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(htmlTabla).toContain('Mariana Villanueva Soto');
    expect(htmlTabla).toContain('VIP');
    expect(htmlTabla).not.toContain('+ Nuevo contacto');

    // Abrir Ficha 360 lateral
    fixture.componentInstance.abrirFicha360(1);
    httpMock.expectOne('/api/v1/crm/contactos/1/ficha-360').flush({
      contacto: CONTACTO_DEMO,
      consentimientosVigentes: [
        {
          id: 5,
          finalidad: 'COMERCIAL',
          otorgado: true,
          canal: 'WEB',
          evidencia: 'Form #1',
          fecha: '2026-12-10T10:00:00Z',
          registradoPor: 1,
        },
      ],
      resumenOperativo: {
        totalComprasCantidad: 5,
        totalComprasMonto: 12500,
        ultimaCompraEn: '2026-12-09T18:00:00Z',
        oportunidadesAbiertas: 1,
        montoOportunidadesAbiertas: 8000,
        ticketsAbiertos: 0,
      },
      lineaTiempoReciente: [
        {
          id: 90,
          tipo: 'NOTA',
          entidadTipo: 'CONTACTO',
          entidadId: 1,
          contactoId: 1,
          empresaId: null,
          resumen: 'Reunión inicial confirmada',
          detalle: 'Enviar catálogo 2027',
          metadata: null,
          usuarioId: 1,
          username: 'vendedor',
          fechaEvento: '2026-12-10T11:30:00Z',
        },
      ],
    });

    fixture.detectChanges();
    const htmlDrawer = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(htmlDrawer).toContain('CONTACTO #1');
    expect(htmlDrawer).toContain('Agroindustrias Andinas S.A.C.');
  });

  it('EmpresasCrmComponent debe mostrar jerarquia Matriz/Filial y preasignar matriz al crear nueva filial', () => {
    autenticar('GERENTE_VENTAS', ['CRM:LEER', 'CRM:CREAR', 'CRM:EDITAR', 'CRM:EXPORTAR']);

    const fixture = TestBed.createComponent(EmpresasCrmComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/crm/etiquetas').flush([]);
    httpMock.expectOne('/api/v1/crm/propiedades?entidadTipo=EMPRESA&soloActivas=true').flush([]);
    httpMock.expectOne('/api/v1/crm/vistas-guardadas?entidad=EMPRESA').flush([]);

    // 2 llamadas iniciales a /empresas/buscar (catalogo de matrices + listado principal)
    const busquedas = httpMock.match('/api/v1/crm/empresas/buscar');
    expect(busquedas.length).toBe(2);
    for (const req of busquedas) {
      req.flush({
        content: [EMPRESA_FILIAL_DEMO],
        page: 0,
        size: 20,
        totalElements: 1,
        totalPages: 1,
        first: true,
        last: true,
      });
    }

    fixture.detectChanges();
    const html = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(html).toContain('Filial / Sucursal');
    expect(html).toContain('Matriz: Agroindustrias Andinas S.A.C.');

    // Abrir Ficha 360 de casa matriz con 1 filial y disparar alta de nueva filial
    fixture.componentInstance.abrirFicha360(10);
    httpMock.expectOne('/api/v1/crm/empresas/10/ficha-360').flush({
      empresa: {
        ...EMPRESA_FILIAL_DEMO,
        id: 10,
        razonSocial: 'Agroindustrias Andinas S.A.C.',
        matrizId: null,
        matrizRazonSocial: null,
      },
      sucursales: [
        {
          id: 11,
          razonSocial: 'Agroindustrias Andinas Sucursal Norte S.A.C.',
          ruc: '20550111338',
          tamano: 'MEDIANA',
          cicloVida: 'OPORTUNIDAD',
        },
      ],
      contactosVinculados: [],
      resumenOperativo: {
        totalComprasCantidad: 5,
        totalComprasMonto: 12500,
        ultimaCompraEn: null,
        oportunidadesAbiertas: 0,
        montoOportunidadesAbiertas: 0,
        ticketsAbiertos: 0,
      },
      lineaTiempoReciente: [],
    });

    fixture.componentInstance.tabFicha.set('jerarquia');
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'Agroindustrias Andinas Sucursal Norte S.A.C.'
    );

    const matriz = fixture.componentInstance.fichaActual()!.empresa;
    fixture.componentInstance.abrirModalCrearFilial(matriz);
    httpMock.expectOne('/api/v1/crm/empresas/buscar').flush({
      content: [matriz],
      page: 0,
      size: 100,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    expect(fixture.componentInstance.empresaForm.controls.matrizId.value).toBe('10');
  });

  it('ActividadesCrmComponent debe cargar el timeline cronologico y registrar notas nuevas', () => {
    autenticar('VENDEDOR', ['CRM:LEER', 'CRM:EDITAR']);

    const fixture = TestBed.createComponent(ActividadesCrmComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/crm/contactos/buscar').flush({
      content: [CONTACTO_DEMO],
      page: 0,
      size: 25,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    httpMock.expectOne('/api/v1/crm/contactos/1/linea-tiempo?page=0&size=20').flush({
      content: [
        {
          id: 100,
          tipo: 'SISTEMA',
          entidadTipo: 'CONTACTO',
          entidadId: 1,
          contactoId: 1,
          empresaId: null,
          resumen: 'Contacto registrado en CRM',
          detalle: null,
          metadata: { cicloVida: 'CLIENTE' },
          usuarioId: 1,
          username: 'vendedor',
          fechaEvento: '2026-12-10T09:00:00Z',
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'Contacto registrado en CRM'
    );

    fixture.componentInstance.registrarNota({
      resumen: 'Seguimiento telefónico exitoso',
      detalle: 'Solicita cotización formal',
    });

    const postNota = httpMock.expectOne('/api/v1/crm/contactos/1/notas');
    expect(postNota.request.method).toBe('POST');
    postNota.flush({
      id: 101,
      tipo: 'NOTA',
      entidadTipo: 'CONTACTO',
      entidadId: 1,
      contactoId: 1,
      empresaId: null,
      resumen: 'Seguimiento telefónico exitoso',
      detalle: 'Solicita cotización formal',
      metadata: null,
      usuarioId: 1,
      username: 'vendedor',
      fechaEvento: '2026-12-10T14:00:00Z',
    });

    httpMock.expectOne('/api/v1/crm/contactos/1/linea-tiempo?page=0&size=20').flush({
      content: [
        {
          id: 101,
          tipo: 'NOTA',
          entidadTipo: 'CONTACTO',
          entidadId: 1,
          contactoId: 1,
          empresaId: null,
          resumen: 'Seguimiento telefónico exitoso',
          detalle: 'Solicita cotización formal',
          metadata: null,
          usuarioId: 1,
          username: 'vendedor',
          fechaEvento: '2026-12-10T14:00:00Z',
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'Seguimiento telefónico exitoso'
    );
  });
});
