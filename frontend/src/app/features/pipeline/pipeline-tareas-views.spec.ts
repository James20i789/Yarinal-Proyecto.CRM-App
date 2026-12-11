import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import {
  ForecastPipelineResponse,
  MisTareasHoyResponse,
  OportunidadItem,
  PipelineItem,
  TableroKanbanResponse,
  TareaItem,
} from '../../core/models/pipeline-tarea.models';
import { OportunidadesForecastComponent } from './forecast/oportunidades-forecast.component';
import { KanbanPipelineComponent } from './kanban/kanban-pipeline.component';
import { TareasAgendaComponent } from './tareas/tareas-agenda.component';

const PIPELINE_DEMO: PipelineItem = {
  id: 1,
  nombre: 'Pipeline Comercial Principal',
  descripcion: 'Embudo B2B',
  porDefecto: true,
  activo: true,
  etapas: [
    {
      id: 10,
      pipelineId: 1,
      nombre: 'Prospeccion',
      orden: 1,
      probabilidad: 10,
      tipo: 'ABIERTA',
      color: '#64748B',
      camposObligatorios: [],
      activo: true,
    },
    {
      id: 11,
      pipelineId: 1,
      nombre: 'Propuesta Enviada',
      orden: 3,
      probabilidad: 50,
      tipo: 'ABIERTA',
      color: '#2563EB',
      camposObligatorios: ['monto', 'fechaCierreEsp'],
      activo: true,
    },
  ],
  fechaActualizacion: '2026-12-11T10:00:00Z',
};

const OP_DEMO: OportunidadItem = {
  id: 100,
  nombre: 'Renovacion ERP AgroAndina',
  pipelineId: 1,
  pipelineNombre: 'Pipeline Comercial Principal',
  etapaId: 10,
  etapaNombre: 'Prospeccion',
  etapaOrden: 1,
  contactoId: 1,
  contactoNombre: 'Mariana Villanueva',
  empresaId: 1,
  empresaRazonSocial: 'Agroindustrias Andinas S.A.C.',
  leadOrigenId: null,
  monto: 30000,
  moneda: 'PEN',
  probabilidad: 10,
  montoPonderado: 3000,
  fechaCierreEsp: '2026-12-30',
  fechaCierreReal: null,
  estado: 'ABIERTA',
  motivoCierreId: null,
  motivoCierreNombre: null,
  motivoCierreDetalle: null,
  propietarioId: 3,
  propietarioNombre: 'Diego Quispe',
  equipoId: 1,
  equipoNombre: 'Equipo Comercial Lima',
  notas: null,
  ultimaActividadEn: '2026-12-11T10:00:00Z',
  etapaIngresadaEn: '2026-12-11T09:00:00Z',
  archivado: false,
  fechaCreacion: '2026-12-11T09:00:00Z',
  fechaActualizacion: '2026-12-11T10:00:00Z',
};

const TABLERO_DEMO: TableroKanbanResponse = {
  pipelineId: 1,
  pipelineNombre: 'Pipeline Comercial Principal',
  totalOportunidadesAbiertas: 1,
  montoTotalAbierto: 30000,
  forecastPonderadoTotal: 3000,
  montoGanado: 0,
  totalGanadas: 0,
  totalPerdidas: 0,
  columnas: [
    {
      etapa: PIPELINE_DEMO.etapas[0],
      totalOportunidades: 1,
      montoTotal: 30000,
      montoPonderado: 3000,
      oportunidades: [OP_DEMO],
    },
    {
      etapa: PIPELINE_DEMO.etapas[1],
      totalOportunidades: 0,
      montoTotal: 0,
      montoPonderado: 0,
      oportunidades: [],
    },
  ],
};

