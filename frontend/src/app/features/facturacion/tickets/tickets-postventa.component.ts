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
import { extraerMensajeError } from '../../../core/models/api.models';
import { ActividadTimelineItem } from '../../../core/models/crm.models';
import {
  ESTADOS_TICKET,
  EstadoTicket,
  PRIORIDADES_TICKET,
  PrioridadTicket,
  TicketItem,
  varianteEstadoTicket,
  variantePrioridadTicket,
} from '../../../core/models/facturacion-postventa.models';
import { CrmApiService } from '../../../core/services/crm-api.service';
import { PostventaApiService } from '../../../core/services/postventa-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-tickets-postventa',
  imports: [ReactiveFormsModule, FormsModule, DatePipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-tickets">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">Postventa · Bandeja de Tickets con Control y Pausa de SLA (TKT01)</h2>
          <p class="dato-sec">
            Control automático de SLA de primera respuesta y resolución, pausa en ESPERANDO_CLIENTE y trazabilidad en línea de tiempo CRM.
          </p>
        </div>
        @if (puedeCrear()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">
            + Nuevo ticket postventa
          </button>
        }
      </div>

      <div class="kpis-sla">
        <div class="kpi-chip panel-superficie">
          <span class="dato-sec">Total tickets</span>
          <strong>{{ tickets().length }}</strong>
        </div>
        <div class="kpi-chip panel-superficie">
          <span class="dato-sec">SLA en pausa (Esperando cliente)</span>
          <strong class="texto-alerta">{{ totalPausados() }}</strong>
        </div>
        <div class="kpi-chip panel-superficie">
          <span class="dato-sec">SLA vencido (Respuesta o Resolución)</span>
          <strong class="texto-peligro">{{ totalSlaVencidos() }}</strong>
        </div>
      </div>

      <div class="barra-filtros panel-superficie">
        <div class="campo-form campo-flex">
          <label for="buscar-tkt">Buscar por código, asunto, cliente o pedido</label>
          <input
            id="buscar-tkt"
            type="search"
            class="control-input"
            placeholder="TKT01-900001, asunto o contacto..."
            [ngModel]="busqueda()"
            (ngModelChange)="busqueda.set($event)"
          />
        </div>
        <div class="campo-form">
          <label for="filtro-est-tkt">Estado del ticket</label>
          <select
            id="filtro-est-tkt"
            class="control-input"
            [ngModel]="filtroEstado()"
            (ngModelChange)="filtrarPorEstado($event)"
          >
            <option value="">Todos los estados</option>
            @for (est of estadosTicket; track est) {
              <option [value]="est">{{ est }}</option>
            }
          </select>
        </div>
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Cargando bandeja de tickets...</div>
      } @else if (ticketsFiltrados().length === 0) {
        <div class="panel-superficie estado-vacio">No hay tickets registrados para el filtro seleccionado.</div>
      } @else {
        <div class="lista-tickets">
          @for (t of ticketsFiltrados(); track t.id) {
            <article class="panel-superficie tarjeta-tkt">
              <header class="tkt-cab">
                <div>
                  <div class="meta-tkt">
                    <code>{{ t.codigoDocumento }}</code>
                    <span class="chip-cat">{{ t.categoria }}</span>
                    <app-badge-estado [texto]="t.prioridad" [variante]="variantePrioridad(t.prioridad)" />
                    <app-badge-estado [texto]="t.estado" [variante]="varianteEstado(t.estado)" />
                  </div>
                  <h3>{{ t.asunto }}</h3>
                  @if (t.descripcion) {
                    <p class="desc-tkt">{{ t.descripcion }}</p>
                  }
                  <div class="dato-sec">
                    Contacto: <strong>{{ t.contactoNombre || '—' }}</strong> ·
                    Empresa: <strong>{{ t.empresaNombre || '—' }}</strong> ·
                    Pedido: <code>{{ t.pedidoCodigo || 'Sin pedido' }}</code> ·
                    Responsable: <strong>{{ t.responsableNombre || 'Sin asignar' }}</strong>
                  </div>
                </div>

                <div class="acciones-barra">
                  @if (t.contactoId && puedeLeerTimeline()) {
                    <button
                      type="button"
                      class="btn btn-secundario btn-sm"
                      (click)="alternarTimelineContacto(t)"
                    >
                      {{ ticketTimelineId() === t.id ? 'Ocultar timeline' : 'Ver línea de tiempo' }}
                    </button>
                  }
                  @if (puedeEditar()) {
                    @if (t.estado === 'ABIERTO') {
                      <button
                        type="button"
                        class="btn btn-primario btn-sm"
                        (click)="abrirModalTransicion(t, 'EN_PROCESO')"
                      >
                        Iniciar atención
                      </button>
                    }
                    @if (t.estado === 'EN_PROCESO') {
                      <button
                        type="button"
                        class="btn btn-secundario btn-sm"
                        (click)="abrirModalTransicion(t, 'ESPERANDO_CLIENTE')"
                      >
                        Pausar SLA (Esperar cliente)
                      </button>
                      <button
                        type="button"
                        class="btn btn-primario btn-sm"
                        (click)="abrirModalTransicion(t, 'RESUELTO')"
                      >
                        Marcar resuelto
                      </button>
                    }
                    @if (t.estado === 'ESPERANDO_CLIENTE') {
                      <button
                        type="button"
                        class="btn btn-primario btn-sm"
                        (click)="abrirModalTransicion(t, 'EN_PROCESO')"
                      >
                        Reanudar SLA
                      </button>
                    }
                    @if (t.estado === 'RESUELTO') {
                      <button
                        type="button"
                        class="btn btn-primario btn-sm"
                        (click)="abrirModalTransicion(t, 'CERRADO')"
                      >
                        Cerrar ticket
                      </button>
                      <button
                        type="button"
                        class="btn btn-secundario btn-sm"
                        (click)="abrirModalTransicion(t, 'EN_PROCESO')"
                      >
                        Reabrir
                      </button>
                    }
                  }
                </div>
              </header>

              <!-- Indicadores visuales de SLA -->
              <div class="franja-sla">
                <div class="bloque-sla">
                  <span class="dato-sec">SLA 1.ª Respuesta (límite {{ t.limiteRespuesta | date:'yyyy-MM-dd HH:mm' }})</span>
                  <app-badge-estado
                    [texto]="etiquetaSlaRespuesta(t)"
                    [variante]="t.slaRespuestaVencido ? 'error' : (t.primeraRespuestaEn ? 'exito' : 'info')"
                  />
                </div>
                <div class="bloque-sla">
                  <span class="dato-sec">SLA Resolución (límite {{ t.limiteResolucion | date:'yyyy-MM-dd HH:mm' }})</span>
                  <app-badge-estado
                    [texto]="etiquetaSlaResolucion(t)"
                    [variante]="varianteSlaResolucion(t)"
                  />
                </div>
                <div class="bloque-sla">
                  <span class="dato-sec">Tiempo acumulado en pausa SLA</span>
                  <strong>{{ formatearSegundosPausa(t.slaPausaSegundos) }}</strong>
                </div>
              </div>

              @if (t.resolucionDetalle) {
                <div class="nota-resolucion">
                  <strong>Detalle de resolución:</strong> {{ t.resolucionDetalle }}
                </div>
              }

              @if (ticketTimelineId() === t.id) {
                <div class="panel-timeline">
                  <h4>Línea de tiempo unificada del contacto (eventos del ticket)</h4>
                  @if (eventosTimeline().length === 0) {
                    <p class="dato-sec">Sin actividades registradas para este contacto.</p>
                  } @else {
                    <ul class="lista-timeline">
                      @for (ev of eventosTimeline(); track ev.id) {
                        <li [class.evento-ticket]="ev.entidadTipo === 'TICKET'">
                          <div>
                            <app-badge-estado
                              [texto]="ev.entidadTipo"
                              [variante]="ev.entidadTipo === 'TICKET' ? 'alerta' : 'neutro'"
                            />
                            <strong>{{ ev.resumen }}</strong>
                            @if (ev.detalle) {
                              <span class="dato-sec"> — {{ ev.detalle }}</span>
                            }
                          </div>
                          <span class="dato-sec">{{ ev.fechaEvento | date:'yyyy-MM-dd HH:mm' }}</span>
                        </li>
                      }
                    </ul>
                  }
                </div>
              }
            </article>
          }
        </div>
      }

      <!-- Modal Crear Ticket -->
      <dialog #modalCrear class="modal-nativo" (close)="errorModal.set('')">
        <form [formGroup]="formTicket" (ngSubmit)="guardarTicket()">
          <header class="modal-cabecera">
            <h3 class="modal-titulo">Registrar Ticket de Postventa con SLA (TKT01)</h3>
            <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalCrear()">Cerrar</button>
          </header>
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="campo-form">
              <label for="tkt-asunto">Asunto de la incidencia</label>
              <input id="tkt-asunto" type="text" class="control-input" formControlName="asunto" />
            </div>
            <div class="grilla-form">
              <div class="campo-form">
                <label for="tkt-prio">Prioridad (define SLA)</label>
                <select id="tkt-prio" class="control-input" formControlName="prioridad">
                  @for (p of prioridadesTicket; track p) {
                    <option [value]="p">{{ p }}</option>
                  }
                </select>
              </div>
              <div class="campo-form">
                <label for="tkt-cat">Categoría</label>
                <select id="tkt-cat" class="control-input" formControlName="categoria">
                  <option value="SOPORTE_TECNICO">SOPORTE_TECNICO</option>
                  <option value="GARANTIA">GARANTIA</option>
                  <option value="RECLAMO_ENTREGA">RECLAMO_ENTREGA</option>
                  <option value="FACTURACION">FACTURACION</option>
                </select>
              </div>
            </div>
            <div class="grilla-form">
              <div class="campo-form">
                <label for="tkt-contacto">ID Contacto</label>
                <input id="tkt-contacto" type="number" min="1" class="control-input" formControlName="contactoId" />
              </div>
              <div class="campo-form">
                <label for="tkt-pedido">ID Pedido (opcional)</label>
                <input id="tkt-pedido" type="number" min="0" class="control-input" formControlName="pedidoId" />
              </div>
              <div class="campo-form">
                <label for="tkt-resp">ID Responsable (opcional)</label>
                <input id="tkt-resp" type="number" min="0" class="control-input" formControlName="responsableId" />
              </div>
            </div>
            <div class="campo-form">
              <label for="tkt-desc">Descripción detallada</label>
              <textarea id="tkt-desc" rows="3" class="control-input" formControlName="descripcion"></textarea>
            </div>
          </div>
          <footer class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalCrear()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formTicket.invalid">
              Crear ticket con SLA
            </button>
          </footer>
        </form>
      </dialog>

      <!-- Modal Cambio de Estado / Pausa SLA -->
      <dialog #modalEstado class="modal-nativo" (close)="errorModal.set('')">
        @if (ticketEnTransicion(); as tkt) {
          <form (ngSubmit)="confirmarTransicion()">
            <header class="modal-cabecera">
              <h3 class="modal-titulo">{{ tkt.codigoDocumento }} · Cambiar a {{ estadoDestino() }}</h3>
              <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalTransicion()">Cerrar</button>
            </header>
            <div class="modal-cuerpo">
              @if (errorModal()) {
                <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
              }
              @if (estadoDestino() === 'ESPERANDO_CLIENTE') {
                <div class="alerta-banner alerta-info">
                  El reloj de SLA quedará <strong>pausado</strong> mientras el ticket permanezca en
                  <code>ESPERANDO_CLIENTE</code> y desplazará automáticamente el límite de resolución al reanudar.
                </div>
              }
              <div class="campo-form">
                <label for="tkt-comentario-est">Comentario / detalle de gestión (se registra en línea de tiempo)</label>
                <textarea
                  id="tkt-comentario-est"
                  rows="3"
                  class="control-input"
                  [ngModel]="comentarioTransicion()"
                  [ngModelOptions]="{ standalone: true }"
                  (ngModelChange)="comentarioTransicion.set($event)"
                ></textarea>
              </div>
            </div>
            <footer class="modal-pie">
              <button type="button" class="btn btn-secundario" (click)="cerrarModalTransicion()">Cancelar</button>
              <button type="submit" class="btn btn-primario" [disabled]="guardando()">
                Confirmar transición a {{ estadoDestino() }}
              </button>
            </footer>
          </form>
        }
      </dialog>
    </div>
  `,
  styles: `
    .vista-tickets { display: flex; flex-direction: column; gap: var(--esp-4); }
    .barra-superior { display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-3); padding: var(--esp-4); }
    .titulo-sec { margin: 0 0 var(--esp-1); font-size: var(--fs-lg); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); margin: 0; }
    .campo-flex { flex: 1 1 260px; }
    .kpis-sla { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
    .kpi-chip { padding: var(--esp-3) var(--esp-4); display: flex; flex-direction: column; gap: 2px; }
    .kpi-chip strong { font-size: var(--fs-xl); }
    .texto-alerta { color: var(--color-alerta); }
    .texto-peligro { color: var(--color-error); }
    .lista-tickets { display: flex; flex-direction: column; gap: var(--esp-3); }
    .tarjeta-tkt { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .tkt-cab { display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: var(--esp-3); }
    .meta-tkt { display: flex; flex-wrap: wrap; align-items: center; gap: var(--esp-2); margin-block-end: var(--esp-1); }
    .chip-cat { font-size: var(--fs-xs); font-weight: 600; padding: 2px 8px; border-radius: var(--radio-pill); background-color: var(--color-superficie-alt); }
    .tkt-cab h3 { margin: 0 0 var(--esp-1); font-size: var(--fs-base); }
    .desc-tkt { margin: 0 0 var(--esp-2); font-size: var(--fs-sm); color: var(--color-texto-2); }
    .acciones-barra { display: flex; flex-wrap: wrap; gap: var(--esp-2); }
    .franja-sla { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: var(--esp-3); padding: var(--esp-3); border-radius: var(--radio-md); background-color: var(--color-superficie-alt); }
    .bloque-sla { display: flex; flex-direction: column; align-items: flex-start; gap: 4px; }
    .nota-resolucion { padding: var(--esp-2) var(--esp-3); border-radius: var(--radio-md); background-color: var(--color-exito-suave); font-size: var(--fs-xs); color: #166534; }
    .panel-timeline { padding: var(--esp-3); border-radius: var(--radio-md); background-color: var(--color-fondo); border: 1px solid var(--color-borde); }
    .panel-timeline h4 { margin: 0 0 var(--esp-2); font-size: var(--fs-sm); }
    .lista-timeline { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--esp-2); font-size: var(--fs-xs); }
    .lista-timeline li { display: flex; justify-content: space-between; align-items: safe center; gap: var(--esp-2); padding: var(--esp-2); border-radius: var(--radio-sm); background-color: var(--color-superficie); border: 1px solid var(--color-borde); }
    .lista-timeline li > div { display: flex; align-items: safe center; flex-wrap: wrap; gap: var(--esp-2); }
    .lista-timeline li.evento-ticket { border-inline-start: 3px solid var(--color-primario); }
  `,
})
export class TicketsPostventaComponent implements OnInit {
  private readonly postventaApi = inject(PostventaApiService);
  private readonly crmApi = inject(CrmApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalCrearRef = viewChild<ElementRef<HTMLDialogElement>>('modalCrear');
  private readonly modalEstadoRef = viewChild<ElementRef<HTMLDialogElement>>('modalEstado');

  readonly estadosTicket = ESTADOS_TICKET;
  readonly prioridadesTicket = PRIORIDADES_TICKET;
  readonly variantePrioridad = variantePrioridadTicket;
  readonly varianteEstado = varianteEstadoTicket;

  readonly puedeCrear = computed(() =>
    this.authService.tieneAlgunPermiso(['POSTVENTA:CREAR', 'TICKET:CREAR'])
  );
  readonly puedeEditar = computed(() =>
    this.authService.tieneAlgunPermiso(['POSTVENTA:EDITAR', 'TICKET:EDITAR'])
  );
  readonly puedeLeerTimeline = computed(() => this.authService.tienePermiso('CRM:LEER'));

  readonly tickets = signal<readonly TicketItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');
  readonly errorModal = signal('');

  readonly busqueda = signal('');
  readonly filtroEstado = signal<EstadoTicket | ''>('');

  readonly ticketEnTransicion = signal<TicketItem | null>(null);
  readonly estadoDestino = signal<EstadoTicket>('EN_PROCESO');
  readonly comentarioTransicion = signal('');

  readonly ticketTimelineId = signal<number | null>(null);
  readonly eventosTimeline = signal<readonly ActividadTimelineItem[]>([]);

  readonly totalPausados = computed(
    () => this.tickets().filter((t) => t.slaPausado || t.estado === 'ESPERANDO_CLIENTE').length
  );
  readonly totalSlaVencidos = computed(
    () => this.tickets().filter((t) => t.slaRespuestaVencido || t.slaResolucionVencido).length
  );

  readonly ticketsFiltrados = computed(() => {
    const q = this.busqueda().trim().toLowerCase();
    return this.tickets().filter((t) => {
      if (!q) return true;
      const texto = `${t.codigoDocumento} ${t.asunto} ${t.contactoNombre ?? ''} ${t.empresaNombre ?? ''} ${t.pedidoCodigo ?? ''}`.toLowerCase();
      return texto.includes(q);
    });
  });

  readonly formTicket = this.fb.group({
    asunto: ['', [Validators.required]],
    prioridad: ['ALTA' as PrioridadTicket, [Validators.required]],
    categoria: ['SOPORTE_TECNICO', [Validators.required]],
    contactoId: [1, [Validators.required, Validators.min(1)]],
    pedidoId: [0],
    responsableId: [0],
    descripcion: [''],
  });

  ngOnInit(): void {
    this.cargarTickets();
  }

  cargarTickets(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    const est = this.filtroEstado();
    this.postventaApi
      .listarTickets(est || null)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.tickets.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los tickets.'));
        },
      });
  }

  filtrarPorEstado(estado: EstadoTicket | ''): void {
    this.filtroEstado.set(estado);
    this.cargarTickets();
  }

  etiquetaSlaRespuesta(t: TicketItem): string {
    if (t.primeraRespuestaEn) {
      return t.slaRespuestaVencido ? 'Respondido fuera de SLA' : 'Respondido en plazo';
    }
    return t.slaRespuestaVencido ? 'SLA Respuesta VENCIDO' : 'En plazo de respuesta';
  }

  etiquetaSlaResolucion(t: TicketItem): string {
    if (t.slaPausado || t.estado === 'ESPERANDO_CLIENTE') {
      return 'SLA PAUSADO · Esperando cliente';
    }
    if (t.resueltoEn || t.estado === 'CERRADO') {
      return t.slaResolucionVencido ? 'Resuelto fuera de SLA' : 'Resuelto dentro de SLA';
    }
    return t.slaResolucionVencido ? 'SLA Resolución VENCIDO' : 'En plazo de resolución';
  }

  varianteSlaResolucion(t: TicketItem): 'exito' | 'alerta' | 'error' | 'info' {
    if (t.slaPausado || t.estado === 'ESPERANDO_CLIENTE') return 'alerta';
    if (t.slaResolucionVencido) return 'error';
    if (t.resueltoEn || t.estado === 'CERRADO') return 'exito';
    return 'info';
  }

  formatearSegundosPausa(segundos: number): string {
    if (!segundos || segundos <= 0) return '0 min';
    const min = Math.floor(segundos / 60);
    const seg = segundos % 60;
    if (min === 0) return `${seg} s`;
    const horas = Math.floor(min / 60);
    const restoMin = min % 60;
    return horas > 0 ? `${horas} h ${restoMin} min` : `${min} min ${seg} s`;
  }

  abrirModalCrear(): void {
    this.errorModal.set('');
    this.formTicket.reset({
      asunto: '',
      prioridad: 'ALTA',
      categoria: 'SOPORTE_TECNICO',
      contactoId: 1,
      pedidoId: 0,
      responsableId: 0,
      descripcion: '',
    });
    this.modalCrearRef()?.nativeElement.showModal?.();
  }

  cerrarModalCrear(): void {
    this.modalCrearRef()?.nativeElement.close?.();
  }

  guardarTicket(): void {
    if (this.formTicket.invalid) return;
    const v = this.formTicket.getRawValue();
    this.guardando.set(true);
    this.postventaApi
      .crearTicket({
        asunto: v.asunto.trim(),
        descripcion: v.descripcion.trim() || null,
        categoria: v.categoria,
        prioridad: v.prioridad,
        contactoId: Number(v.contactoId) > 0 ? Number(v.contactoId) : null,
        empresaId: null,
        pedidoId: Number(v.pedidoId) > 0 ? Number(v.pedidoId) : null,
        responsableId: Number(v.responsableId) > 0 ? Number(v.responsableId) : null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalCrear();
          this.mensajeExito.set(`Ticket ${res.codigoDocumento} abierto con SLA asignado.`);
          this.cargarTickets();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo crear el ticket.'));
        },
      });
  }

  abrirModalTransicion(t: TicketItem, destino: EstadoTicket): void {
    this.errorModal.set('');
    this.ticketEnTransicion.set(t);
    this.estadoDestino.set(destino);
    this.comentarioTransicion.set('');
    this.modalEstadoRef()?.nativeElement.showModal?.();
  }

  cerrarModalTransicion(): void {
    this.modalEstadoRef()?.nativeElement.close?.();
  }

  confirmarTransicion(): void {
    const tkt = this.ticketEnTransicion();
    if (!tkt) return;
    this.guardando.set(true);
    this.postventaApi
      .cambiarEstado(tkt.id, {
        estado: this.estadoDestino(),
        comentario: this.comentarioTransicion().trim() || null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalTransicion();
          this.mensajeExito.set(
            `Ticket ${res.codigoDocumento} actualizado a ${res.estado}${res.slaPausado ? ' (SLA en pausa)' : ''}.`
          );
          this.cargarTickets();
          if (this.ticketTimelineId() === res.id && res.contactoId) {
            this.cargarTimeline(res.contactoId);
          }
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo cambiar el estado del ticket.'));
        },
      });
  }

  alternarTimelineContacto(t: TicketItem): void {
    if (!t.contactoId) return;
    if (this.ticketTimelineId() === t.id) {
      this.ticketTimelineId.set(null);
      return;
    }
    this.ticketTimelineId.set(t.id);
    this.cargarTimeline(t.contactoId);
  }

  private cargarTimeline(contactoId: number): void {
    this.crmApi
      .listarLineaTiempoContacto(contactoId, 0, 15)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pag) => this.eventosTimeline.set(pag.content),
        error: () => this.eventosTimeline.set([]),
      });
  }
}
