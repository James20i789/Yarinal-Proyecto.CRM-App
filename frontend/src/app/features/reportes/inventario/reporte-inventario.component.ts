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
import { DashboardInventarioResponse } from '../../../core/models/automatizacion-reporte.models';
import { ReporteApiService } from '../../../core/services/reporte-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

@Component({
  selector: 'app-reporte-inventario',
  imports: [FormsModule, DecimalPipe, KpiCardComponent, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-rep">
      <div class="barra-filtros panel-superficie">
        <div class="campo-form">
          <label for="inv-desde">Desde</label>
          <input id="inv-desde" type="date" class="control-input" [ngModel]="desde()" (ngModelChange)="desde.set($event)" />
        </div>
        <div class="campo-form">
          <label for="inv-hasta">Hasta</label>
          <input id="inv-hasta" type="date" class="control-input" [ngModel]="hasta()" (ngModelChange)="hasta.set($event)" />
        </div>
        <div class="campo-form campo-flex">
          <label for="inv-buscar">Filtrar por SKU, producto o almacén</label>
          <input
            id="inv-buscar"
            type="search"
            class="control-input"
            placeholder="SKU, variante o almacén..."
            [ngModel]="filtroTexto()"
            (ngModelChange)="filtroTexto.set($event)"
          />
        </div>
        <button type="button" class="btn btn-secundario btn-sm" (click)="cargarDashboard()">
          Actualizar SQL
        </button>
        @if (puedeExportar()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="exportarCsv()">
            Exportar CSV Inventario
          </button>
        }
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (datos(); as d) {
        <div class="grilla-kpis">
          <app-kpi-card
            etiqueta="Stock Valorizado Global"
            [valor]="'PEN ' + (d.kpis.stockValorizadoTotal | number:'1.2-2')"
            detalle="Existencia física × costo promedio ponderado"
          />
          <app-kpi-card
            etiqueta="Unidades Físicas Totales"
            [valor]="(d.kpis.totalUnidadesFisicas | number:'1.0-4') + ' uds'"
            detalle="En almacenes activos"
          />
          <app-kpi-card
            etiqueta="Alertas de Stock Bajo"
            [valor]="d.kpis.totalSkusConStockBajo + ' SKUs'"
            detalle="Disponible <= stock mínimo configurado"
          />
          <app-kpi-card
            etiqueta="Productos sin Movimiento"
            [valor]="d.kpis.totalProductosSinMovimiento + ' SKUs'"
            detalle="Cero entradas/salidas en el periodo"
          />
        </div>

        <div class="grilla-dos-paneles">
          <section class="panel-superficie bloque-tabla">
            <h2 class="titulo-sec">Stock Valorizado por Almacén</h2>
            <div class="tabla-contenedor">
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>Código</th>
                    <th>Almacén</th>
                    <th>Físico</th>
                    <th>Disponible</th>
                    <th>Valorizado</th>
                  </tr>
                </thead>
                <tbody>
                  @for (a of almacenesFiltrados(); track a.almacenId) {
                    <tr>
                      <td><code>{{ a.almacenCodigo }}</code></td>
                      <td><strong>{{ a.almacenNombre }}</strong></td>
                      <td>{{ a.unidadesFisicas | number:'1.0-4' }}</td>
                      <td>{{ a.unidadesDisponibles | number:'1.0-4' }}</td>
                      <td><strong>PEN {{ a.valorizadoTotal | number:'1.2-2' }}</strong></td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </section>

          <section class="panel-superficie bloque-tabla">
            <h2 class="titulo-sec">Resumen de Kardex por Tipo de Movimiento</h2>
            <div class="tabla-contenedor">
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>Tipo</th>
                    <th>Movimientos</th>
                    <th>Unidades acumuladas</th>
                  </tr>
                </thead>
                <tbody>
                  @for (k of d.resumenKardexPorTipo; track k.tipoMovimiento) {
                    <tr>
                      <td><app-badge-estado [texto]="k.tipoMovimiento" variante="info" /></td>
                      <td>{{ k.cantidadMovimientos }}</td>
                      <td><strong>{{ k.unidadesTotales | number:'1.0-4' }}</strong></td>
                    </tr>
                  } @empty {
                    <tr><td colspan="3" class="estado-vacio">Sin movimientos en el rango.</td></tr>
                  }
                </tbody>
              </table>
            </div>
          </section>
        </div>

        <div class="grilla-dos-paneles">
          <section class="panel-superficie bloque-tabla">
            <h2 class="titulo-sec">Rotación de Inventario por SKU</h2>
            <div class="tabla-contenedor">
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>SKU / Variante</th>
                    <th>Salidas</th>
                    <th>Stock actual</th>
                    <th>Índice rotación</th>
                  </tr>
                </thead>
                <tbody>
                  @for (r of rotacionFiltrada(); track r.varianteId) {
                    <tr>
                      <td><code>{{ r.sku }}</code> — {{ r.nombreVariante }}</td>
                      <td>{{ r.salidasPeriodo | number:'1.0-4' }}</td>
                      <td>{{ r.stockActual | number:'1.0-4' }}</td>
                      <td><strong>{{ r.indiceRotacion | number:'1.2-4' }}</strong></td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </section>

          <section class="panel-superficie bloque-tabla">
            <h2 class="titulo-sec">Alertas Activas de Stock Bajo y Sin Movimiento</h2>
            <div class="tabla-contenedor">
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>SKU</th>
                    <th>Almacén / Estado</th>
                    <th>Disp. / Stock</th>
                    <th>Mín. / Valorizado</th>
                  </tr>
                </thead>
                <tbody>
                  @for (sb of stockBajoFiltrado(); track sb.sku + sb.almacenNombre) {
                    <tr>
                      <td><code>{{ sb.sku }}</code></td>
                      <td><app-badge-estado [texto]="'STOCK BAJO · ' + sb.almacenNombre" variante="error" /></td>
                      <td>{{ sb.stockDisponible | number:'1.0-4' }}</td>
                      <td>Mín: {{ sb.stockMinimo | number:'1.0-4' }} (Reorden: {{ sb.cantidadReorden | number:'1.0-2' }})</td>
                    </tr>
                  }
                  @for (sm of sinMovimientoFiltrado(); track sm.varianteId) {
                    <tr>
                      <td><code>{{ sm.sku }}</code></td>
                      <td><app-badge-estado texto="SIN MOVIMIENTO" variante="alerta" /></td>
                      <td>{{ sm.stockActual | number:'1.0-4' }}</td>
                      <td>PEN {{ sm.valorizado | number:'1.2-2' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </section>
        </div>
      } @else if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Ejecutando agregaciones SQL de inventario...</div>
      }
    </div>
  `,
  styles: `
    .vista-rep { display: flex; flex-direction: column; gap: var(--esp-4); }
    .campo-flex { flex: 1 1 240px; }
    .grilla-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(215px, 1fr)); gap: var(--esp-3); }
    .grilla-dos-paneles { display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: var(--esp-4); }
    .bloque-tabla { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .titulo-sec { margin: 0; font-size: var(--fs-base); }
  `,
})
export class ReporteInventarioComponent implements OnInit {
  private readonly reporteApi = inject(ReporteApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly puedeExportar = computed(() => this.authService.tienePermiso('REPORTE:EXPORTAR'));

  readonly desde = signal(new Date(Date.now() - 180 * 86_400_000).toISOString().slice(0, 10));
  readonly hasta = signal(new Date().toISOString().slice(0, 10));
  readonly filtroTexto = signal('');

  readonly datos = signal<DashboardInventarioResponse | null>(null);
  readonly cargando = signal(false);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');

  readonly almacenesFiltrados = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    return q
      ? d.stockValorizadoPorAlmacen.filter((a) =>
          `${a.almacenCodigo} ${a.almacenNombre}`.toLowerCase().includes(q)
        )
      : d.stockValorizadoPorAlmacen;
  });

  readonly rotacionFiltrada = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    return q
      ? d.rotacionInventario.filter((r) => `${r.sku} ${r.nombreVariante}`.toLowerCase().includes(q))
      : d.rotacionInventario;
  });

  readonly stockBajoFiltrado = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    return q
      ? d.alertasStockBajo.filter((s) => `${s.sku} ${s.almacenNombre}`.toLowerCase().includes(q))
      : d.alertasStockBajo;
  });

  readonly sinMovimientoFiltrado = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    return q
      ? d.productosSinMovimiento.filter((s) => `${s.sku} ${s.nombreVariante}`.toLowerCase().includes(q))
      : d.productosSinMovimiento;
  });

  ngOnInit(): void {
    this.cargarDashboard();
  }

  cargarDashboard(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.reporteApi
      .obtenerDashboardInventario(this.desde(), this.hasta())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.datos.set(res);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo cargar el reporte de inventario.'));
        },
      });
  }

  exportarCsv(): void {
    this.mensajeError.set('');
    this.reporteApi
      .exportarCsv('INVENTARIO', this.desde(), this.hasta())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (csv) => {
          this.reporteApi.descargarArchivoCsv('reporte-inventario.csv', csv);
          this.mensajeExito.set('Reporte CSV de inventario generado correctamente.');
        },
        error: (err) =>
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo exportar el CSV de inventario.')),
      });
  }
}
