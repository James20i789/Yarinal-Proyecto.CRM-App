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
import {
  DISPARADORES_AUTOMATIZACION,
  DisparadorAutomatizacion,
  EnvioCorreoLogItem,
  PlantillaCorreoItem,
  ReglaAutomatizacionItem,
  ReglaEjecucionItem,
  previsualizarPlantillaTexto,
} from '../../../core/models/automatizacion-reporte.models';
import { AutomatizacionApiService } from '../../../core/services/automatizacion-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

type SubvistaM5 = 'REGLAS' | 'PLANTILLAS' | 'EJECUCIONES';

@Component({
  selector: 'app-automatizacion-reglas',
  imports: [ReactiveFormsModule, FormsModule, DatePipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-m5">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">M5 · Motor de Automatización Idempotente, Plantillas y SMTP Opcional</h2>
          <p class="dato-sec">
            Reglas Disparador → Condiciones → Acciones, plantillas con variables y deduplicación estricta por clave única (<code>uk_regla_ejec_idemp</code>).
          </p>
        </div>
        <div class="acciones-barra">
          @if (puedeEditar()) {
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="ejecutandoCiclo()"
              (click)="ejecutarCicloAhora()"
            >
              {{ ejecutandoCiclo() ? 'Evaluando reglas...' : 'Ejecutar ciclo idempotente ahora' }}
            </button>
          }
          @if (puedeCrear() && subvista() === 'REGLAS') {
            <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalRegla()">
              + Nueva regla
            </button>
          }
          @if (puedeCrear() && subvista() === 'PLANTILLAS') {
            <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalPlantilla()">
              + Nueva plantilla
            </button>
          }
        </div>
      </div>

      <div class="tabs-m5 panel-superficie" role="tablist" aria-label="Áreas de automatización">
        <button
          type="button"
          class="btn btn-sm"
          [class.btn-primario]="subvista() === 'REGLAS'"
          [class.btn-secundario]="subvista() !== 'REGLAS'"
          (click)="subvista.set('REGLAS')"
        >
          Reglas ({{ reglas().length }})
        </button>
        <button
          type="button"
          class="btn btn-sm"
          [class.btn-primario]="subvista() === 'PLANTILLAS'"
          [class.btn-secundario]="subvista() !== 'PLANTILLAS'"
          (click)="subvista.set('PLANTILLAS')"
        >
          Plantillas y SMTP Opcional ({{ plantillas().length }})
        </button>
        <button
          type="button"
          class="btn btn-sm"
          [class.btn-primario]="subvista() === 'EJECUCIONES'"
          [class.btn-secundario]="subvista() !== 'EJECUCIONES'"
          (click)="subvista.set('EJECUCIONES')"
        >
          Historial de Ejecuciones ({{ ejecuciones().length }})
        </button>
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <!-- 1. REGLAS DISPARADOR -> CONDICIONES -> ACCIONES -->
      @if (subvista() === 'REGLAS') {
        @if (reglas().length === 0) {
          <div class="panel-superficie estado-vacio">No existen reglas de automatización configuradas.</div>
        } @else {
          <div class="lista-reglas">
            @for (r of reglas(); track r.id) {
              <article class="panel-superficie tarjeta-regla">
                <header class="regla-cab">
                  <div>
                    <div class="meta-regla">
                      <code>{{ r.codigo }}</code>
                      <app-badge-estado [texto]="r.disparador" variante="info" />
                      <app-badge-estado
                        [texto]="r.activo ? 'ACTIVA' : 'INACTIVA'"
                        [variante]="r.activo ? 'exito' : 'neutro'"
                      />
                    </div>
                    <h3>{{ r.nombre }}</h3>
                    @if (r.descripcion) {
                      <p class="dato-sec">{{ r.descripcion }}</p>
                    }
                  </div>

                  <div class="acciones-barra">
                    @if (puedeEditar()) {
                      <label class="switch-estado">
                        <input
                          type="checkbox"
                          [checked]="r.activo"
                          (change)="alternarEstadoRegla(r)"
                        />
                        <span>{{ r.activo ? 'Desactivar' : 'Activar' }}</span>
                      </label>
                      <button type="button" class="btn btn-secundario btn-sm" (click)="abrirModalEditarRegla(r)">
                        Editar
                      </button>
                    }
                    @if (puedeEliminar()) {
                      <button type="button" class="btn btn-peligro btn-sm" (click)="eliminarRegla(r)">
                        Eliminar
                      </button>
                    }
                  </div>
                </header>

                <div class="flujo-dca">
                  <div class="nodo-dca">
                    <span class="dato-sec">1. Disparador</span>
                    <strong>{{ r.disparador }}</strong>
                  </div>
                  <div class="nodo-dca">
                    <span class="dato-sec">2. Condiciones</span>
                    <code>{{ resumirMapa(r.condiciones) }}</code>
                  </div>
                  <div class="nodo-dca">
                    <span class="dato-sec">3. Acciones</span>
                    <code>{{ resumirMapa(r.acciones) }}</code>
                    @if (r.plantillaCodigo) {
                      <span class="dato-sec">Plantilla: <code>{{ r.plantillaCodigo }}</code></span>
                    }
                  </div>
                </div>
              </article>
            }
          </div>
        }
      }

      <!-- 2. PLANTILLAS DE CORREO CON VARIABLES Y CONFIGURACION SMTP OPCIONAL -->
      @if (subvista() === 'PLANTILLAS') {
        <section class="panel-superficie panel-smtp">
          <div>
            <h3 class="titulo-sec">Política y Configuración de Envío SMTP Opcional</h3>
            <p class="dato-sec">
              Todo correo transaccional se audita individualmente en <code>envio_correo_log</code>. El envío masivo (múltiples destinatarios) está bloqueado por diseño.
            </p>
          </div>
          <div class="controles-smtp">
            <label class="check-linea">
              <input
                type="checkbox"
                [ngModel]="smtpHabilitadoVista()"
                (ngModelChange)="smtpHabilitadoVista.set($event)"
              />
              Envío SMTP externo habilitado (desmarcado = solo registro auditado local)
            </label>
            <span class="dato-sec">
              Servidor configurado: <code>{{ smtpHostVista() }}:{{ smtpPortVista() }}</code>
            </span>
          </div>
        </section>

        <div class="grilla-plantillas">
          @for (p of plantillas(); track p.id) {
            <article class="panel-superficie tarjeta-plantilla">
              <header class="regla-cab">
                <div>
                  <code>{{ p.codigo }}</code>
                  <h3>{{ p.nombre }}</h3>
                </div>
                <div class="acciones-barra">
                  <app-badge-estado
                    [texto]="p.activo ? 'ACTIVA' : 'INACTIVA'"
                    [variante]="p.activo ? 'exito' : 'neutro'"
                  />
                  @if (puedeEditar()) {
                    <button type="button" class="btn btn-secundario btn-sm" (click)="abrirModalEditarPlantilla(p)">
                      Editar
                    </button>
                  }
                </div>
              </header>
              <p class="asunto-plt"><strong>Asunto:</strong> {{ p.asunto }}</p>
              <p class="cuerpo-plt">{{ p.cuerpo }}</p>
              <div class="dato-sec">
                Variables: <code>{{ (p.variables ?? []).join(', ') || 'ninguna' }}</code>
              </div>
            </article>
          }
        </div>

        <section class="panel-superficie bloque-tabla">
          <h3 class="titulo-sec">Bitácora de Correos Individuales Registrados ({{ correosLog().length }})</h3>
          <div class="tabla-contenedor">
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th>Fecha</th>
                  <th>Plantilla</th>
                  <th>Destinatario único</th>
                  <th>Asunto renderizado</th>
                  <th>Estado SMTP</th>
                </tr>
              </thead>
              <tbody>
                @for (c of correosLog(); track c.id) {
                  <tr>
                    <td>{{ c.fechaRegistro | date:'yyyy-MM-dd HH:mm:ss' }}</td>
                    <td><code>{{ c.plantillaCodigo || '—' }}</code></td>
                    <td>{{ c.destinatario }}</td>
                    <td>{{ c.asuntoRenderizado }}</td>
                    <td>
                      <app-badge-estado
                        [texto]="c.estadoEnvio"
                        [variante]="c.estadoEnvio === 'ERROR_SMTP' ? 'error' : (c.estadoEnvio === 'ENVIADO_SMTP' ? 'exito' : 'info')"
                      />
                    </td>
                  </tr>
                } @empty {
                  <tr><td colspan="5" class="estado-vacio">Sin notificaciones registradas aún.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </section>
      }

      <!-- 3. HISTORIAL PAGINADO DE EJECUCIONES CON CLAVES DE DEDUPLICACION -->
      @if (subvista() === 'EJECUCIONES') {
        <div class="barra-filtros panel-superficie">
          <div class="campo-form campo-flex">
            <label for="buscar-idemp">Buscar por clave de deduplicación o entidad</label>
            <input
              id="buscar-idemp"
              type="search"
              class="control-input"
              placeholder="REG:1:LEAD:101, FACTURA, SKU..."
              [ngModel]="filtroEjecucion()"
              (ngModelChange)="actualizarFiltroEjecucion($event)"
            />
          </div>
          <div class="campo-form">
            <label for="filtro-regla-ej">Filtrar por regla</label>
            <select
              id="filtro-regla-ej"
              class="control-input"
              [ngModel]="reglaFiltroId()"
              (ngModelChange)="filtrarEjecucionesPorRegla(Number($event))"
            >
              <option [ngValue]="0">Todas las reglas</option>
              @for (r of reglas(); track r.id) {
                <option [ngValue]="r.id">{{ r.codigo }} — {{ r.nombre }}</option>
              }
            </select>
          </div>
        </div>

        <section class="panel-superficie">
          <div class="tabla-contenedor">
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th>Fecha UTC</th>
                  <th>Regla</th>
                  <th>Entidad</th>
                  <th>Clave Única Deduplicación (<code>clave_idemp</code>)</th>
                  <th>Resultado</th>
                  <th>Detalle</th>
                </tr>
              </thead>
              <tbody>
                @for (ej of ejecucionesPaginadas(); track ej.id) {
                  <tr>
                    <td>{{ ej.fechaEjecucion | date:'yyyy-MM-dd HH:mm:ss' }}</td>
                    <td><code>{{ ej.reglaCodigo }}</code></td>
                    <td>{{ ej.entidadTipo }} #{{ ej.entidadId }}</td>
                    <td><code data-testid="clave-deduplicacion">{{ ej.claveIdemp }}</code></td>
                    <td>
                      <app-badge-estado
                        [texto]="ej.resultado"
                        [variante]="ej.resultado === 'EXITOSA' ? 'exito' : (ej.resultado === 'ERROR' ? 'error' : 'neutro')"
                      />
                    </td>
                    <td>{{ ej.detalle || '—' }}</td>
                  </tr>
                } @empty {
                  <tr><td colspan="6" class="estado-vacio">No hay ejecuciones registradas para el filtro actual.</td></tr>
                }
              </tbody>
            </table>
          </div>

          <div class="paginador">
            <span>
              Mostrando {{ ejecucionesPaginadas().length }} de {{ ejecucionesFiltradas().length }} ejecuciones
              (Página {{ paginaEjecuciones() + 1 }} de {{ totalPaginasEjecuciones() }})
            </span>
            <div class="paginador-controles">
              <button
                type="button"
                class="btn btn-secundario btn-sm"
                [disabled]="paginaEjecuciones() === 0"
                (click)="cambiarPaginaEjecuciones(-1)"
              >
                Anterior
              </button>
              <button
                type="button"
                class="btn btn-secundario btn-sm"
                [disabled]="paginaEjecuciones() + 1 >= totalPaginasEjecuciones()"
                (click)="cambiarPaginaEjecuciones(1)"
              >
                Siguiente
              </button>
            </div>
          </div>
        </section>
      }

      <!-- Modal Crear / Editar Regla -->
      <dialog #modalRegla class="modal-nativo modal-ancho" (close)="errorModal.set('')">
        <form [formGroup]="formRegla" (ngSubmit)="guardarRegla()">
          <header class="modal-cabecera">
            <h3 class="modal-titulo">
              {{ reglaEditandoId() ? 'Editar Regla de Automatización' : 'Nueva Regla Disparador → Condiciones → Acciones' }}
            </h3>
            <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalRegla()">Cerrar</button>
          </header>
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-form">
              <div class="campo-form">
                <label for="reg-cod">Código único</label>
                <input id="reg-cod" type="text" class="control-input" formControlName="codigo" [readonly]="reglaEditandoId() !== null" />
              </div>
              <div class="campo-form">
                <label for="reg-disp">Disparador</label>
                <select id="reg-disp" class="control-input" formControlName="disparador">
                  @for (d of disparadores; track d) {
                    <option [value]="d">{{ d }}</option>
                  }
                </select>
              </div>
            </div>

            <div class="campo-form">
              <label for="reg-nom">Nombre descriptivo</label>
              <input id="reg-nom" type="text" class="control-input" formControlName="nombre" />
            </div>

            <div class="grilla-form">
              <div class="campo-form">
                <label for="reg-dias">Condición: Días inactividad / Score mín.</label>
                <input id="reg-dias" type="number" min="0" class="control-input" formControlName="umbralCondicion" />
              </div>
              <div class="campo-form">
                <label for="reg-user">Acción: Usuario responsable (username)</label>
                <input id="reg-user" type="text" class="control-input" formControlName="responsableUsername" />
              </div>
              <div class="campo-form">
                <label for="reg-prio">Prioridad de tarea generada</label>
                <select id="reg-prio" class="control-input" formControlName="prioridadTarea">
                  <option value="ALTA">ALTA</option>
                  <option value="URGENTE">URGENTE</option>
                  <option value="MEDIA">MEDIA</option>
                  <option value="BAJA">BAJA</option>
                </select>
              </div>
            </div>

            <div class="grilla-form">
              <div class="campo-form">
                <label for="reg-titulo-t">Título base de tarea automática</label>
                <input id="reg-titulo-t" type="text" class="control-input" formControlName="tituloTarea" />
              </div>
              <div class="campo-form">
                <label for="reg-plt">Plantilla de correo asociada</label>
                <select id="reg-plt" class="control-input" formControlName="plantillaId">
                  <option [ngValue]="0">-- Sin plantilla de correo --</option>
                  @for (p of plantillas(); track p.id) {
                    <option [ngValue]="p.id">{{ p.codigo }} — {{ p.nombre }}</option>
                  }
                </select>
              </div>
            </div>

            <div class="acciones-barra">
              <label class="check-linea">
                <input type="checkbox" formControlName="crearTarea" />
                Crear tarea automática
              </label>
              <label class="check-linea">
                <input type="checkbox" formControlName="enviarCorreo" />
                Registrar / enviar correo individual
              </label>
              <label class="check-linea">
                <input type="checkbox" formControlName="activo" />
                Regla activa
              </label>
            </div>
          </div>
          <footer class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalRegla()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formRegla.invalid">
              Guardar regla
            </button>
          </footer>
        </form>
      </dialog>

      <!-- Modal Crear / Editar Plantilla -->
      <dialog #modalPlantilla class="modal-nativo modal-ancho" (close)="errorModal.set('')">
        <form [formGroup]="formPlantilla" (ngSubmit)="guardarPlantilla()">
          <header class="modal-cabecera">
            <h3 class="modal-titulo">
              {{ plantillaEditandoId() ? 'Editar Plantilla de Correo' : 'Nueva Plantilla con Variables' }}
            </h3>
            <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalPlantilla()">Cerrar</button>
          </header>
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-form">
              <div class="campo-form">
                <label for="plt-cod">Código</label>
                <input id="plt-cod" type="text" class="control-input" formControlName="codigo" [readonly]="plantillaEditandoId() !== null" />
              </div>
              <div class="campo-form">
                <label for="plt-nom">Nombre</label>
                <input id="plt-nom" type="text" class="control-input" formControlName="nombre" />
              </div>
            </div>
            <div class="campo-form">
              <label for="plt-asu">Asunto (admite variables como <code>{{ '{{nombre}}' }}</code>, <code>{{ '{{codigo}}' }}</code>)</label>
              <input id="plt-asu" type="text" class="control-input" formControlName="asunto" />
            </div>
            <div class="campo-form">
              <label for="plt-cue">Cuerpo del mensaje</label>
              <textarea id="plt-cue" rows="4" class="control-input" formControlName="cuerpo"></textarea>
            </div>
            <div class="campo-form">
              <label for="plt-vars">Variables declaradas (separadas por coma)</label>
              <input id="plt-vars" type="text" class="control-input" formControlName="variablesTexto" placeholder="nombre, fuente, codigo, saldo" />
            </div>
            <div class="vista-previa-plt">
              <span class="dato-sec">Vista previa con datos de ejemplo:</span>
              <strong>{{ vistaPreviaAsunto() }}</strong>
              <p>{{ vistaPreviaCuerpo() }}</p>
            </div>
            <label class="check-linea">
              <input type="checkbox" formControlName="activo" />
              Plantilla activa
            </label>
          </div>
          <footer class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalPlantilla()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formPlantilla.invalid">
              Guardar plantilla
            </button>
          </footer>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-m5 { display: flex; flex-direction: column; gap: var(--esp-4); }
    .barra-superior { display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-3); padding: var(--esp-4); }
    .tabs-m5 { display: flex; flex-wrap: wrap; gap: var(--esp-2); padding: var(--esp-2); }
    .titulo-sec { margin: 0 0 var(--esp-1); font-size: var(--fs-base); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); margin: 0; }
    .acciones-barra { display: flex; flex-wrap: wrap; align-items: safe center; gap: var(--esp-2); }
    .campo-flex { flex: 1 1 240px; }
    .lista-reglas { display: flex; flex-direction: column; gap: var(--esp-3); }
    .tarjeta-regla, .tarjeta-plantilla, .bloque-tabla { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .regla-cab { display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: var(--esp-3); }
    .meta-regla { display: flex; flex-wrap: wrap; align-items: center; gap: var(--esp-2); margin-block-end: var(--esp-1); }
    .regla-cab h3 { margin: 4px 0; font-size: var(--fs-base); }
    .switch-estado { display: inline-flex; align-items: center; gap: 6px; font-size: var(--fs-xs); font-weight: 600; cursor: pointer; padding: 4px 10px; border-radius: var(--radio-md); border: 1px solid var(--color-borde-fuerte); background: var(--color-superficie-alt); }
    .flujo-dca { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: var(--esp-3); padding: var(--esp-3); border-radius: var(--radio-md); background-color: var(--color-superficie-alt); }
    .nodo-dca { display: flex; flex-direction: column; gap: 4px; font-size: var(--fs-xs); }
    .panel-smtp { padding: var(--esp-4); display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-3); }
    .controles-smtp { display: flex; flex-direction: column; gap: var(--esp-1); }
    .grilla-plantillas { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: var(--esp-3); }
    .asunto-plt { margin: 0; font-size: var(--fs-sm); }
    .cuerpo-plt { margin: 0; font-size: var(--fs-xs); color: var(--color-texto-2); background: var(--color-fondo); padding: var(--esp-2); border-radius: var(--radio-sm); }
    .vista-previa-plt { padding: var(--esp-3); border-radius: var(--radio-md); background-color: var(--color-superficie-alt); display: flex; flex-direction: column; gap: 4px; font-size: var(--fs-xs); }
    .vista-previa-plt p { margin: 0; }
  `,
})
export class AutomatizacionReglasComponent implements OnInit {
  private readonly automatizacionApi = inject(AutomatizacionApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalReglaRef = viewChild<ElementRef<HTMLDialogElement>>('modalRegla');
  private readonly modalPlantillaRef = viewChild<ElementRef<HTMLDialogElement>>('modalPlantilla');

  protected readonly Number = Number;
  readonly disparadores = DISPARADORES_AUTOMATIZACION;

  readonly puedeCrear = computed(() => this.authService.tienePermiso('AUTOMATIZACION:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('AUTOMATIZACION:EDITAR'));
  readonly puedeEliminar = computed(() => this.authService.tienePermiso('AUTOMATIZACION:ELIMINAR'));

  readonly subvista = signal<SubvistaM5>('REGLAS');
  readonly reglas = signal<readonly ReglaAutomatizacionItem[]>([]);
  readonly plantillas = signal<readonly PlantillaCorreoItem[]>([]);
  readonly ejecuciones = signal<readonly ReglaEjecucionItem[]>([]);
  readonly correosLog = signal<readonly EnvioCorreoLogItem[]>([]);

  readonly smtpHabilitadoVista = signal(false);
  readonly smtpHostVista = signal('localhost');
  readonly smtpPortVista = signal(25);

  readonly ejecutandoCiclo = signal(false);
  readonly guardando = signal(false);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');
  readonly errorModal = signal('');

  readonly reglaEditandoId = signal<number | null>(null);
  readonly plantillaEditandoId = signal<number | null>(null);

  readonly reglaFiltroId = signal<number>(0);
  readonly filtroEjecucion = signal('');
  readonly paginaEjecuciones = signal(0);
  readonly tamanoPaginaEjecuciones = 8;

  readonly ejecucionesFiltradas = computed(() => {
    const q = this.filtroEjecucion().trim().toLowerCase();
    return this.ejecuciones().filter((e) => {
      if (!q) return true;
      return `${e.claveIdemp} ${e.reglaCodigo} ${e.entidadTipo} ${e.entidadId} ${e.detalle ?? ''}`
        .toLowerCase()
        .includes(q);
    });
  });

  readonly totalPaginasEjecuciones = computed(() =>
    Math.max(1, Math.ceil(this.ejecucionesFiltradas().length / this.tamanoPaginaEjecuciones))
  );

  readonly ejecucionesPaginadas = computed(() => {
    const ini = this.paginaEjecuciones() * this.tamanoPaginaEjecuciones;
    return this.ejecucionesFiltradas().slice(ini, ini + this.tamanoPaginaEjecuciones);
  });

  readonly formRegla = this.fb.group({
    codigo: ['', [Validators.required]],
    nombre: ['', [Validators.required]],
    disparador: ['LEAD_NUEVO' as DisparadorAutomatizacion, [Validators.required]],
    umbralCondicion: [7, [Validators.min(0)]],
    responsableUsername: ['vendedor'],
    prioridadTarea: ['ALTA'],
    tituloTarea: ['Seguimiento automático'],
    plantillaId: [0],
    crearTarea: [true],
    enviarCorreo: [true],
    activo: [true],
  });

  readonly formPlantilla = this.fb.group({
    codigo: ['', [Validators.required]],
    nombre: ['', [Validators.required]],
    asunto: ['', [Validators.required]],
    cuerpo: ['', [Validators.required]],
    variablesTexto: ['nombre, fuente'],
    activo: [true],
  });

  private readonly ejemploVars: Readonly<Record<string, string>> = {
    nombre: 'Mariana Villanueva',
    fuente: 'WEB',
    dias: '8',
    monto: 'PEN 15,000.00',
    almacen: 'Almacén Principal Lima',
    sku: 'POS-LEC-2D-USB',
    disponible: '4',
    minimo: '10',
    reorden: '20',
    cliente: 'Agroindustrias Andinas S.A.C.',
    codigo: 'B001-000001',
    saldo: 'PEN 590.00',
    vencimiento: '2026-12-01',
  };

  ngOnInit(): void {
    this.cargarTodo();
  }

  cargarTodo(): void {
    this.automatizacionApi
      .listarReglas()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.reglas.set(lista),
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'Error al cargar reglas.')),
      });
    this.automatizacionApi
      .listarPlantillas()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (lista) => this.plantillas.set(lista) });
    this.cargarEjecuciones();
    this.automatizacionApi
      .listarCorreosLog()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (lista) => this.correosLog.set(lista) });
  }

  cargarEjecuciones(): void {
    const rId = this.reglaFiltroId();
    this.automatizacionApi
      .listarEjecuciones(rId > 0 ? rId : null)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (lista) => this.ejecuciones.set(lista) });
  }

  filtrarEjecucionesPorRegla(reglaId: number): void {
    this.reglaFiltroId.set(reglaId);
    this.paginaEjecuciones.set(0);
    this.cargarEjecuciones();
  }

  actualizarFiltroEjecucion(valor: string): void {
    this.filtroEjecucion.set(valor);
    this.paginaEjecuciones.set(0);
  }

  cambiarPaginaEjecuciones(delta: number): void {
    const sig = this.paginaEjecuciones() + delta;
    if (sig >= 0 && sig < this.totalPaginasEjecuciones()) {
      this.paginaEjecuciones.set(sig);
    }
  }

  resumirMapa(mapa: Readonly<Record<string, unknown>> | null): string {
    if (!mapa || Object.keys(mapa).length === 0) return 'Sin parámetros adicionales';
    return Object.entries(mapa)
      .map(([k, v]) => `${k}=${String(v)}`)
      .join(', ');
  }

  vistaPreviaAsunto(): string {
    return previsualizarPlantillaTexto(this.formPlantilla.controls.asunto.value, this.ejemploVars);
  }

  vistaPreviaCuerpo(): string {
    return previsualizarPlantillaTexto(this.formPlantilla.controls.cuerpo.value, this.ejemploVars);
  }

  ejecutarCicloAhora(): void {
    this.ejecutandoCiclo.set(true);
    this.mensajeError.set('');
    this.automatizacionApi
      .ejecutarCicloManual()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.ejecutandoCiclo.set(false);
          this.mensajeExito.set(
            `Ciclo evaluado: ${res.reglasEvaluadas} reglas · ${res.nuevasEjecuciones} nuevas ejecuciones · ${res.ejecucionesOmitidasPorIdempotencia} omitidas por clave de deduplicación.`
          );
          this.cargarEjecuciones();
          this.automatizacionApi
            .listarCorreosLog()
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe({ next: (lista) => this.correosLog.set(lista) });
        },
        error: (err) => {
          this.ejecutandoCiclo.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo ejecutar el ciclo.'));
        },
      });
  }

  alternarEstadoRegla(r: ReglaAutomatizacionItem): void {
    this.mensajeError.set('');
    this.automatizacionApi
      .cambiarEstadoRegla(r.id, !r.activo)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (act) => {
          this.mensajeExito.set(
            `Regla ${act.codigo} ${act.activo ? 'activada' : 'desactivada'}.`
          );
          this.reglas.update((lista) => lista.map((it) => (it.id === act.id ? act : it)));
        },
        error: (err) =>
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo actualizar el estado de la regla.')),
      });
  }

  eliminarRegla(r: ReglaAutomatizacionItem): void {
    this.mensajeError.set('');
    this.automatizacionApi
      .eliminarRegla(r.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(`Regla ${r.codigo} eliminada o desactivada.`);
          this.cargarTodo();
        },
        error: (err) =>
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo eliminar la regla.')),
      });
  }

  abrirModalRegla(): void {
    this.errorModal.set('');
    this.reglaEditandoId.set(null);
    this.formRegla.reset({
      codigo: '',
      nombre: '',
      disparador: 'LEAD_NUEVO',
      umbralCondicion: 0,
      responsableUsername: 'vendedor',
      prioridadTarea: 'ALTA',
      tituloTarea: 'Contactar nuevo lead',
      plantillaId: this.plantillas()[0]?.id ?? 0,
      crearTarea: true,
      enviarCorreo: true,
      activo: true,
    });
    this.modalReglaRef()?.nativeElement.showModal?.();
  }

  abrirModalEditarRegla(r: ReglaAutomatizacionItem): void {
    this.errorModal.set('');
    this.reglaEditandoId.set(r.id);
    const cond = r.condiciones ?? {};
    const acc = r.acciones ?? {};
    const umbral = Number(cond['diasInactividad'] ?? cond['scoreMinimo'] ?? 0);
    const user = String(acc['responsableUsername'] ?? acc['asignarUsername'] ?? 'vendedor');
    this.formRegla.reset({
      codigo: r.codigo,
      nombre: r.nombre,
      disparador: r.disparador,
      umbralCondicion: umbral,
      responsableUsername: user,
      prioridadTarea: String(acc['prioridadTarea'] ?? 'ALTA'),
      tituloTarea: String(acc['tituloTarea'] ?? 'Seguimiento automático'),
      plantillaId: r.plantillaId ?? 0,
      crearTarea: Boolean(acc['crearTarea'] ?? true),
      enviarCorreo: Boolean(acc['enviarCorreo'] ?? true),
      activo: r.activo,
    });
    this.modalReglaRef()?.nativeElement.showModal?.();
  }

  cerrarModalRegla(): void {
    this.modalReglaRef()?.nativeElement.close?.();
  }

  guardarRegla(): void {
    if (this.formRegla.invalid) return;
    const v = this.formRegla.getRawValue();
    const condiciones: Record<string, unknown> =
      v.disparador === 'OPORTUNIDAD_INACTIVA'
        ? { diasInactividad: Number(v.umbralCondicion) || 7 }
        : { scoreMinimo: Number(v.umbralCondicion) || 0 };

    const acciones: Record<string, unknown> = {
      asignarUsername: v.responsableUsername.trim() || 'vendedor',
      responsableUsername: v.responsableUsername.trim() || 'vendedor',
      crearTarea: v.crearTarea,
      tituloTarea: v.tituloTarea.trim() || 'Seguimiento automático',
      prioridadTarea: v.prioridadTarea,
      enviarCorreo: v.enviarCorreo,
    };

    const payload = {
      codigo: v.codigo.trim().toUpperCase(),
      nombre: v.nombre.trim(),
      descripcion: null,
      disparador: v.disparador,
      condiciones,
      acciones,
      plantillaId: Number(v.plantillaId) > 0 ? Number(v.plantillaId) : null,
      activo: v.activo,
    };

    this.guardando.set(true);
    const editId = this.reglaEditandoId();
    const obs = editId
      ? this.automatizacionApi.actualizarRegla(editId, payload)
      : this.automatizacionApi.crearRegla(payload);

    obs.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (res) => {
        this.guardando.set(false);
        this.cerrarModalRegla();
        this.mensajeExito.set(`Regla ${res.codigo} guardada correctamente.`);
        this.cargarTodo();
      },
      error: (err) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar la regla.'));
      },
    });
  }

  abrirModalPlantilla(): void {
    this.errorModal.set('');
    this.plantillaEditandoId.set(null);
    this.formPlantilla.reset({
      codigo: '',
      nombre: '',
      asunto: 'Notificación {{nombre}}',
      cuerpo: 'Hola {{nombre}}, seguimiento de {{codigo}}.',
      variablesTexto: 'nombre, codigo',
      activo: true,
    });
    this.modalPlantillaRef()?.nativeElement.showModal?.();
  }

  abrirModalEditarPlantilla(p: PlantillaCorreoItem): void {
    this.errorModal.set('');
    this.plantillaEditandoId.set(p.id);
    this.formPlantilla.reset({
      codigo: p.codigo,
      nombre: p.nombre,
      asunto: p.asunto,
      cuerpo: p.cuerpo,
      variablesTexto: (p.variables ?? []).join(', '),
      activo: p.activo,
    });
    this.modalPlantillaRef()?.nativeElement.showModal?.();
  }

  cerrarModalPlantilla(): void {
    this.modalPlantillaRef()?.nativeElement.close?.();
  }

  guardarPlantilla(): void {
    if (this.formPlantilla.invalid) return;
    const v = this.formPlantilla.getRawValue();
    const variables = v.variablesTexto
      .split(',')
      .map((s) => s.trim())
      .filter((s) => s.length > 0);

    const payload = {
      codigo: v.codigo.trim().toUpperCase(),
      nombre: v.nombre.trim(),
      asunto: v.asunto.trim(),
      cuerpo: v.cuerpo.trim(),
      variables,
      activo: v.activo,
    };

    this.guardando.set(true);
    const editId = this.plantillaEditandoId();
    const obs = editId
      ? this.automatizacionApi.actualizarPlantilla(editId, payload)
      : this.automatizacionApi.crearPlantilla(payload);

    obs.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (res) => {
        this.guardando.set(false);
        this.cerrarModalPlantilla();
        this.mensajeExito.set(`Plantilla ${res.codigo} guardada correctamente.`);
        this.cargarTodo();
      },
      error: (err) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar la plantilla.'));
      },
    });
  }
}
