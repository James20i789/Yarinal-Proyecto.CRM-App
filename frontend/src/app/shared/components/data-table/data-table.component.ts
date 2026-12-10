import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { PageResponse } from '../../../core/models/api.models';

@Component({
  selector: 'app-data-table',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="panel-superficie contenedor-data-table">
      <div
        tabindex="0"
        role="region"
        [attr.aria-label]="ariaLabel()"
        class="tabla-contenedor"
      >
        @if (cargando()) {
          <div class="estado-vacio" role="status">
            <p class="estado-titulo">{{ mensajeCarga() }}</p>
          </div>
        } @else if (error()) {
          <div class="estado-vacio estado-error" role="alert">
            <p class="estado-titulo">{{ error() }}</p>
            <button type="button" class="btn btn-secundario btn-sm" (click)="reintentar.emit()">
              Reintentar carga
            </button>
          </div>
        } @else if (vacio()) {
          <div class="estado-vacio">
            <p class="estado-titulo">{{ mensajeVacio() }}</p>
          </div>
        } @else {
          <ng-content />
        }
      </div>

      @if (pagina(); as pag) {
        <div class="paginador">
          <div class="paginador-resumen">
            <span>
              Página <strong>{{ pag.page + 1 }}</strong> de
              <strong>{{ pag.totalPages || 1 }}</strong> · Total:
              <strong>{{ pag.totalElements }}</strong> {{ etiquetaEntidad() }}
            </span>
          </div>

          <div class="paginador-controles">
            <label class="selector-tamano">
              <span>Filas:</span>
              <select
                class="control-input select-filas"
                [value]="pag.size"
                [disabled]="cargando()"
                (change)="alCambiarTamano($event)"
              >
                <option [value]="10">10</option>
                <option [value]="20">20</option>
                <option [value]="50">50</option>
              </select>
            </label>

            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="pag.first || cargando()"
              (click)="cambioPagina.emit(pag.page - 1)"
            >
              Anterior
            </button>
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="pag.last || cargando()"
              (click)="cambioPagina.emit(pag.page + 1)"
            >
              Siguiente
            </button>
          </div>
        </div>
      }
    </div>
  `,
  styles: `
    .contenedor-data-table {
      overflow: hidden;
    }

    .estado-titulo {
      margin: 0 0 var(--esp-2);
    }

    .estado-error {
      color: var(--color-error);
    }

    .paginador-resumen {
      display: flex;
      align-items: safe center;
      gap: var(--esp-2);
    }

    .selector-tamano {
      display: inline-flex;
      align-items: safe center;
      gap: var(--esp-1);
      font-size: var(--fs-xs);
    }

    .select-filas {
      inline-size: auto;
      padding-block: 0.2rem;
      padding-inline: var(--esp-2);
      font-size: var(--fs-xs);
    }
  `,
})
export class DataTableComponent {
  readonly ariaLabel = input<string>('Tabla paginada de datos');
  readonly cargando = input<boolean>(false);
  readonly mensajeCarga = input<string>('Cargando registros...');
  readonly error = input<string>('');
  readonly vacio = input<boolean>(false);
  readonly mensajeVacio = input<string>(
    'No se encontraron registros con los criterios seleccionados.'
  );
  readonly pagina = input<PageResponse<unknown> | null>(null);
  readonly etiquetaEntidad = input<string>('registros');

  readonly cambioPagina = output<number>();
  readonly cambioTamano = output<number>();
  readonly reintentar = output<void>();

  alCambiarTamano(evento: Event): void {
    const valor = Number((evento.target as HTMLSelectElement).value);
    if (!Number.isNaN(valor) && valor > 0) {
      this.cambioTamano.emit(valor);
    }
  }
}
