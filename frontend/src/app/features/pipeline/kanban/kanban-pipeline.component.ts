import { CdkDrag, CdkDragDrop, CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';
import { DatePipe, DecimalPipe } from '@angular/common';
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
import { extraerMensajeError } from '../../../core/models/api.models';
import { EstadoHistorialItem } from '../../../core/models/lead.models';
import {
  ColumnaKanbanItem,
  EtapaPipelineItem,
  MotivoCierreItem,
  OportunidadEtapaHistorialItem,
  OportunidadItem,
  OportunidadRequest,
  PipelineItem,
  TableroKanbanResponse,
  varianteEstadoOportunidad,
} from '../../../core/models/pipeline-tarea.models';
import { PipelineApiService } from '../../../core/services/pipeline-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

type TabDrawerOp = 'resumen' | 'cierre' | 'historial';

@Component({
  selector: 'app-kanban-pipeline',
  imports: [
    CdkDropListGroup,
    CdkDropList,
    CdkDrag,
    ReactiveFormsModule,
    FormsModule,
    DatePipe,
    DecimalPipe,
    BadgeEstadoComponent,
    KpiCardComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-kanban">
      <div class="barra-filtros panel-superficie">
        <div class="campo-formulario selector-pip">
          <label for="sel-pipeline">Embudo comercial</label>
          <select
            id="sel-pipeline"
            class="control-input"
            [ngModel]="pipelineSeleccionadoId()"
            (ngModelChange)="alCambiarPipeline($event)"
          >
            @for (p of pipelines(); track p.id) {
              <option [ngValue]="p.id">{{ p.nombre }}</option>
            }
          </select>
        </div>

        <div class="acciones-barra">
          <button type="button" class="btn btn-secundario btn-sm" (click)="cargarKanban()">
            Actualizar tablero
          </button>
          @if (puedeCrear()) {
            <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">
              + Nueva oportunidad
            </button>
          }
        </div>
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (tablero(); as tab) {
        <div class="grilla-kpis">
          <app-kpi-card
            etiqueta="Oportunidades abiertas"
            [valor]="String(tab.totalOportunidadesAbiertas)"
            [detalle]="'Ganadas: ' + tab.totalGanadas + ' · Perdidas: ' + tab.totalPerdidas"
          />
          <app-kpi-card
            etiqueta="Monto total abierto"
            [valor]="'PEN ' + (tab.montoTotalAbierto | number:'1.2-2')"
            detalle="Valor bruto del embudo activo"
          />
          <app-kpi-card
            etiqueta="Pronóstico ponderado"
            [valor]="'PEN ' + (tab.forecastPonderadoTotal | number:'1.2-2')"
            detalle="Suma de monto × probabilidad de etapa"
          />
          <app-kpi-card
            etiqueta="Monto ganado"
            [valor]="'PEN ' + (tab.montoGanado | number:'1.2-2')"
            detalle="Cierres ganados en este pipeline"
          />
        </div>

        <div class="tablero-scroll" cdkDropListGroup>
          @for (col of tab.columnas; track col.etapa.id) {
            <section class="columna-kanban panel-superficie" [attr.aria-label]="col.etapa.nombre">
              <header class="col-cabecera" [style.border-top-color]="col.etapa.color || '#2563EB'">
                <div class="col-titulo-fila">
                  <h3>{{ col.etapa.nombre }}</h3>
                  <app-badge-estado [texto]="col.etapa.probabilidad + '%'" variante="neutro" />
                </div>
                <div class="col-metricas">
                  <span>{{ col.totalOportunidades }} ops · PEN {{ col.montoTotal | number:'1.0-0' }}</span>
                  <span>Pond: PEN {{ col.montoPonderado | number:'1.0-0' }}</span>
                </div>
                @if (col.etapa.camposObligatorios.length > 0) {
                  <div class="col-req">Req: {{ col.etapa.camposObligatorios.join(', ') }}</div>
                }
              </header>

              <div
                class="col-lista"
                cdkDropList
                [cdkDropListData]="col"
                [cdkDropListDisabled]="!puedeEditar()"
                (cdkDropListDropped)="alSoltarTarjeta($event)"
              >
                @for (op of col.oportunidades; track op.id) {
                  <article
                    class="tarjeta-op"
                    cdkDrag
                    [cdkDragData]="op"
                    [cdkDragDisabled]="!puedeEditar() || op.estado !== 'ABIERTA'"
                    (click)="abrirDetalle(op)"
                  >
                    <div class="op-top">
                      <strong>{{ op.nombre }}</strong>
                      <app-badge-estado [texto]="op.estado" [variante]="varianteEstado(op.estado)" />
                    </div>
                    <div class="op-monto">{{ op.moneda }} {{ op.monto | number:'1.2-2' }}</div>
                    <div class="op-meta">
                      <span>Pond: {{ op.moneda }} {{ op.montoPonderado | number:'1.0-0' }}</span>
                      <span>{{ op.fechaCierreEsp || 'Sin cierre esp.' }}</span>
                    </div>
                    <div class="op-meta">
                      <span>{{ op.empresaRazonSocial || op.contactoNombre || 'Sin vínculo' }}</span>
                      <span>{{ op.propietarioNombre || 'Sin asignar' }}</span>
                    </div>
                  </article>
                } @empty {
                  <p class="col-vacia">Sin oportunidades en esta etapa</p>
                }
              </div>
            </section>
          }
        </div>
      } @else if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Cargando tablero Kanban...</div>
      }

      <!-- Modal Crear / Editar Oportunidad -->
      <dialog #modalOp class="modal-nativo modal-ancho" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">{{ opEditando() ? 'Editar oportunidad' : 'Nueva oportunidad' }}</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModal()">Cerrar</button>
        </div>

        <form [formGroup]="formOp" (ngSubmit)="guardarOportunidad()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="op-nombre">Nombre de la oportunidad *</label>
                <input id="op-nombre" class="control-input" formControlName="nombre" />
              </div>
              <div class="campo-formulario">
                <label for="op-etapa">Etapa inicial *</label>
                <select id="op-etapa" class="control-input" formControlName="etapaId">
                  @for (e of etapasAbiertasActuales(); track e.id) {
                    <option [ngValue]="e.id">{{ e.orden }}. {{ e.nombre }} ({{ e.probabilidad }}%)</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="op-monto">Monto *</label>
                <input id="op-monto" type="number" step="0.01" min="0" class="control-input" formControlName="monto" />
              </div>
              <div class="campo-formulario">
                <label for="op-moneda">Moneda</label>
                <input id="op-moneda" maxlength="3" class="control-input" formControlName="moneda" />
              </div>
              <div class="campo-formulario">
                <label for="op-cierre">Fecha cierre esperada</label>
                <input id="op-cierre" type="date" class="control-input" formControlName="fechaCierreEsp" />
              </div>
              <div class="campo-formulario">
                <label for="op-contacto">ID Contacto (opcional)</label>
                <input id="op-contacto" type="number" class="control-input" formControlName="contactoId" />
              </div>
              <div class="campo-formulario">
                <label for="op-empresa">ID Empresa (opcional)</label>
                <input id="op-empresa" type="number" class="control-input" formControlName="empresaId" />
              </div>
            </div>
            <div class="campo-formulario">
              <label for="op-notas">Notas</label>
              <textarea id="op-notas" rows="3" class="control-input" formControlName="notas"></textarea>
            </div>
          </div>

          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModal()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formOp.invalid">
              {{ guardando() ? 'Guardando...' : 'Guardar oportunidad' }}
            </button>
          </div>
        </form>
      </dialog>

      <!-- Drawer Detalle Oportunidad -->
      @if (opActiva(); as det) {
        <div class="drawer-backdrop" (click)="cerrarDetalle()"></div>
        <aside class="drawer-360" aria-label="Detalle de oportunidad">
          <div class="drawer-cabecera">
            <div>
              <span class="ficha-id">OP #{{ det.id }} · {{ det.moneda }} {{ det.monto | number:'1.2-2' }}</span>
              <h3 class="drawer-titulo">{{ det.nombre }}</h3>
              <div class="acciones-barra">
                <app-badge-estado [texto]="det.estado" [variante]="varianteEstado(det.estado)" />
                <app-badge-estado [texto]="det.etapaNombre + ' (' + det.probabilidad + '%)'" variante="neutro" />
              </div>
            </div>
            <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarDetalle()">Cerrar</button>
          </div>

          <div class="tabs-ficha">
            <button type="button" class="tab-ficha" [class.activo]="tabDrawer() === 'resumen'" (click)="tabDrawer.set('resumen')">
              Resumen y Etapa
            </button>
            <button type="button" class="tab-ficha" [class.activo]="tabDrawer() === 'cierre'" (click)="tabDrawer.set('cierre')">
              Cierre / Reapertura
            </button>
            <button type="button" class="tab-ficha" [class.activo]="tabDrawer() === 'historial'" (click)="tabDrawer.set('historial')">
              Historial ({{ historialEtapas().length }})
            </button>
          </div>

          <div class="drawer-cuerpo">
            @if (errorDrawer()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorDrawer() }}</div>
            }
            @if (exitoDrawer()) {
              <div class="alerta-banner alerta-exito" role="status">{{ exitoDrawer() }}</div>
            }

            @if (tabDrawer() === 'resumen') {
              <dl class="ficha-grid">
                <div><dt>Monto ponderado</dt><dd>{{ det.moneda }} {{ det.montoPonderado | number:'1.2-2' }}</dd></div>
                <div><dt>Cierre esperado</dt><dd>{{ det.fechaCierreEsp || '—' }}</dd></div>
                <div><dt>Empresa</dt><dd>{{ det.empresaRazonSocial || '—' }}</dd></div>
                <div><dt>Contacto</dt><dd>{{ det.contactoNombre || '—' }}</dd></div>
                <div><dt>Propietario</dt><dd>{{ det.propietarioNombre || 'Sin asignar' }}</dd></div>
                <div><dt>Motivo cierre</dt><dd>{{ det.motivoCierreNombre || det.motivoCierreDetalle || '—' }}</dd></div>
              </dl>

              @if (puedeEditar() && det.estado === 'ABIERTA') {
                <div class="bloque-accion">
                  <h4>Mover a otra etapa</h4>
                  <div class="acciones-barra">
                    <select class="control-input" [(ngModel)]="etapaDestinoDrawerId">
                      @for (e of etapasAbiertasActuales(); track e.id) {
                        <option [ngValue]="e.id">{{ e.orden }}. {{ e.nombre }} ({{ e.probabilidad }}%)</option>
                      }
                    </select>
                    <button type="button" class="btn btn-primario btn-sm" [disabled]="operandoDrawer()" (click)="moverDesdeDrawer(det)">
                      Mover etapa
                    </button>
                    <button type="button" class="btn btn-secundario btn-sm" (click)="abrirModalEditar(det)">
                      Editar datos
                    </button>
                  </div>
                </div>
              }
            }

            @if (tabDrawer() === 'cierre') {
              @if (det.estado === 'ABIERTA') {
                @if (puedeEditar()) {
                  <form [formGroup]="formCierre" (ngSubmit)="cerrarOportunidad(det)" class="bloque-accion">
                    <h4>Cerrar oportunidad (motivo obligatorio)</h4>
                    <div class="campo-formulario">
                      <label for="cierre-res">Resultado *</label>
                      <select id="cierre-res" class="control-input" formControlName="estadoFinal">
                        <option value="GANADA">GANADA</option>
                        <option value="PERDIDA">PERDIDA</option>
                      </select>
                    </div>
                    <div class="campo-formulario">
                      <label for="cierre-mot">Motivo del catálogo</label>
                      <select id="cierre-mot" class="control-input" formControlName="motivoCierreId">
                        <option [ngValue]="null">— Seleccione o indique detalle —</option>
                        @for (m of motivosFiltrados(); track m.id) {
                          <option [ngValue]="m.id">{{ m.nombre }}</option>
                        }
                      </select>
                    </div>
                    <div class="campo-formulario">
                      <label for="cierre-det">Detalle del cierre</label>
                      <textarea id="cierre-det" rows="2" class="control-input" formControlName="motivoDetalle"></textarea>
                    </div>
                    <button type="submit" class="btn btn-primario" [disabled]="operandoDrawer()">
                      Confirmar cierre
                    </button>
                  </form>
                } @else {
                  <div class="alerta-banner alerta-info">No cuenta con permiso <code>PIPELINE:EDITAR</code>.</div>
                }
              } @else {
                <div class="alerta-banner alerta-info">
                  Cerrada como <strong>{{ det.estado }}</strong> el {{ det.fechaCierreReal | date:'yyyy-MM-dd HH:mm' }}.
                </div>
                @if (puedeReabrir()) {
                  <div class="bloque-accion">
                    <h4>Reabrir oportunidad (Gerencia / Admin)</h4>
                    <select class="control-input" [(ngModel)]="etapaReaperturaId">
                      @for (e of etapasAbiertasActuales(); track e.id) {
                        <option [ngValue]="e.id">{{ e.orden }}. {{ e.nombre }}</option>
                      }
                    </select>
                    <input class="control-input" [(ngModel)]="motivoReapertura" placeholder="Motivo de reapertura..." />
                    <button type="button" class="btn btn-primario btn-sm" [disabled]="operandoDrawer()" (click)="reabrirOportunidad(det)">
                      Reabrir oportunidad
                    </button>
                  </div>
                } @else {
                  <p class="ayuda-campo">La reapertura requiere permiso <code>PIPELINE:ELIMINAR</code> (Gerente de Ventas o Admin).</p>
                }
              }
            }

            @if (tabDrawer() === 'historial') {
              <h4>Permanencia por etapa</h4>
              @for (h of historialEtapas(); track h.id) {
                <div class="item-hist">
                  <strong>{{ h.etapaAnteriorNombre || 'INICIO' }} → {{ h.etapaNuevaNombre }}</strong>
                  <div class="op-meta">
                    <span>{{ h.username || 'sistema' }} · {{ h.fechaCambio | date:'yyyy-MM-dd HH:mm' }}</span>
                    @if (h.permanenciaSegundos !== null) {
                      <span>Permanencia: {{ h.permanenciaSegundos }} s</span>
                    }
                  </div>
                </div>
              } @empty {
                <p class="ayuda-campo">Sin movimientos registrados.</p>
              }

              <h4>Transiciones de estado</h4>
              @for (e of historialEstados(); track e.id) {
                <div class="item-hist">
                  <strong>{{ e.estadoAnterior || 'INICIO' }} → {{ e.estadoNuevo }}</strong>
                  <div class="op-meta"><span>{{ e.username || 'sistema' }}</span><span>{{ e.fechaCambio | date:'yyyy-MM-dd HH:mm' }}</span></div>
                  @if (e.motivo) { <div class="ayuda-campo">{{ e.motivo }}</div> }
                </div>
              }
            }
          </div>
        </aside>
      }
    </div>
  `,
  styles: `
    .vista-kanban { display: flex; flex-direction: column; gap: var(--esp-4); }
    .selector-pip { min-inline-size: 260px; }
    .acciones-barra { display: flex; flex-wrap: wrap; align-items: safe center; gap: var(--esp-2); }
    .grilla-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
    .tablero-scroll { display: flex; gap: var(--esp-3); overflow-x: auto; padding-block-end: var(--esp-2); align-items: flex-start; }
    .columna-kanban { flex: 0 0 285px; display: flex; flex-direction: column; overflow: hidden; }
    .col-cabecera { padding: var(--esp-3); border-block-start: 4px solid var(--color-primario); border-block-end: 1px solid var(--color-borde); background-color: var(--color-superficie-alt); }
    .col-titulo-fila { display: flex; justify-content: space-between; align-items: safe center; gap: var(--esp-2); }
    .col-titulo-fila h3 { margin: 0; font-size: var(--fs-sm); }
    .col-metricas { display: flex; justify-content: space-between; font-size: var(--fs-xs); color: var(--color-texto-2); margin-block-start: var(--esp-1); }
    .col-req { font-size: var(--fs-xs); color: var(--color-primario-700); margin-block-start: var(--esp-1); }
    .col-lista { min-block-size: 160px; padding: var(--esp-2); display: flex; flex-direction: column; gap: var(--esp-2); }
    .col-vacia { text-align: center; font-size: var(--fs-xs); color: var(--color-texto-3); margin: var(--esp-4) 0; }
    .tarjeta-op { padding: var(--esp-3); border: 1px solid var(--color-borde); border-radius: var(--radio-md); background-color: var(--color-superficie); cursor: pointer; display: flex; flex-direction: column; gap: var(--esp-1); }
    .tarjeta-op:hover { border-color: var(--color-primario); }
    .op-top { display: flex; justify-content: space-between; align-items: flex-start; gap: var(--esp-2); font-size: var(--fs-sm); }
    .op-monto { font-size: var(--fs-md); font-weight: 700; color: var(--color-primario-700); }
    .op-meta { display: flex; justify-content: space-between; gap: var(--esp-2); font-size: var(--fs-xs); color: var(--color-texto-3); }
    .grilla-dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
    .ficha-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--esp-3); margin: 0; }
    .ficha-grid dt { font-size: var(--fs-xs); color: var(--color-texto-3); }
    .ficha-grid dd { margin: 0; font-size: var(--fs-sm); font-weight: 600; }
    .bloque-accion { display: flex; flex-direction: column; gap: var(--esp-3); padding-block-start: var(--esp-3); border-block-start: 1px solid var(--color-borde); }
    .bloque-accion h4 { margin: 0; font-size: var(--fs-sm); }
    .item-hist { padding: var(--esp-2) var(--esp-3); border: 1px solid var(--color-borde); border-radius: var(--radio-md); background-color: var(--color-fondo); font-size: var(--fs-xs); }
  `,
})
export class KanbanPipelineComponent implements OnInit {
  private readonly pipelineApi = inject(PipelineApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalRef = viewChild<ElementRef<HTMLDialogElement>>('modalOp');

  readonly String = String;
  readonly varianteEstado = varianteEstadoOportunidad;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('PIPELINE:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('PIPELINE:EDITAR'));
  readonly puedeReabrir = computed(() => this.authService.tienePermiso('PIPELINE:ELIMINAR'));

  readonly pipelines = signal<readonly PipelineItem[]>([]);
  readonly pipelineSeleccionadoId = signal<number | null>(null);
  readonly tablero = signal<TableroKanbanResponse | null>(null);
  readonly motivosCierre = signal<readonly MotivoCierreItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly operandoDrawer = signal(false);
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');
  readonly errorDrawer = signal('');
  readonly exitoDrawer = signal('');

  readonly opEditando = signal<OportunidadItem | null>(null);
  readonly opActiva = signal<OportunidadItem | null>(null);
  readonly tabDrawer = signal<TabDrawerOp>('resumen');
  readonly historialEtapas = signal<readonly OportunidadEtapaHistorialItem[]>([]);
  readonly historialEstados = signal<readonly EstadoHistorialItem[]>([]);

  etapaDestinoDrawerId: number | null = null;
  etapaReaperturaId: number | null = null;
  motivoReapertura = '';

  readonly etapasAbiertasActuales = computed<readonly EtapaPipelineItem[]>(() => {
    const tab = this.tablero();
    if (!tab) return [];
    return tab.columnas.map((c) => c.etapa).filter((e) => e.tipo === 'ABIERTA');
  });

  readonly formOp = this.fb.group({
    nombre: ['', [Validators.required, Validators.maxLength(200)]],
    etapaId: [0, [Validators.required, Validators.min(1)]],
    monto: [0, [Validators.required, Validators.min(0)]],
    moneda: ['PEN', [Validators.required, Validators.minLength(3), Validators.maxLength(3)]],
    fechaCierreEsp: [''],
    contactoId: [null as number | null],
    empresaId: [null as number | null],
    notas: [''],
  });

  readonly formCierre = this.fb.group({
    estadoFinal: ['GANADA' as 'GANADA' | 'PERDIDA', [Validators.required]],
    motivoCierreId: [null as number | null],
    motivoDetalle: [''],
  });

  readonly motivosFiltrados = computed(() => {
    const tipo = this.formCierre.controls.estadoFinal.value;
    return this.motivosCierre().filter((m) => m.tipo === tipo && m.activo);
  });

  ngOnInit(): void {
    this.pipelineApi
      .listarPipelines()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.pipelines.set(lista);
          const def = lista.find((p) => p.porDefecto) ?? lista[0] ?? null;
          if (def) {
            this.pipelineSeleccionadoId.set(def.id);
            this.cargarKanban();
          }
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los pipelines.')),
      });

    this.pipelineApi
      .listarMotivosCierre()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.motivosCierre.set(lista),
        error: () => this.motivosCierre.set([]),
      });
  }

  alCambiarPipeline(id: number): void {
    this.pipelineSeleccionadoId.set(id);
    this.cargarKanban();
  }

  cargarKanban(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.pipelineApi
      .obtenerKanban(this.pipelineSeleccionadoId())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (tab) => {
          this.tablero.set(tab);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo cargar el tablero Kanban.'));
        },
      });
  }

  alSoltarTarjeta(evento: CdkDragDrop<ColumnaKanbanItem>): void {
    if (evento.previousContainer === evento.container) {
      return;
    }
    const op = evento.item.data as OportunidadItem;
    const colDestino = evento.container.data;
    if (colDestino.etapa.tipo !== 'ABIERTA') {
      this.abrirDetalle(op);
      this.tabDrawer.set('cierre');
      this.formCierre.patchValue({
        estadoFinal: colDestino.etapa.tipo === 'GANADA' ? 'GANADA' : 'PERDIDA',
      });
      this.errorDrawer.set('Para cerrar una oportunidad seleccione el motivo obligatorio.');
      return;
    }

    this.mensajeError.set('');
    this.mensajeExito.set('');
    this.pipelineApi
      .moverEtapa(op.id, { etapaDestinoId: colDestino.etapa.id })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(`"${op.nombre}" movida a ${colDestino.etapa.nombre}.`);
          this.cargarKanban();
        },
        error: (err) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo mover la oportunidad de etapa.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.opEditando.set(null);
    this.errorModal.set('');
    const primera = this.etapasAbiertasActuales()[0];
    this.formOp.reset({
      nombre: '',
      etapaId: primera?.id ?? 0,
      monto: 0,
      moneda: 'PEN',
      fechaCierreEsp: '',
      contactoId: null,
      empresaId: null,
      notas: '',
    });
    this.modalRef()?.nativeElement.showModal?.();
  }

  abrirModalEditar(op: OportunidadItem): void {
    this.opEditando.set(op);
    this.errorModal.set('');
    this.formOp.reset({
      nombre: op.nombre,
      etapaId: op.etapaId,
      monto: op.monto,
      moneda: op.moneda,
      fechaCierreEsp: op.fechaCierreEsp ?? '',
      contactoId: op.contactoId,
      empresaId: op.empresaId,
      notas: op.notas ?? '',
    });
    this.modalRef()?.nativeElement.showModal?.();
  }

  cerrarModal(): void {
    this.modalRef()?.nativeElement.close?.();
  }

  guardarOportunidad(): void {
    if (this.formOp.invalid || !this.pipelineSeleccionadoId()) {
      this.formOp.markAllAsTouched();
      return;
    }
    const v = this.formOp.getRawValue();
    const payload: OportunidadRequest = {
      nombre: v.nombre.trim(),
      pipelineId: this.pipelineSeleccionadoId()!,
      etapaId: Number(v.etapaId),
      contactoId: v.contactoId ? Number(v.contactoId) : null,
      empresaId: v.empresaId ? Number(v.empresaId) : null,
      leadOrigenId: null,
      monto: Number(v.monto),
      moneda: v.moneda.trim().toUpperCase(),
      probabilidad: null,
      fechaCierreEsp: v.fechaCierreEsp || null,
      propietarioId: null,
      equipoId: null,
      notas: v.notas.trim() || null,
    };

    this.guardando.set(true);
    this.errorModal.set('');
    const edit = this.opEditando();
    const obs = edit
      ? this.pipelineApi.actualizarOportunidad(edit.id, payload)
      : this.pipelineApi.crearOportunidad(payload);

    obs.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (res) => {
        this.guardando.set(false);
        this.cerrarModal();
        this.mensajeExito.set(edit ? 'Oportunidad actualizada.' : 'Oportunidad creada.');
        if (this.opActiva()?.id === res.id) {
          this.opActiva.set(res);
        }
        this.cargarKanban();
      },
      error: (err) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar la oportunidad.'));
      },
    });
  }

  abrirDetalle(op: OportunidadItem): void {
    this.opActiva.set(op);
    this.tabDrawer.set('resumen');
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.etapaDestinoDrawerId = op.etapaId;
    this.etapaReaperturaId = this.etapasAbiertasActuales()[0]?.id ?? null;
    this.motivoReapertura = '';
    this.formCierre.reset({ estadoFinal: 'GANADA', motivoCierreId: null, motivoDetalle: '' });
    this.cargarHistoriales(op.id);
  }

  cerrarDetalle(): void {
    this.opActiva.set(null);
  }

  private cargarHistoriales(opId: number): void {
    this.pipelineApi
      .listarHistorialEtapas(opId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (h) => this.historialEtapas.set(h), error: () => this.historialEtapas.set([]) });
    this.pipelineApi
      .listarHistorialEstados(opId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (h) => this.historialEstados.set(h), error: () => this.historialEstados.set([]) });
  }

  moverDesdeDrawer(op: OportunidadItem): void {
    if (!this.etapaDestinoDrawerId) return;
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.pipelineApi
      .moverEtapa(op.id, { etapaDestinoId: Number(this.etapaDestinoDrawerId) })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (act) => {
          this.operandoDrawer.set(false);
          this.opActiva.set(act);
          this.exitoDrawer.set(`Etapa actualizada a ${act.etapaNombre}.`);
          this.cargarHistoriales(act.id);
          this.cargarKanban();
        },
        error: (err) => {
          this.operandoDrawer.set(false);
          this.errorDrawer.set(extraerMensajeError(err, 'No se pudo mover la oportunidad.'));
        },
      });
  }

  cerrarOportunidad(op: OportunidadItem): void {
    const v = this.formCierre.getRawValue();
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.pipelineApi
      .cerrarOportunidad(op.id, {
        estadoFinal: v.estadoFinal,
        motivoCierreId: v.motivoCierreId ? Number(v.motivoCierreId) : null,
        motivoDetalle: v.motivoDetalle.trim() || null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (act) => {
          this.operandoDrawer.set(false);
          this.opActiva.set(act);
          this.exitoDrawer.set(`Oportunidad cerrada como ${act.estado}.`);
          this.cargarHistoriales(act.id);
          this.cargarKanban();
        },
        error: (err) => {
          this.operandoDrawer.set(false);
          this.errorDrawer.set(extraerMensajeError(err, 'No se pudo cerrar la oportunidad.'));
        },
      });
  }

  reabrirOportunidad(op: OportunidadItem): void {
    if (!this.etapaReaperturaId) return;
    this.operandoDrawer.set(true);
    this.errorDrawer.set('');
    this.exitoDrawer.set('');
    this.pipelineApi
      .reabrirOportunidad(op.id, {
        etapaDestinoId: Number(this.etapaReaperturaId),
        motivo: this.motivoReapertura.trim() || null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (act) => {
          this.operandoDrawer.set(false);
          this.opActiva.set(act);
          this.exitoDrawer.set(`Oportunidad reabierta en etapa ${act.etapaNombre}.`);
          this.cargarHistoriales(act.id);
          this.cargarKanban();
        },
        error: (err) => {
          this.operandoDrawer.set(false);
          this.errorDrawer.set(extraerMensajeError(err, 'No se pudo reabrir la oportunidad.'));
        },
      });
  }
}
