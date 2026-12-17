import { DecimalPipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';
import { extraerMensajeError } from '../../../core/models/api.models';
import {
  AntiguedadSaldosResponse,
  ItemAntiguedadItem,
} from '../../../core/models/facturacion-postventa.models';
import { FacturacionApiService } from '../../../core/services/facturacion-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-cuentas-por-cobrar',
  imports: [FormsModule, DecimalPipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-aging">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">Cuentas por Cobrar · Antigüedad de Saldos (Aging)</h2>
          <p class="dato-sec">
            Clasificación exacta de cartera pendiente en 4 tramos de vencimiento (0–30, 31–60, 61–90 y +90 días).
          </p>
        </div>

        <div class="controles-corte">
          <div class="campo-form">
            <label for="fecha-corte-aging">Fecha de corte</label>
            <input
              id="fecha-corte-aging"
              type="date"
              class="control-input"
              [ngModel]="fechaCorte()"
              (ngModelChange)="fechaCorte.set($event)"
            />
          </div>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cargarAntiguedad()">
            Consultar corte
          </button>
          @if (puedeActualizarVencidas()) {
            <button type="button" class="btn btn-primario btn-sm" (click)="ejecutarMarcadoVencidas()">
              Actualizar facturas vencidas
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

      @if (reporte(); as rep) {
        <div class="grilla-tramos">
          <button
            type="button"
            class="tarjeta-tramo panel-superficie"
            [class.tramo-activo]="tramoFiltro() === ''"
            (click)="tramoFiltro.set('')"
          >
            <span class="etiqueta-tramo">Total por Cobrar</span>
            <strong class="monto-tramo">PEN {{ rep.totalPorCobrar | number:'1.2-2' }}</strong>
            <span class="dato-sec">{{ rep.items.length }} comprobantes abiertos</span>
          </button>

          <button
            type="button"
            class="tarjeta-tramo panel-superficie"
            [class.tramo-activo]="tramoFiltro() === '0-30'"
            (click)="tramoFiltro.set('0-30')"
          >
            <span class="etiqueta-tramo">0 – 30 días</span>
            <strong class="monto-tramo texto-ok">PEN {{ rep.tramo0a30 | number:'1.2-2' }}</strong>
            <span class="dato-sec">Vigente / mora temprana</span>
          </button>

          <button
            type="button"
            class="tarjeta-tramo panel-superficie"
            [class.tramo-activo]="tramoFiltro() === '31-60'"
            (click)="tramoFiltro.set('31-60')"
          >
            <span class="etiqueta-tramo">31 – 60 días</span>
            <strong class="monto-tramo texto-info">PEN {{ rep.tramo31a60 | number:'1.2-2' }}</strong>
            <span class="dato-sec">Seguimiento preventivo</span>
          </button>

          <button
            type="button"
            class="tarjeta-tramo panel-superficie"
            [class.tramo-activo]="tramoFiltro() === '61-90'"
            (click)="tramoFiltro.set('61-90')"
          >
            <span class="etiqueta-tramo">61 – 90 días</span>
            <strong class="monto-tramo texto-alerta">PEN {{ rep.tramo61a90 | number:'1.2-2' }}</strong>
            <span class="dato-sec">Cobranza prioritaria</span>
          </button>

          <button
            type="button"
            class="tarjeta-tramo panel-superficie"
            [class.tramo-activo]="tramoFiltro() === '+90'"
            (click)="tramoFiltro.set('+90')"
          >
            <span class="etiqueta-tramo">+90 días</span>
            <strong class="monto-tramo texto-peligro">PEN {{ rep.tramoMas90 | number:'1.2-2' }}</strong>
            <span class="dato-sec">Cartera crítica vencida</span>
          </button>
        </div>

        @if (itemsFiltrados().length === 0) {
          <div class="panel-superficie estado-vacio">
            No existen cuentas por cobrar abiertas en el tramo seleccionado.
          </div>
        } @else {
          <div class="panel-superficie tabla-contenedor">
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th>Comprobante</th>
                  <th>Cliente</th>
                  <th>Emisión</th>
                  <th>Vencimiento</th>
                  <th>Días vencidos</th>
                  <th>Tramo</th>
                  <th>Total</th>
                  <th>Saldo pendiente</th>
                </tr>
              </thead>
              <tbody>
                @for (it of itemsFiltrados(); track it.facturaId) {
                  <tr>
                    <td><code>{{ it.codigoDocumento }}</code></td>
                    <td><strong>{{ it.clienteNombre }}</strong></td>
                    <td>{{ it.fechaEmision }}</td>
                    <td>{{ it.fechaVencimiento }}</td>
                    <td>{{ it.diasVencidos }} días</td>
                    <td>
                      <app-badge-estado [texto]="it.tramo + ' días'" [variante]="varianteTramo(it)" />
                    </td>
                    <td>{{ it.moneda }} {{ it.total | number:'1.2-2' }}</td>
                    <td><strong>{{ it.moneda }} {{ it.saldo | number:'1.2-2' }}</strong></td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      } @else if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Calculando antigüedad de saldos...</div>
      }
    </div>
  `,
  styles: `
    .vista-aging { display: flex; flex-direction: column; gap: var(--esp-4); }
    .barra-superior { display: flex; justify-content: space-between; align-items: flex-end; flex-wrap: wrap; gap: var(--esp-3); padding: var(--esp-4); }
    .titulo-sec { margin: 0 0 var(--esp-1); font-size: var(--fs-lg); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); margin: 0; }
    .controles-corte { display: flex; align-items: flex-end; flex-wrap: wrap; gap: var(--esp-2); }
    .grilla-tramos { display: grid; grid-template-columns: repeat(auto-fit, minmax(195px, 1fr)); gap: var(--esp-3); }
    .tarjeta-tramo { text-align: start; padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-1); cursor: pointer; transition: border-color 140ms ease, transform 140ms ease; }
    .tarjeta-tramo:hover { border-color: var(--color-primario); }
    .tarjeta-tramo.tramo-activo { border: 2px solid var(--color-primario); background-color: var(--color-primario-suave); }
    .etiqueta-tramo { font-size: var(--fs-xs); font-weight: 700; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-texto-2); }
    .monto-tramo { font-size: var(--fs-xl); }
    .texto-ok { color: var(--color-exito); }
    .texto-info { color: var(--color-info); }
    .texto-alerta { color: var(--color-alerta); }
    .texto-peligro { color: var(--color-error); }
  `,
})
export class CuentasPorCobrarComponent implements OnInit {
  private readonly facturacionApi = inject(FacturacionApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly puedeActualizarVencidas = computed(() =>
    this.authService.tienePermiso('FACTURACION:CREAR')
  );

  readonly fechaCorte = signal(new Date().toISOString().slice(0, 10));
  readonly reporte = signal<AntiguedadSaldosResponse | null>(null);
  readonly tramoFiltro = signal<string>('');
  readonly cargando = signal(false);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');

  readonly itemsFiltrados = computed(() => {
    const rep = this.reporte();
    if (!rep) return [];
    const tr = this.tramoFiltro();
    return tr ? rep.items.filter((i) => i.tramo === tr) : rep.items;
  });

  ngOnInit(): void {
    this.cargarAntiguedad();
  }

  cargarAntiguedad(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.facturacionApi
      .obtenerAntiguedadSaldos(this.fechaCorte())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.reporte.set(res);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudo consultar la antigüedad de cuentas por cobrar.')
          );
        },
      });
  }

  ejecutarMarcadoVencidas(): void {
    this.mensajeError.set('');
    this.facturacionApi
      .marcarFacturasVencidas(this.fechaCorte())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.mensajeExito.set(
            `Corte aplicado: ${res.facturasVencidasActualizadas} comprobantes marcados como VENCIDA.`
          );
          this.cargarAntiguedad();
        },
        error: (err) =>
          this.mensajeError.set(
            extraerMensajeError(err, 'No se pudieron actualizar las facturas vencidas.')
          ),
      });
  }

  varianteTramo(item: ItemAntiguedadItem): 'exito' | 'info' | 'alerta' | 'error' {
    switch (item.tramo) {
      case '0-30':
        return 'exito';
      case '31-60':
        return 'info';
      case '61-90':
        return 'alerta';
      default:
        return 'error';
    }
  }
}
