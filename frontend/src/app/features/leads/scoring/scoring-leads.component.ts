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
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';
import { extraerMensajeError } from '../../../core/models/api.models';
import {
  CRITERIOS_SCORING_LEAD,
  CriterioScoringLead,
  ReglaScoringLeadItem,
  ReglaScoringLeadRequest,
} from '../../../core/models/lead.models';
import { LeadApiService } from '../../../core/services/lead-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-scoring-leads',
  imports: [ReactiveFormsModule, DatePipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-scoring">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="subtitulo-bloque">Reglas de Lead Scoring (0 – 100 pts)</h2>
          <p class="ayuda-campo">
            Cada regla activa suma o resta puntos automáticamente al crear, editar o recalcular leads.
          </p>
        </div>

        <div class="acciones-barra">
          @if (puedeEditar()) {
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="recalculando()"
              (click)="recalcularTodos()"
            >
              {{ recalculando() ? 'Recalculando...' : 'Recalcular todos los leads' }}
            </button>
            <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">
              + Nueva regla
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

      <div class="panel-superficie tabla-contenedor">
        @if (cargando()) {
          <div class="estado-vacio" role="status">Cargando reglas de scoring...</div>
        } @else if (reglas().length === 0) {
          <div class="estado-vacio">No hay reglas de scoring configuradas.</div>
        } @else {
          <table class="tabla-datos">
            <thead>
              <tr>
                <th>Código</th>
                <th>Nombre</th>
                <th>Criterio</th>
                <th>Valor</th>
                <th>Puntos</th>
                <th>Estado</th>
                <th>Actualizado</th>
                @if (puedeEditar() || puedeEliminar()) {
                  <th>Acciones</th>
                }
              </tr>
            </thead>
            <tbody>
              @for (r of reglas(); track r.id) {
                <tr>
                  <td><code>{{ r.codigo }}</code></td>
                  <td><strong>{{ r.nombre }}</strong></td>
                  <td><code>{{ r.criterio }}</code></td>
                  <td>{{ r.valorCriterio || '—' }}</td>
                  <td>
                    <app-badge-estado
                      [texto]="(r.puntos >= 0 ? '+' : '') + r.puntos + ' pts'"
                      [variante]="r.puntos >= 0 ? 'exito' : 'error'"
                    />
                  </td>
                  <td>
                    <app-badge-estado
                      [texto]="r.activo ? 'Activa' : 'Inactiva'"
                      [variante]="r.activo ? 'info' : 'neutro'"
                    />
                  </td>
                  <td>{{ r.fechaActualizacion | date:'yyyy-MM-dd HH:mm' }}</td>
                  @if (puedeEditar() || puedeEliminar()) {
                    <td class="acciones-celda">
                      @if (puedeEditar()) {
                        <button type="button" class="btn btn-secundario btn-sm" (click)="abrirModalEditar(r)">
                          Editar
                        </button>
                      }
                      @if (puedeEliminar()) {
                        <button type="button" class="btn btn-peligro btn-sm" (click)="eliminarRegla(r)">
                          Eliminar
                        </button>
                      }
                    </td>
                  }
                </tr>
              }
            </tbody>
          </table>
        }
      </div>

      <dialog #modalRegla class="modal-nativo" (close)="alCerrarModal()">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">
            {{ reglaEditando() ? 'Editar regla de scoring' : 'Nueva regla de scoring' }}
          </h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModal()">Cerrar</button>
        </div>

        <form [formGroup]="formRegla" (ngSubmit)="guardarRegla()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }

            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="regla-codigo">Código *</label>
                <input id="regla-codigo" class="control-input" formControlName="codigo" placeholder="EJ: FUENTE_REFERIDO" />
              </div>

              <div class="campo-formulario">
                <label for="regla-puntos">Puntos (-100 a 100) *</label>
                <input id="regla-puntos" type="number" class="control-input" formControlName="puntos" />
              </div>
            </div>

            <div class="campo-formulario">
              <label for="regla-nombre">Nombre descriptivo *</label>
              <input id="regla-nombre" class="control-input" formControlName="nombre" placeholder="Lead referido con alto potencial" />
            </div>

            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="regla-criterio">Criterio de evaluación *</label>
                <select id="regla-criterio" class="control-input" formControlName="criterio">
                  @for (c of criterios; track c) {
                    <option [value]="c">{{ c }}</option>
                  }
                </select>
              </div>

              <div class="campo-formulario">
                <label for="regla-valor">Valor del criterio (para FUENTE_ES o INACTIVO_DIAS)</label>
                <input id="regla-valor" class="control-input" formControlName="valorCriterio" placeholder="REFERIDO o 14" />
              </div>
            </div>

            <label class="check-linea">
              <input type="checkbox" formControlName="activo" />
              <span>Regla activa para cálculo automático</span>
            </label>
          </div>

          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModal()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formRegla.invalid">
              {{ guardando() ? 'Guardando...' : 'Guardar regla' }}
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-scoring {
      display: flex;
      flex-direction: column;
      gap: var(--esp-4);
    }

    .barra-superior {
      display: flex;
      align-items: safe center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: var(--esp-3);
      padding: var(--esp-4);
    }

    .subtitulo-bloque {
      margin: 0 0 var(--esp-1);
      font-size: var(--fs-lg);
    }

    .acciones-barra {
      display: flex;
      flex-wrap: wrap;
      gap: var(--esp-2);
    }

    .grilla-dos {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: var(--esp-3);
    }
  `,
})
export class ScoringLeadsComponent implements OnInit {
  private readonly leadApi = inject(LeadApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalRef = viewChild<ElementRef<HTMLDialogElement>>('modalRegla');

  readonly criterios = CRITERIOS_SCORING_LEAD;
  readonly puedeEditar = computed(() => this.authService.tienePermiso('LEAD:EDITAR'));
  readonly puedeEliminar = computed(() => this.authService.tienePermiso('LEAD:ELIMINAR'));

  readonly reglas = signal<readonly ReglaScoringLeadItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly recalculando = signal(false);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');
  readonly errorModal = signal('');
  readonly reglaEditando = signal<ReglaScoringLeadItem | null>(null);

  readonly formRegla = this.fb.group({
    codigo: ['', [Validators.required, Validators.maxLength(60)]],
    nombre: ['', [Validators.required, Validators.maxLength(160)]],
    criterio: ['TIENE_EMAIL' as CriterioScoringLead, [Validators.required]],
    valorCriterio: [''],
    puntos: [10, [Validators.required, Validators.min(-100), Validators.max(100)]],
    activo: [true],
  });

  ngOnInit(): void {
    this.cargarReglas();
  }

  cargarReglas(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.leadApi
      .listarReglasScoring()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.reglas.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar las reglas de scoring.'));
          this.cargando.set(false);
        },
      });
  }

  recalcularTodos(): void {
    this.recalculando.set(true);
    this.mensajeError.set('');
    this.mensajeExito.set('');
    this.leadApi
      .recalcularScoring()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.recalculando.set(false);
          this.mensajeExito.set(`Scoring recalculado correctamente en ${res.leadsActualizados} leads.`);
        },
        error: (err) => {
          this.recalculando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo recalcular el scoring.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.reglaEditando.set(null);
    this.errorModal.set('');
    this.formRegla.reset({
      codigo: '',
      nombre: '',
      criterio: 'TIENE_EMAIL',
      valorCriterio: '',
      puntos: 10,
      activo: true,
    });
    this.modalRef()?.nativeElement.showModal();
  }

  abrirModalEditar(regla: ReglaScoringLeadItem): void {
    this.reglaEditando.set(regla);
    this.errorModal.set('');
    this.formRegla.reset({
      codigo: regla.codigo,
      nombre: regla.nombre,
      criterio: regla.criterio,
      valorCriterio: regla.valorCriterio ?? '',
      puntos: regla.puntos,
      activo: regla.activo,
    });
    this.modalRef()?.nativeElement.showModal();
  }

  cerrarModal(): void {
    this.modalRef()?.nativeElement.close();
  }

  alCerrarModal(): void {
    this.errorModal.set('');
  }

  guardarRegla(): void {
    if (this.formRegla.invalid) {
      this.formRegla.markAllAsTouched();
      return;
    }
    const raw = this.formRegla.getRawValue();
    const payload: ReglaScoringLeadRequest = {
      codigo: raw.codigo.trim(),
      nombre: raw.nombre.trim(),
      criterio: raw.criterio,
      valorCriterio: raw.valorCriterio.trim() || null,
      puntos: Number(raw.puntos),
      activo: raw.activo,
    };

    this.guardando.set(true);
    this.errorModal.set('');
    const editando = this.reglaEditando();
    const obs = editando
      ? this.leadApi.actualizarReglaScoring(editando.id, payload)
      : this.leadApi.crearReglaScoring(payload);

    obs.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.guardando.set(false);
        this.cerrarModal();
        this.mensajeExito.set(
          editando ? 'Regla de scoring actualizada.' : 'Regla de scoring creada.'
        );
        this.cargarReglas();
      },
      error: (err) => {
        this.guardando.set(false);
        this.errorModal.set(extraerMensajeError(err, 'No se pudo guardar la regla de scoring.'));
      },
    });
  }

  eliminarRegla(regla: ReglaScoringLeadItem): void {
    this.mensajeError.set('');
    this.mensajeExito.set('');
    this.leadApi
      .eliminarReglaScoring(regla.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.mensajeExito.set(`Regla "${regla.codigo}" eliminada.`);
          this.cargarReglas();
        },
        error: (err) => {
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo eliminar la regla.'));
        },
      });
  }
}
