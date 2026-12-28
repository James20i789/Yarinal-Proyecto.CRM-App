import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import {
  ConversionLeadResponse,
  ImportacionCsvLeadResponse,
  LeadItem,
  ReglaScoringLeadItem,
} from '../../core/models/lead.models';
import { BandejaLeadsComponent } from './bandeja/bandeja-leads.component';
import { FormularioPublicoLeadComponent } from './formulario-publico/formulario-publico-lead.component';
import { ImportarCsvLeadsComponent } from './importar/importar-csv-leads.component';
import { ScoringLeadsComponent } from './scoring/scoring-leads.component';

const LEAD_DEMO: LeadItem = {
  id: 1,
  nombres: 'Camila',
  apellidos: 'Rojas Paredes',
  nombreCompleto: 'Camila Rojas Paredes',
  email: 'camila.rojas@norteindustrial.pe',
  telefono: '+51 988 111 222',
  empresaNombre: 'Norte Industrial S.A.C.',
  empresaRuc: '20601234567',
  cargo: 'Gerente de Operaciones',
  fuente: 'WEB',
  utmSource: 'google',
  utmMedium: 'cpc',
  utmCampaign: 'campana_q2',
  estado: 'NUEVO',
  motivoDescarte: null,
  score: 75,
  propietarioId: 3,
  propietarioNombre: 'Diego Quispe',
  equipoId: 1,
  equipoNombre: 'Ventas Corporativas',
  notas: 'Interesada en demo ERP+CRM',
  ultimaActividadEn: '2026-12-10T10:00:00Z',
  contactoId: null,
  empresaId: null,
  oportunidadId: null,
  archivado: false,
  fechaCreacion: '2026-12-10T09:00:00Z',
  fechaActualizacion: '2026-12-10T10:00:00Z',
};

const REGLA_DEMO: ReglaScoringLeadItem = {
  id: 1,
  codigo: 'TIENE_EMAIL',
  nombre: 'Correo electrónico presente',
  criterio: 'TIENE_EMAIL',
  valorCriterio: null,
  puntos: 15,
  activo: true,
  fechaActualizacion: '2026-12-10T09:00:00Z',
};

