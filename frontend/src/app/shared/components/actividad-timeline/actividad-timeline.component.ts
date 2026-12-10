import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  ActividadTimelineItem,
  NotaTimelineRequest,
  TipoActividad,
} from '../../../core/models/crm.models';
import { BadgeEstadoComponent, VarianteBadge } from '../badge-estado/badge-estado.component';

const TIPOS_FILTRO_TIMELINE: readonly ('TODOS' | TipoActividad)[] = [
  'TODOS',
  'NOTA',
  'CAMBIO_ETAPA',
  'CAMBIO_ESTADO',
  'CONSENTIMIENTO',
  'FUSION',
  'SISTEMA',
];

@Component({
  selector: 'app-actividad-timeline',
  imports: [ReactiveFormsModule, DatePipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="timeline-bloque" aria-label="Línea de tiempo cronológica de actividades">
      @if (puedeAgregarNota()) {
        <form [formGroup]="notaForm" (ngSubmit)="enviarNota()" class="form-nota">
          <div class="campo-form">
            <label for="tl-resumen-nota">Registrar nota o apunte comercial</label>
            <input
              id="tl-resumen-nota"
              type="text"
              class="control-input"
              formControlName="resumen"
              maxlength="255"
              placeholder="Ej. Llamada de seguimiento sobre propuesta comercial"
            />
          </div>
          <div class="campo-form">
            <label for="tl-detalle-nota">Detalle adicional (opcional)</label>
            <textarea
              id="tl-detalle-nota"
              rows="2"
              class="control-input"
              formControlName="detalle"
              maxlength="2000"
              placeholder="Acuerdos, objeciones o próximos pasos..."
            ></textarea>
          </div>
          @if (errorForm()) {
            <p class="error-campo" role="alert">{{ errorForm() }}</p>
          }
          <div class="pie-form-nota">
            <button type="submit" class="btn btn-primario btn-sm" [disabled]="guardandoNota()">
              {{ guardandoNota() ? 'Registrando...' : '+ Guardar nota en timeline' }}
            </button>
          </div>
        </form>
      }

      <div class="filtros-tipo" role="group" aria-label="Filtrar eventos por tipo">
        @for (tipo of tiposFiltro; track tipo) {
          <button
            type="button"
            class="pill-tipo"
            [class.activo]="tipoSeleccionado() === tipo"
            (click)="tipoSeleccionado.set(tipo)"
          >
            {{ tipo === 'TODOS' ? 'Todos (' + actividades().length + ')' : tipo }}
          </button>
        }
      </div>

      @if (cargando()) {
        <p class="estado-vacio" role="status">Cargando línea de tiempo...</p>
      } @else if (actividadesFiltradas().length === 0) {
        <p class="estado-vacio">No hay actividades registradas para este criterio.</p>
      } @else {
        <ol class="lista-timeline">
          @for (ev of actividadesFiltradas(); track ev.id) {
            <li class="evento-item">
              <span class="evento-marcador" aria-hidden="true"></span>
              <article class="evento-tarjeta">
                <header class="evento-cabecera">
                  <div class="acciones-celda">
                    <app-badge-estado [texto]="ev.tipo" [variante]="variantePorTipo(ev.tipo)" />
                    <span class="evento-entidad">{{ ev.entidadTipo }} #{{ ev.entidadId }}</span>
                  </div>
                  <time class="evento-fecha" [attr.datetime]="ev.fechaEvento">
                    {{ ev.fechaEvento | date:'yyyy-MM-dd HH:mm' }}
                  </time>
                </header>

                <p class="evento-resumen">{{ ev.resumen }}</p>

                @if (ev.detalle) {
                  <p class="evento-detalle">{{ ev.detalle }}</p>
                }

                <footer class="evento-pie">
                  <span class="evento-autor">
                    Registrado por: <strong>{{ ev.username ?? 'sistema' }}</strong>
                  </span>
                  @if (entradasMetadata(ev.metadata).length > 0) {
                    <div class="chips-meta">
                      @for (par of entradasMetadata(ev.metadata); track par.clave) {
                        <span class="chip-meta">{{ par.clave }}: {{ par.valor }}</span>
                      }
                    </div>
                  }
                  @if (permitirInspeccion()) {
                    <button
                      type="button"
                      class="btn btn-secundario btn-sm"
                      (click)="seleccionarActividad.emit(ev)"
                    >
                      Ver detalle
                    </button>
                  }
                </footer>
              </article>
            </li>
          }
        </ol>
      }

      @if (hayMasPaginas() && !cargando()) {
        <div class="cargar-mas">
          <button type="button" class="btn btn-secundario btn-sm" (click)="cargarMas.emit()">
            Cargar eventos anteriores
          </button>
        </div>
      }
    </section>
  `,
  styles: `
    .timeline-bloque {
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .form-nota {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-fondo);
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .pie-form-nota {
      display: flex;
      justify-content: flex-end;
    }

    .filtros-tipo {
      display: flex;
      flex-wrap: wrap;
      gap: var(--esp-1);
    }

    .pill-tipo {
      padding: 0.2rem 0.6rem;
      border-radius: var(--radio-pill);
      border: 1px solid var(--color-borde-fuerte);
      background-color: var(--color-superficie);
      font-size: var(--fs-xs);
      font-weight: 600;
      color: var(--color-texto-2);
      cursor: pointer;
    }

    .pill-tipo.activo {
      background-color: var(--color-primario-suave);
      border-color: var(--color-primario);
      color: var(--color-primario-700);
    }

    .lista-timeline {
      list-style: none;
      margin: 0;
      padding: 0 0 0 var(--esp-4);
      border-inline-start: 2px solid var(--color-borde-fuerte);
      display: flex;
      flex-direction: column;
      gap: var(--esp-3);
    }

    .evento-item {
      position: relative;
    }

    .evento-marcador {
      position: absolute;
      inset-inline-start: calc(-1 * var(--esp-4) - 6px);
      inset-block-start: var(--esp-3);
      inline-size: 10px;
      block-size: 10px;
      border-radius: 50%;
      background-color: var(--color-primario);
      border: 2px solid var(--color-superficie);
    }

    .evento-tarjeta {
      padding: var(--esp-3);
      border: 1px solid var(--color-borde);
      border-radius: var(--radio-md);
      background-color: var(--color-superficie);
      display: flex;
      flex-direction: column;
      gap: var(--esp-2);
    }

    .evento-cabecera {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
    }

    .evento-entidad {
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .evento-fecha {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .evento-resumen {
      margin: 0;
      font-size: var(--fs-sm);
      font-weight: 600;
      color: var(--color-texto);
    }

    .evento-detalle {
      margin: 0;
      font-size: var(--fs-sm);
      color: var(--color-texto-2);
      white-space: pre-line;
    }

    .evento-pie {
      display: flex;
      flex-wrap: wrap;
      align-items: safe center;
      justify-content: space-between;
      gap: var(--esp-2);
      padding-block-start: var(--esp-1);
      border-block-start: 1px dashed var(--color-borde);
    }

    .evento-autor {
      font-size: var(--fs-xs);
      color: var(--color-texto-3);
    }

    .chips-meta {
      display: flex;
      flex-wrap: wrap;
      gap: var(--esp-1);
    }

    .chip-meta {
      padding: 0.1rem 0.45rem;
      border-radius: var(--radio-sm);
      background-color: var(--color-superficie-alt);
      font-family: var(--fuente-mono);
      font-size: var(--fs-xs);
      color: var(--color-texto-2);
    }

    .cargar-mas {
      display: flex;
      justify-content: center;
    }
  `,
})
export class ActividadTimelineComponent {
  private readonly fb = inject(NonNullableFormBuilder);

  readonly actividades = input.required<readonly ActividadTimelineItem[]>();
  readonly cargando = input<boolean>(false);
  readonly guardandoNota = input<boolean>(false);
  readonly puedeAgregarNota = input<boolean>(false);
  readonly hayMasPaginas = input<boolean>(false);
  readonly permitirInspeccion = input<boolean>(false);

  readonly registrarNota = output<NotaTimelineRequest>();
  readonly cargarMas = output<void>();
  readonly seleccionarActividad = output<ActividadTimelineItem>();

  readonly tiposFiltro = TIPOS_FILTRO_TIMELINE;
  readonly tipoSeleccionado = signal<'TODOS' | TipoActividad>('TODOS');
  readonly errorForm = signal<string>('');

  readonly actividadesFiltradas = computed<readonly ActividadTimelineItem[]>(() => {
    const filtro = this.tipoSeleccionado();
    if (filtro === 'TODOS') {
      return this.actividades();
    }
    return this.actividades().filter((a) => a.tipo === filtro);
  });

  readonly notaForm = this.fb.group({
    resumen: ['', [Validators.required, Validators.maxLength(255)]],
    detalle: ['', [Validators.maxLength(2000)]],
  });

  enviarNota(): void {
    const raw = this.notaForm.getRawValue();
    const resumen = raw.resumen.trim();
    if (!resumen) {
      this.errorForm.set('El resumen de la nota es obligatorio.');
      return;
    }
    this.errorForm.set('');
    this.registrarNota.emit({
      resumen,
      detalle: raw.detalle.trim() ? raw.detalle.trim() : null,
    });
    this.notaForm.reset({ resumen: '', detalle: '' });
  }

  variantePorTipo(tipo: TipoActividad): VarianteBadge {
    switch (tipo) {
      case 'NOTA':
      case 'LLAMADA':
      case 'REUNION':
      case 'CORREO':
        return 'info';
      case 'CAMBIO_ETAPA':
      case 'CONSENTIMIENTO':
        return 'exito';
      case 'FUSION':
      case 'CAMBIO_ESTADO':
        return 'alerta';
      default:
        return 'neutro';
    }
  }

  entradasMetadata(
    meta: Readonly<Record<string, unknown>> | null
  ): readonly { readonly clave: string; readonly valor: string }[] {
    if (!meta) {
      return [];
    }
    return Object.entries(meta).map(([clave, val]) => ({
      clave,
      valor: String(val),
    }));
  }
}