const TAREA_DEMO: TareaItem = {
  id: 50,
  titulo: 'Llamar para cerrar propuesta',
  descripcion: 'Confirmar alcance',
  tipo: 'LLAMADA',
  prioridad: 'ALTA',
  estado: 'PENDIENTE',
  fechaVencimiento: '2026-12-11T18:00:00Z',
  fechaCompletada: null,
  recordatorioEn: null,
  vencida: false,
  entidadTipo: 'OPORTUNIDAD',
  entidadId: 100,
  contactoId: 1,
  contactoNombre: 'Mariana Villanueva',
  empresaId: 1,
  empresaRazonSocial: 'Agroindustrias Andinas S.A.C.',
  oportunidadId: 100,
  oportunidadNombre: 'Renovacion ERP AgroAndina',
  responsableId: 3,
  responsableNombre: 'Diego Quispe',
  resultado: null,
  archivado: false,
  fechaCreacion: '2026-12-11T09:00:00Z',
  fechaActualizacion: '2026-12-11T09:00:00Z',
};

describe('Vistas M3 Pipeline Kanban / Forecast y M4 Mis Tareas de Hoy', () => {
  let httpMock: HttpTestingController;
  let authService: AuthService;

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [KanbanPipelineComponent, OportunidadesForecastComponent, TareasAgendaComponent],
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
        id: 2,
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

  it('KanbanPipelineComponent carga columnas, respeta RBAC y ejecuta cierre y reapertura', () => {
    autenticar('SOLO_LECTURA', ['PIPELINE:LEER']);
    const fixtureLectura = TestBed.createComponent(KanbanPipelineComponent);
    fixtureLectura.detectChanges();

    httpMock.expectOne('/api/v1/pipelines').flush([PIPELINE_DEMO]);
    httpMock.expectOne('/api/v1/pipelines/motivos-cierre').flush([]);
    httpMock.expectOne('/api/v1/oportunidades/kanban?pipelineId=1').flush(TABLERO_DEMO);
    fixtureLectura.detectChanges();

    const htmlLectura = fixtureLectura.nativeElement.textContent as string;
    expect(htmlLectura).toContain('Renovacion ERP AgroAndina');
    expect(htmlLectura).not.toContain('+ Nueva oportunidad');

    // Con permisos de Gerente (incluye PIPELINE:ELIMINAR para reapertura)
    autenticar('GERENTE_VENTAS', ['PIPELINE:LEER', 'PIPELINE:CREAR', 'PIPELINE:EDITAR', 'PIPELINE:ELIMINAR']);
    const fixtureGer = TestBed.createComponent(KanbanPipelineComponent);
    fixtureGer.detectChanges();
    httpMock.expectOne('/api/v1/pipelines').flush([PIPELINE_DEMO]);
    httpMock.expectOne('/api/v1/pipelines/motivos-cierre').flush([]);
    httpMock.expectOne('/api/v1/oportunidades/kanban?pipelineId=1').flush(TABLERO_DEMO);

    const comp = fixtureGer.componentInstance;
    comp.abrirDetalle(OP_DEMO);
    httpMock.expectOne('/api/v1/oportunidades/100/historial-etapas').flush([]);
    httpMock.expectOne('/api/v1/oportunidades/100/historial-estados').flush([]);

    // Cierre como GANADA
    comp.formCierre.patchValue({ estadoFinal: 'GANADA', motivoDetalle: 'OC aprobada' });
    comp.cerrarOportunidad(OP_DEMO);
    const reqCerrar = httpMock.expectOne('/api/v1/oportunidades/100/cerrar');
    expect(reqCerrar.request.method).toBe('POST');
    const opGanada: OportunidadItem = { ...OP_DEMO, estado: 'GANADA', probabilidad: 100, montoPonderado: 30000 };
    reqCerrar.flush(opGanada);
    httpMock.expectOne('/api/v1/oportunidades/100/historial-etapas').flush([]);
    httpMock.expectOne('/api/v1/oportunidades/100/historial-estados').flush([]);
    httpMock.expectOne('/api/v1/oportunidades/kanban?pipelineId=1').flush(TABLERO_DEMO);
    expect(comp.opActiva()?.estado).toBe('GANADA');

    // Reapertura
    comp.etapaReaperturaId = 10;
    comp.motivoReapertura = 'Adenda comercial';
    comp.reabrirOportunidad(opGanada);
    const reqReabrir = httpMock.expectOne('/api/v1/oportunidades/100/reabrir');
    expect(reqReabrir.request.method).toBe('POST');
    reqReabrir.flush(OP_DEMO);
    httpMock.expectOne('/api/v1/oportunidades/100/historial-etapas').flush([]);
    httpMock.expectOne('/api/v1/oportunidades/100/historial-estados').flush([]);
    httpMock.expectOne('/api/v1/oportunidades/kanban?pipelineId=1').flush(TABLERO_DEMO);
    expect(comp.opActiva()?.estado).toBe('ABIERTA');
  });

  it('OportunidadesForecastComponent renderiza pronostico ponderado y lista paginada', () => {
    autenticar('ADMIN', ['PIPELINE:LEER', 'PIPELINE:EXPORTAR']);
    const fixture = TestBed.createComponent(OportunidadesForecastComponent);
    fixture.detectChanges();

    httpMock.expectOne('/api/v1/pipelines').flush([PIPELINE_DEMO]);
    const fc: ForecastPipelineResponse = {
      pipelineId: 1,
      pipelineNombre: 'Pipeline Comercial Principal',
      totalAbiertas: 1,
      montoTotalAbierto: 30000,
      forecastPonderadoTotal: 15000,
      totalGanadas: 2,
      montoGanadoTotal: 60000,
      totalPerdidas: 1,
      tasaConversionPorcentaje: 66.67,
      porEtapa: [
        { etapaId: 11, etapaNombre: 'Propuesta Enviada', probabilidad: 50, cantidad: 1, montoTotal: 30000, montoPonderado: 15000 },
      ],
      porPropietario: [
        { propietarioId: 3, propietarioNombre: 'Diego Quispe', cantidadAbiertas: 1, montoAbierto: 30000, forecastPonderado: 15000, cantidadGanadas: 2, montoGanado: 60000 },
      ],
    };
    httpMock.expectOne('/api/v1/oportunidades/forecast').flush(fc);
    httpMock.expectOne('/api/v1/oportunidades/buscar').flush({
      content: [OP_DEMO],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    fixture.detectChanges();

    const html = fixture.nativeElement.textContent as string;
    expect(html).toContain('15,000.00');
    expect(html).toContain('Diego Quispe');
    expect(html).toContain('Renovacion ERP AgroAndina');
  });

  it('TareasAgendaComponent carga Mis tareas de hoy y completa tarea con resultado', () => {
    autenticar('VENDEDOR', ['ACTIVIDAD:LEER', 'ACTIVIDAD:CREAR', 'ACTIVIDAD:EDITAR']);
    const fixture = TestBed.createComponent(TareasAgendaComponent);
    fixture.detectChanges();

    const bandeja: MisTareasHoyResponse = {
      responsableId: 3,
      responsableNombre: 'Diego Quispe',
      totalVencidas: 0,
      totalHoy: 1,
      totalProximas: 0,
      vencidas: [],
      hoy: [TAREA_DEMO],
      proximas: [],
    };
    httpMock.expectOne('/api/v1/tareas/mis-tareas-hoy').flush(bandeja);
    httpMock.expectOne('/api/v1/tareas/buscar').flush({
      content: [TAREA_DEMO],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.misTareas()?.totalHoy).toBe(1);

    comp.tareaCompletando.set(TAREA_DEMO);
    comp.resultadoCompletar = 'Propuesta aceptada por cliente';
    comp.confirmarCompletar();

    const reqComp = httpMock.expectOne('/api/v1/tareas/50/completar');
    expect(reqComp.request.method).toBe('PATCH');
    expect(reqComp.request.body.resultado).toBe('Propuesta aceptada por cliente');
    reqComp.flush({ ...TAREA_DEMO, estado: 'COMPLETADA', resultado: 'Propuesta aceptada por cliente' });

    httpMock.expectOne('/api/v1/tareas/mis-tareas-hoy').flush({ ...bandeja, totalHoy: 0, hoy: [] });
    httpMock.expectOne('/api/v1/tareas/buscar').flush({
      content: [{ ...TAREA_DEMO, estado: 'COMPLETADA' }],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    expect(comp.mensajeExito()).toContain('completada');
  });
});
