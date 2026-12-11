import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import { EntidadActividad } from '../../../core/models/crm.models';
import {
  ESTADOS_TAREA,
  EstadoTarea,
  FiltroTareaRequest,
  MisTareasHoyResponse,
  PRIORIDADES_TAREA,
  PrioridadTarea,
  TIPOS_TAREA,
  TareaItem,
  TareaRequest,
  TipoTarea,
  varianteEstadoTarea,
  variantePrioridadTarea,
} from '../../../core/models/pipeline-tarea.models';
import { TareaApiService } from '../../../core/services/tarea-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

@Component({
  selector: 'app-tareas-agenda',
  imports: [
    ReactiveFormsModule,
    FormsModule,
    DatePipe,
    BadgeEstadoComponent,
    DataTableComponent,
    KpiCardComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-tareas">
      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <!-- Bandeja Mis Tareas de Hoy -->
      @if (misTareas(); as bandeja) {
        <div class="grilla-kpis">
          <app-kpi-card etiqueta="Vencidas" [valor]="String(bandeja.totalVencidas)" detalle="Requieren atención inmediata" />
          <app-kpi-card etiqueta="Para hoy" [valor]="String(bandeja.totalHoy)" [detalle]="'Responsable: ' + bandeja.responsableNombre" />
          <app-kpi-card etiqueta="Próximas" [valor]="String(bandeja.totalProximas)" detalle="Programadas en agenda" />
        </div>

        <div class="grilla-bandeja">
          <section class="panel-superficie bloque-grupo">
            <h3 class="titulo-grupo titulo-vencidas">Vencidas ({{ bandeja.totalVencidas }})</h3>
            @for (t of bandeja.vencidas; track t.id) {
              <article class="tarjeta-tarea">
                <div class="tar-top">
                  <strong>{{ t.titulo }}</strong>
                  <app-badge-estado [texto]="t.prioridad" [variante]="variantePrioridad(t.prioridad)" />
                </div>
                <div class="dato-sec">{{ t.tipo }} · Vence {{ t.fechaVencimiento | date:'yyyy-MM-dd HH:mm' }}</div>
                @if (t.oportunidadNombre || t.contactoNombre || t.empresaRazonSocial) {
                  <div class="dato-sec">Vínculo: {{ t.oportunidadNombre || t.empresaRazonSocial || t.contactoNombre }}</div>
                }
                @if (puedeEditar()) {
                  <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCompletar(t)">Completar</button>
                }
              </article>
            } @empty {
              <p class="dato-sec">Sin tareas vencidas.</p>
            }
          </section>

          <section class="panel-superficie bloque-grupo">
            <h3 class="titulo-grupo titulo-hoy">Hoy ({{ bandeja.totalHoy }})</h3>
            @for (t of bandeja.hoy; track t.id) {
              <article class="tarjeta-tarea">
                <div class="tar-top">
                  <strong>{{ t.titulo }}</strong>
                  <app-badge-estado [texto]="t.prioridad" [variante]="variantePrioridad(t.prioridad)" />
                </div>
                <div class="dato-sec">{{ t.tipo }} · {{ t.fechaVencimiento | date:'HH:mm' }}</div>
                @if (t.oportunidadNombre || t.contactoNombre || t.empresaRazonSocial) {
                  <div class="dato-sec">Vínculo: {{ t.oportunidadNombre || t.empresaRazonSocial || t.contactoNombre }}</div>
                }
                @if (puedeEditar()) {
                  <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCompletar(t)">Completar</button>
                }
              </article>
            } @empty {
              <p class="dato-sec">Sin tareas pendientes para hoy.</p>
            }
          </section>

          <section class="panel-superficie bloque-grupo">
            <h3 class="titulo-grupo">Próximas ({{ bandeja.totalProximas }})</h3>
            @for (t of bandeja.proximas; track t.id) {
              <article class="tarjeta-tarea">
                <div class="tar-top">
                  <strong>{{ t.titulo }}</strong>
                  <app-badge-estado [texto]="t.prioridad" [variante]="variantePrioridad(t.prioridad)" />
                </div>
                <div class="dato-sec">{{ t.tipo }} · {{ t.fechaVencimiento | date:'yyyy-MM-dd HH:mm' }}</div>
                @if (t.oportunidadNombre || t.contactoNombre || t.empresaRazonSocial) {
                  <div class="dato-sec">Vínculo: {{ t.oportunidadNombre || t.empresaRazonSocial || t.contactoNombre }}</div>
                }
                @if (puedeEditar()) {
                  <button type="button" class="btn btn-secundario btn-sm" (click)="abrirModalCompletar(t)">Completar</button>
                }
              </article>
            } @empty {
              <p class="dato-sec">Sin tareas próximas.</p>
            }
          </section>
        </div>
      }

      <!-- Agenda completa filtrable -->
      <div class="barra-filtros panel-superficie">
        <div class="campo-formulario filtro-q">
          <label for="tar-q">Buscar en agenda</label>
          <input id="tar-q" class="control-input" [(ngModel)]="filtroQ" placeholder="Título de la tarea..." (keyup.enter)="aplicarFiltros()" />
        </div>
        <div class="campo-formulario">
          <label for="tar-est">Estado</label>
          <select id="tar-est" class="control-input" [(ngModel)]="filtroEstado" (change)="aplicarFiltros()">
            <option value="">Todos</option>
            @for (e of estadosTarea; track e) {
              <option [value]="e">{{ e }}</option>
            }
          </select>
        </div>
        <div class="campo-formulario">
          <label for="tar-pri">Prioridad</label>
          <select id="tar-pri" class="control-input" [(ngModel)]="filtroPrioridad" (change)="aplicarFiltros()">
            <option value="">Todas</option>
            @for (p of prioridades; track p) {
              <option [value]="p">{{ p }}</option>
            }
          </select>
        </div>
        <label class="check-linea">
          <input type="checkbox" [(ngModel)]="filtroSoloVencidas" (change)="aplicarFiltros()" />
          <span>Solo vencidas</span>
        </label>
        <div class="acciones-barra">
          <button type="button" class="btn btn-secundario btn-sm" (click)="aplicarFiltros()">Buscar</button>
          @if (puedeCrear()) {
            <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">+ Nueva tarea</button>
          }
        </div>
      </div>

      <app-data-table
        ariaLabel="Agenda completa de tareas"
        etiquetaEntidad="tareas"
        [cargando]="cargandoAgenda()"
        [error]="errorTabla()"
        [vacio]="tareas().length === 0"
        [pagina]="pagina()"
        (cambioPagina)="irAPagina($event)"
        (cambioTamano)="cambiarTamano($event)"
        (reintentar)="cargarAgenda()"
      >
        <table class="tabla-datos">
          <thead>
            <tr>
              <th>Tarea</th>
              <th>Tipo / Prioridad</th>
              <th>Estado</th>
              <th>Vencimiento</th>
              <th>Vínculo</th>
              <th>Responsable</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (t of tareas(); track t.id) {
              <tr>
                <td>
                  <strong>{{ t.titulo }}</strong>
                  @if (t.resultado) {
                    <div class="dato-sec">Resultado: {{ t.resultado }}</div>
                  }
                </td>
                <td>
                  <app-badge-estado [texto]="t.tipo" variante="neutro" />
                  <app-badge-estado [texto]="t.prioridad" [variante]="variantePrioridad(t.prioridad)" />
                </td>
                <td><app-badge-estado [texto]="t.estado" [variante]="varianteEstado(t.estado)" /></td>
                <td>{{ t.fechaVencimiento | date:'yyyy-MM-dd HH:mm' }}</td>
                <td>{{ t.oportunidadNombre || t.empresaRazonSocial || t.contactoNombre || (t.entidadTipo ? t.entidadTipo + ' #' + t.entidadId : '—') }}</td>
                <td>{{ t.responsableNombre }}</td>
                <td class="acciones-celda">
                  @if (puedeEditar() && t.estado !== 'COMPLETADA' && t.estado !== 'CANCELADA') {
                    <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCompletar(t)">Completar</button>
                  }
                  @if (puedeEliminar()) {
                    <button type="button" class="btn btn-peligro btn-sm" (click)="archivarTarea(t)">Eliminar</button>
                  }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </app-data-table>

      <!-- Modal Crear Tarea -->
      <dialog #modalCrear class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Nueva tarea</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalCrear()">Cerrar</button>
        </div>
        <form [formGroup]="formTarea" (ngSubmit)="guardarTarea()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="campo-formulario">
              <label for="nt-titulo">Título *</label>
              <input id="nt-titulo" class="control-input" formControlName="titulo" placeholder="Ej: Llamar para confirmar propuesta" />
            </div>
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="nt-tipo">Tipo *</label>
                <select id="nt-tipo" class="control-input" formControlName="tipo">
                  @for (tp of tiposTarea; track tp) {
                    <option [value]="tp">{{ tp }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="nt-pri">Prioridad *</label>
                <select id="nt-pri" class="control-input" formControlName="prioridad">
                  @for (p of prioridades; track p) {
                    <option [value]="p">{{ p }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="nt-venc">Fecha y hora vencimiento *</label>
                <input id="nt-venc" type="datetime-local" class="control-input" formControlName="fechaVencimientoLocal" />
              </div>
              <div class="campo-formulario">
                <label for="nt-ent">Entidad vinculada</label>
                <select id="nt-ent" class="control-input" formControlName="entidadTipo">
                  <option value="">Sin vínculo</option>
                  <option value="OPORTUNIDAD">OPORTUNIDAD</option>
                  <option value="CONTACTO">CONTACTO</option>
                  <option value="EMPRESA">EMPRESA</option>
                  <option value="LEAD">LEAD</option>
                </select>
              </div>
              <div class="campo-formulario">
                <label for="nt-ent-id">ID de la entidad</label>
                <input id="nt-ent-id" type="number" class="control-input" formControlName="entidadId" />
              </div>
            </div>
            <div class="campo-formulario">
              <label for="nt-desc">Descripción</label>
              <textarea id="nt-desc" rows="2" class="control-input" formControlName="descripcion"></textarea>
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalCrear()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formTarea.invalid">
              {{ guardando() ? 'Guardando...' : 'Crear tarea' }}
            </button>
          </div>
        </form>
      </dialog>

      <!-- Modal Completar Tarea -->
      <dialog #modalCompletar class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Completar tarea</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalCompletar()">Cerrar</button>
        </div>
        <div class="modal-cuerpo">
          @if (tareaCompletando(); as tc) {
            <p><strong>{{ tc.titulo }}</strong></p>
            <div class="campo-formulario">
              <label for="comp-res">Resultado (se registrará en la línea de tiempo)</label>
              <textarea id="comp-res" rows="3" class="control-input" [(ngModel)]="resultadoCompletar" placeholder="Resumen de la llamada o reunión..."></textarea>
            </div>
          }
        </div>
        <div class="modal-pie">
          <button type="button" class="btn btn-secundario" (click)="cerrarModalCompletar()">Cancelar</button>
          <button type="button" class="btn btn-primario" [disabled]="guardando()" (click)="confirmarCompletar()">
            {{ guardando() ? 'Completando...' : 'Marcar como completada' }}
          </button>
        </div>
      </dialog>
    </div>
  `,
  styles: `
    .vista-tareas { display: flex; flex-direction: column; gap: var(--esp-4); }
    .grilla-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: var(--esp-3); }
    .grilla-bandeja { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: var(--esp-4); }
    .bloque-grupo { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .titulo-grupo { margin: 0; font-size: var(--fs-md); padding-block-end: var(--esp-2); border-block-end: 1px solid var(--color-borde); }
    .titulo-vencidas { color: var(--color-error); }
    .titulo-hoy { color: var(--color-primario-700); }
    .tarjeta-tarea { padding: var(--esp-3); border: 1px solid var(--color-borde); border-radius: var(--radio-md); background-color: var(--color-fondo); display: flex; flex-direction: column; gap: var(--esp-2); }
    .tar-top { display: flex; justify-content: space-between; align-items: flex-start; gap: var(--esp-2); font-size: var(--fs-sm); }
    .filtro-q { flex: 1 1 220px; }
    .acciones-barra { display: flex; flex-wrap: wrap; gap: var(--esp-2); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); }
    .grilla-dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
  `,
})
export class TareasAgendaComponent implements OnInit {
  private readonly tareaApi = inject(TareaApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalCrearRef = viewChild<ElementRef<HTMLDialogElement>>('modalCrear');
  private readonly modalCompletarRef = viewChild<ElementRef<HTMLDialogElement>>('modalCompletar');

  readonly String = String;
  readonly tiposTarea = TIPOS_TAREA;
  readonly prioridades = PRIORIDADES_TAREA;
  readonly estadosTarea = ESTADOS_TAREA;
  readonly variantePrioridad = variantePrioridadTarea;
  readonly varianteEstado = varianteEstadoTarea;

  readonly puedeCrear = computed(() => this.authService.tienePermiso('ACTIVIDAD:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('ACTIVIDAD:EDITAR'));
  readonly puedeEliminar = computed(() => this.authService.tienePermiso('ACTIVIDAD:ELIMINAR'));

  readonly misTareas = signal<MisTareasHoyResponse | null>(null);
  readonly pagina = signal<PageResponse<TareaItem> | null>(null);
  readonly tareas = computed(() => this.pagina()?.content ?? []);
  readonly paginaActual = signal(0);
  readonly tamanoPagina = signal(20);
  readonly cargandoAgenda = signal(false);
  readonly guardando = signal(false);
  readonly errorTabla = signal('');
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');

  readonly tareaCompletando = signal<TareaItem | null>(null);
  resultadoCompletar = '';

  filtroQ = '';
  filtroEstado: EstadoTarea | '' = '';
  filtroPrioridad: PrioridadTarea | '' = '';
  filtroSoloVencidas = false;

  readonly formTarea = this.fb.group({
    titulo: ['', [Validators.required, Validators.maxLength(200)]],
    tipo: ['LLAMADA' as TipoTarea, [Validators.required]],
    prioridad: ['MEDIA' as PrioridadTarea, [Validators.required]],
    fechaVencimientoLocal: ['', [Validators.required]],
    entidadTipo: ['' as EntidadActividad | ''],
    entidadId: [null as number | null],
    descripcion: [''],
  });

  ngOnInit(): void {
    this.cargarMisTareasHoy();
    this.cargarAgenda();
  }

  cargarMisTareasHoy(): void {
    this.tareaApi
      .obtenerMisTareasHoy()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => this.misTareas.set(res),
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo cargar Mis tareas de hoy.')),
      });
  }

  private construirFiltro(): FiltroTareaRequest {
    return {
      q: this.filtroQ.trim() || null,
      estado: this.filtroEstado || null,
      prioridad: this.filtroPrioridad || null,
      soloVencidas: this.filtroSoloVencidas || null,
      archivado: false,
      page: this.paginaActual(),
      size: this.tamanoPagina(),
      sort: 'fechaVencimiento,asc',
    };
  }

  cargarAgenda(): void {
    this.cargandoAgenda.set(true);
    this.errorTabla.set('');
    this.tareaApi
      .buscarTareas(this.construirFiltro())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.pagina.set(res);
          this.cargandoAgenda.set(false);
        },
        error: (err) => {
          this.errorTabla.set(extraerMensajeError(err, 'No se pudo cargar la agenda de tareas.'));
          this.cargandoAgenda.set(false);
        },
      });
  }

  aplicarFiltros(): void {
    this.paginaActual.set(0);
    this.cargarAgenda();
  }

  irAPagina(p: number): void {
    this.paginaActual.set(p);
    this.cargarAgenda();
  }

  cambiarTamano(s: number): void {
    this.tamanoPagina.set(s);
    this.paginaActual.set(0);
    this.cargarAgenda();
  }

  abrirModalCrear(): void {
    this.errorModal.set('');
    const enDosHoras = new Date(Date.now() + 2 * 3600 * 1000).toISOString().slice(0, 16);
    this.formTarea.reset({
      titulo: '',
      tipo: 'LLAMADA',
      prioridad: 'MEDIA',
      fechaVencimientoLocal: enDosHoras,
      entidadTipo: '',
      entidadId: null,
      descripcion: '',
    });
    this.modalCrearRef()?.nativeElement.showModal?.();
  }

  cerrarModalCrear(): void {
    this.modalCrearRef()?.nativeElement.close?.();
  }

  guardarTarea(): void {
    if (this.formTarea.invalid) {
      this.formTarea.markAllAsTouched();
      return;
    }
    const v = this.formTarea.getRawValue();
    const payload: TareaRequest = {
      titulo: v.titulo.trim(),
      descripcion: v.descripcion.trim() || null,
      tipo: v.tipo,
      prioridad: v.prioridad,
      fechaVencimiento: new Date(v.fechaVencimientoLocal).toISOString(),
      recordatorioEn: null,
      entidadTipo: v.entidadTipo || null,
      entidadId: v.entidadTipo && v.entidadId ? Number(v.entidadId) : null,
      contactoId: null,
      empresaId: null,
      oportunidadId: v.entidadTipo === 'OPORTUNIDAD' && v.entidadId ? Number(v.entidadId) : null,
      responsableId: null,
    };

    this.guardando.set(true);
    this.errorModal.set('');
    this.tareaApi
      .crearTarea(payload)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.cerrarModalCrear();
          this.mensajeExito.set('Tarea registrada en agenda.');
          this.cargarMisTareasHoy();
          this.cargarAgenda();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo crear la tarea.'));
        },
      });
  }

  abrirModalCompletar(t: TareaItem): void {
    this.tareaCompletando.set(t);
    this.resultadoCompletar = '';
    this.modalCompletarRef()?.nativeElement.showModal?.();
  }

  cerrarModalCompletar(): void {
    this.modalCompletarRef()?.nativeElement.close?.();
  }

  confirmarCompletar(): void {
    const t = this.tareaCompletando();
    if (!t) return;
    this.guardando.set(true);
    this.tareaApi
      .completarTarea(t.id, this.resultadoCompletar)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.guardando.set(false);
          this.cerrarModalCompletar();
          this.mensajeExito.set(`Tarea "${t.titulo}" completada y registrada en timeline.`);
          this.cargarMisTareasHoy();
          this.cargarAgenda();
        },
        error: (err) => {
          this.guardando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo completar la tarea.'));
        },
      });
  }

  archivarTarea(t: TareaItem): void {
    this.tareaApi
      .archivarTarea(t.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(`Tarea "${t.titulo}" eliminada.`);
          this.cargarMisTareasHoy();
          this.cargarAgenda();
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo eliminar la tarea.')),
      });
  }
}