describe('Vistas Captacion de Leads M1 (Bandeja, Scoring, Importacion CSV y Formulario Publico)', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();

    await TestBed.configureTestingModule({
      imports: [
        BandejaLeadsComponent,
        ImportarCsvLeadsComponent,
        ScoringLeadsComponent,
        FormularioPublicoLeadComponent,
      ],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: convertToParamMap({
                utm_source: 'linkedin',
                utm_medium: 'paid_social',
                utm_campaign: 'b2b_2026',
                equipoId: '2',
              }),
            },
          },
        },
      ],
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
    const req = httpMock.expectOne('/api/v1/auth/login');
    req.flush({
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

  it('BandejaLeadsComponent respeta RBAC de solo lectura, transiciona estado y ejecuta conversion atomica', () => {
    autenticar('SOLO_LECTURA', ['LEAD:LEER']);

    const fixtureLectura = TestBed.createComponent(BandejaLeadsComponent);
    fixtureLectura.detectChanges();

    const reqBuscar = httpMock.expectOne('/api/v1/leads/buscar');
    reqBuscar.flush({
      content: [LEAD_DEMO],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    fixtureLectura.detectChanges();

    const htmlLectura = fixtureLectura.nativeElement.textContent as string;
    expect(htmlLectura).toContain('Camila Rojas Paredes');
    expect(htmlLectura).not.toContain('+ Nuevo lead');
    expect(htmlLectura).not.toContain('Recalcular Scoring');

    // Ahora con permisos completos de operacion
    autenticar('ADMIN', ['LEAD:LEER', 'LEAD:CREAR', 'LEAD:EDITAR', 'LEAD:EXPORTAR']);
    const fixtureAdmin = TestBed.createComponent(BandejaLeadsComponent);
    fixtureAdmin.detectChanges();

    httpMock.expectOne('/api/v1/leads/buscar').flush({
      content: [LEAD_DEMO],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    fixtureAdmin.detectChanges();

    const comp = fixtureAdmin.componentInstance;
    comp.abrirDetalle(LEAD_DEMO);
    httpMock.expectOne('/api/v1/leads/1/historial-estados').flush([]);

    // Transicion de estado NUEVO -> CONTACTADO
    comp.cambiarEstadoLead(LEAD_DEMO, 'CONTACTADO');
    const reqEstado = httpMock.expectOne('/api/v1/leads/1/estado');
    expect(reqEstado.request.method).toBe('PATCH');
    expect(reqEstado.request.body.estado).toBe('CONTACTADO');
    const leadContactado: LeadItem = { ...LEAD_DEMO, estado: 'CONTACTADO' };
    reqEstado.flush(leadContactado);
    httpMock.expectOne('/api/v1/leads/1/historial-estados').flush([]);
    httpMock.expectOne('/api/v1/leads/buscar').flush({
      content: [leadContactado],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    expect(comp.leadActivo()?.estado).toBe('CONTACTADO');

    // Conversion atomica
    comp.convertirLead(leadContactado);
    const reqConv = httpMock.expectOne('/api/v1/leads/1/convertir');
    expect(reqConv.request.method).toBe('POST');
    const respConv: ConversionLeadResponse = {
      lead: { ...leadContactado, estado: 'CONVERTIDO', contactoId: 42, empresaId: 18 },
      contactoId: 42,
      empresaId: 18,
      contactoCreado: true,
      empresaCreada: true,
    };
    reqConv.flush(respConv);
    httpMock.expectOne('/api/v1/leads/1/historial-estados').flush([]);
    httpMock.expectOne('/api/v1/leads/buscar').flush({
      content: [respConv.lead],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    expect(comp.leadActivo()?.estado).toBe('CONVERTIDO');
    expect(comp.leadActivo()?.contactoId).toBe(42);
    expect(comp.leadActivo()?.empresaId).toBe(18);
  });

  it('ImportarCsvLeadsComponent ejecuta vista previa con conteos y confirmacion de importacion', () => {
    autenticar('ADMIN', ['LEAD:LEER', 'LEAD:CREAR']);

    const fixture = TestBed.createComponent(ImportarCsvLeadsComponent);
    const comp = fixture.componentInstance;
    fixture.detectChanges();

    comp.cargarCsvEjemplo();
    comp.analizarVistaPrevia();

    const reqPreview = httpMock.expectOne('/api/v1/leads/importar/vista-previa');
    expect(reqPreview.request.method).toBe('POST');
    const previewRes: ImportacionCsvLeadResponse = {
      soloVistaPrevia: true,
      cabecerasDetectadas: ['nombres', 'apellidos', 'email'],
      totalFilas: 3,
      validasOCreadas: 1,
      duplicados: 1,
      errores: 1,
      filas: [
        {
          numeroFila: 2,
          estado: 'VALIDA',
          nombres: 'Valeria',
          apellidos: 'Mendoza',
          email: 'valeria@ejemplo.pe',
          telefono: '+51987654321',
          leadId: null,
          detalle: 'Lista para importar',
        },
        {
          numeroFila: 3,
          estado: 'DUPLICADO',
          nombres: 'Mateo',
          apellidos: 'Quispe',
          email: 'mateo@ejemplo.pe',
          telefono: '+51912345678',
          leadId: null,
          detalle: 'Correo ya registrado',
        },
        {
          numeroFila: 4,
          estado: 'ERROR',
          nombres: '',
          apellidos: 'SinNombre',
          email: null,
          telefono: null,
          leadId: null,
          detalle: 'Falta nombre obligatorio',
        },
      ],
    };
    reqPreview.flush(previewRes);
    fixture.detectChanges();

    expect(comp.resultado()?.validasOCreadas).toBe(1);
    expect(comp.resultado()?.duplicados).toBe(1);
    expect(comp.resultado()?.errores).toBe(1);

    comp.confirmarImportacion();
    const reqImport = httpMock.expectOne('/api/v1/leads/importar');
    expect(reqImport.request.method).toBe('POST');
    reqImport.flush({ ...previewRes, soloVistaPrevia: false });
    expect(comp.resultado()?.soloVistaPrevia).toBe(false);
  });

  it('FormularioPublicoLeadComponent captura UTM desde URL, envia POST publico y maneja HTTP 429', () => {
    const fixture = TestBed.createComponent(FormularioPublicoLeadComponent);
    const comp = fixture.componentInstance;
    fixture.detectChanges();

    expect(comp.utmSource()).toBe('linkedin');
    expect(comp.utmMedium()).toBe('paid_social');
    expect(comp.utmCampaign()).toBe('b2b_2026');
    expect(comp.equipoId()).toBe(2);

    // Debe exigir consentimiento explicito de privacidad antes de enviar
    comp.formPublico.patchValue({
      nombres: 'Lucia',
      apellidos: 'Salazar',
      email: 'lucia.salazar@empresa.pe',
      telefono: '+51999111222',
    });
    expect(comp.formPublico.invalid).toBe(true);
    comp.enviarSolicitud();
    httpMock.expectNone('/api/v1/public/leads');

    comp.formPublico.patchValue({ aceptaPrivacidad: true });
    comp.enviarSolicitud();

    const reqOk = httpMock.expectOne('/api/v1/public/leads');
    expect(reqOk.request.method).toBe('POST');
    expect(reqOk.request.body.utmSource).toBe('linkedin');
    expect(reqOk.request.body.equipoId).toBe(2);
    reqOk.flush({
      referenciaId: 99,
      mensaje: 'Solicitud recibida correctamente.',
      recibidoEnUtc: '2026-12-11T03:00:00Z',
    });
    expect(comp.respuestaExitosa()?.referenciaId).toBe(99);

    // Simular 429 Too Many Requests en un segundo intento
    comp.reiniciarFormulario();
    comp.formPublico.patchValue({
      nombres: 'Lucia',
      apellidos: 'Salazar',
      email: 'lucia.salazar@empresa.pe',
      aceptaPrivacidad: true,
    });
    comp.enviarSolicitud();

    const req429 = httpMock.expectOne('/api/v1/public/leads');
    req429.flush(
      { mensaje: 'Demasiadas solicitudes', reintentarEnSegundos: 45 },
      { status: 429, statusText: 'Too Many Requests' }
    );
    expect(comp.mensajeError()).toContain('45 segundos');
  });

  it('ScoringLeadsComponent lista reglas y dispara recalculo masivo', () => {
    autenticar('ADMIN', ['LEAD:LEER', 'LEAD:EDITAR', 'LEAD:ELIMINAR']);

    const fixture = TestBed.createComponent(ScoringLeadsComponent);
    const comp = fixture.componentInstance;
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/leads/reglas-scoring').flush([REGLA_DEMO]);
    fixture.detectChanges();
    expect(comp.reglas().length).toBe(1);

    comp.recalcularTodos();
    const reqRecalc = httpMock.expectOne('/api/v1/leads/recalcular-scoring');
    expect(reqRecalc.request.method).toBe('POST');
    reqRecalc.flush({ leadsActualizados: 12 });
    expect(comp.mensajeExito()).toContain('12 leads');
  });
});
