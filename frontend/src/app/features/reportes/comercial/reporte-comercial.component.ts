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
import { DashboardComercialResponse } from '../../../core/models/automatizacion-reporte.models';
import { ReporteApiService } from '../../../core/services/reporte-api.service';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

type DimensionVenta = 'PERIODO' | 'VENDEDOR' | 'PRODUCTO' | 'CATEGORIA' | 'FUENTE';

@Component({
  selector: 'app-reporte-comercial',
  imports: [FormsModule, DecimalPipe, KpiCardComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-rep">
      <div class="barra-filtros panel-superficie">
        <div class="campo-form">
          <label for="com-desde">Desde</label>
          <input id="com-desde" type="date" class="control-input" [ngModel]="desde()" (ngModelChange)="desde.set($event)" />
        </div>
        <div class="campo-form">
          <label for="com-hasta">Hasta</label>
          <input id="com-hasta" type="date" class="control-input" [ngModel]="hasta()" (ngModelChange)="hasta.set($event)" />
        </div>
        <div class="campo-form campo-flex">
          <label for="com-buscar">Filtrar tablas comerciales</label>
          <input
            id="com-buscar"
            type="search"
            class="control-input"
            placeholder="Filtrar por etapa, motivo, vendedor, SKU, categoría o fuente..."
            [ngModel]="filtroTexto()"
            (ngModelChange)="filtroTexto.set($event)"
          />
        </div>
        <button type="button" class="btn btn-secundario btn-sm" (click)="cargarDashboard()">
          Actualizar SQL
        </button>
        @if (puedeExportar()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="exportarCsv()">
            Exportar CSV Comercial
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
            etiqueta="Conversión Lead → Cliente"
            [valor]="(d.kpis.tasaConversionLeadClientePct | number:'1.2-2') + '%'"
            [detalle]="d.kpis.leadsConvertidos + ' convertidos de ' + d.kpis.totalLeads + ' leads'"
          />
          <app-kpi-card
            etiqueta="Win Rate Comercial"
            [valor]="(d.kpis.winRatePct | number:'1.2-2') + '%'"
            [detalle]="d.kpis.oportunidadesGanadas + ' ganadas · ' + d.kpis.oportunidadesPerdidas + ' perdidas'"
          />
          <app-kpi-card
            etiqueta="Ciclo de Venta Promedio"
            [valor]="(d.kpis.cicloVentaPromedioDias | number:'1.1-2') + ' días'"
            detalle="Creación a cierre real en oportunidades GANADAS"
          />
          <app-kpi-card
            etiqueta="Ventas Confirmadas"
            [valor]="'PEN ' + (d.kpis.ventasConfirmadasTotal | number:'1.2-2')"
            detalle="Pedidos confirmados, entregados y facturados"
          />
          <app-kpi-card
            etiqueta="Forecast Ponderado"
            [valor]="'PEN ' + (d.kpis.forecastPonderadoTotal | number:'1.2-2')"
            detalle="Monto × probabilidad en oportunidades ABIERTAS"
          />
        </div>

        <div class="grilla-dos-paneles">
          <section class="panel-superficie bloque-tabla">
            <h2 class="titulo-sec">Embudo por Etapa y Pronóstico</h2>
            <div class="tabla-contenedor">
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Etapa</th>
                    <th>Prob.</th>
                    <th>Oportunidades</th>
                    <th>Monto</th>
                    <th>Forecast</th>
                  </tr>
                </thead>
                <tbody>
                  @for (e of embudoFiltrado(); track e.etapaId) {
                    <tr>
                      <td>{{ e.orden }}</td>
                      <td><strong>{{ e.etapaNombre }}</strong></td>
                      <td>{{ e.probabilidadPct | number:'1.0-0' }}%</td>
                      <td>{{ e.cantidadOportunidades }}</td>
                      <td>PEN {{ e.montoTotal | number:'1.2-2' }}</td>
                      <td><strong>PEN {{ e.forecastPonderado | number:'1.2-2' }}</strong></td>
                    </tr>
                  } @empty {
                    <tr><td colspan="6" class="estado-vacio">Sin etapas coincidentes.</td></tr>
                  }
                </tbody>
              </table>
            </div>
          </section>

          <section class="panel-superficie bloque-tabla">
            <h2 class="titulo-sec">Motivos de Pérdida</h2>
            <div class="tabla-contenedor">
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>Código</th>
                    <th>Motivo</th>
                    <th>Casos</th>
                    <th>Monto perdido</th>
                  </tr>
                </thead>
                <tbody>
                  @for (m of motivosFiltrados(); track m.codigo) {
                    <tr>
                      <td><code>{{ m.codigo }}</code></td>
                      <td>{{ m.motivo }}</td>
                      <td>{{ m.cantidad }}</td>
                      <td><strong>PEN {{ m.montoPerdido | number:'1.2-2' }}</strong></td>
                    </tr>
                  } @empty {
                    <tr><td colspan="4" class="estado-vacio">Sin oportunidades perdidas en el rango.</td></tr>
                  }
                </tbody>
              </table>
            </div>
          </section>
        </div>

        <section class="panel-superficie bloque-tabla">
          <header class="cab-desglose">
            <h2 class="titulo-sec">Desglose SQL de Ventas</h2>
            <div class="tabs-dimension" role="tablist" aria-label="Dimensiones de ventas">
              <button type="button" class="btn btn-sm" [class.btn-primario]="dimension() === 'PERIODO'" [class.btn-secundario]="dimension() !== 'PERIODO'" (click)="dimension.set('PERIODO')">Por Periodo</button>
              <button type="button" class="btn btn-sm" [class.btn-primario]="dimension() === 'VENDEDOR'" [class.btn-secundario]="dimension() !== 'VENDEDOR'" (click)="dimension.set('VENDEDOR')">Por Vendedor</button>
              <button type="button" class="btn btn-sm" [class.btn-primario]="dimension() === 'PRODUCTO'" [class.btn-secundario]="dimension() !== 'PRODUCTO'" (click)="dimension.set('PRODUCTO')">Por Producto</button>
              <button type="button" class="btn btn-sm" [class.btn-primario]="dimension() === 'CATEGORIA'" [class.btn-secundario]="dimension() !== 'CATEGORIA'" (click)="dimension.set('CATEGORIA')">Por Categoría</button>
              <button type="button" class="btn btn-sm" [class.btn-primario]="dimension() === 'FUENTE'" [class.btn-secundario]="dimension() !== 'FUENTE'" (click)="dimension.set('FUENTE')">Por Fuente</button>
            </div>
          </header>

          <div class="tabla-contenedor">
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th>Dimensión</th>
                  <th>Volumen / Pedidos</th>
                  <th>Monto Total (PEN)</th>
                </tr>
              </thead>
              <tbody>
                @for (fila of filasDesgloseVentas(); track fila.clave) {
                  <tr>
                    <td><strong>{{ fila.etiqueta }}</strong></td>
                    <td>{{ fila.volumen }}</td>
                    <td><strong>PEN {{ fila.monto | number:'1.2-2' }}</strong></td>
                  </tr>
                } @empty {
                  <tr><td colspan="3" class="estado-vacio">Sin ventas registradas para esta dimensión.</td></tr>
                }
              </tbody>
            </table>
          </div>
        </section>
      } @else if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Ejecutando agregaciones SQL comerciales...</div>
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
    .cab-desglose { display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-2); }
    .tabs-dimension { display: flex; flex-wrap: wrap; gap: var(--esp-1); }
  `,
})
export class ReporteComercialComponent implements OnInit {
  private readonly reporteApi = inject(ReporteApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly puedeExportar = computed(() => this.authService.tienePermiso('REPORTE:EXPORTAR'));

  readonly desde = signal(new Date(Date.now() - 180 * 86_400_000).toISOString().slice(0, 10));
  readonly hasta = signal(new Date().toISOString().slice(0, 10));
  readonly filtroTexto = signal('');
  readonly dimension = signal<DimensionVenta>('PRODUCTO');

  readonly datos = signal<DashboardComercialResponse | null>(null);
  readonly cargando = signal(false);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');

  readonly embudoFiltrado = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    return q
      ? d.embudoPorEtapa.filter((e) => e.etapaNombre.toLowerCase().includes(q))
      : d.embudoPorEtapa;
  });

  readonly motivosFiltrados = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    return q
      ? d.motivosPerdida.filter((m) => `${m.codigo} ${m.motivo}`.toLowerCase().includes(q))
      : d.motivosPerdida;
  });

  readonly filasDesgloseVentas = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    let base: { clave: string; etiqueta: string; volumen: string; monto: number }[] = [];

    switch (this.dimension()) {
      case 'PERIODO':
        base = d.ventasPorPeriodo.map((p) => ({
          clave: p.periodo,
          etiqueta: p.periodo,
          volumen: `${p.cantidadPedidos} pedidos`,
          monto: p.montoTotal,
        }));
        break;
      case 'VENDEDOR':
        base = d.ventasPorVendedor.map((v) => ({
          clave: `v-${v.vendedorId}`,
          etiqueta: v.vendedorNombre,
          volumen: `${v.cantidadPedidos} pedidos`,
          monto: v.montoTotal,
        }));
        break;
      case 'PRODUCTO':
        base = d.ventasPorProducto.map((pr) => ({
          clave: pr.sku,
          etiqueta: `${pr.sku} — ${pr.productoNombre}`,
          volumen: `${pr.cantidadVendida} uds`,
          monto: pr.montoTotal,
        }));
        break;
      case 'CATEGORIA':
        base = d.ventasPorCategoria.map((c) => ({
          clave: `cat-${c.categoriaId}`,
          etiqueta: c.categoriaNombre,
          volumen: `${c.cantidadVendida} uds`,
          monto: c.montoTotal,
        }));
        break;
      case 'FUENTE':
        base = d.ventasPorFuente.map((f) => ({
          clave: f.fuente,
          etiqueta: f.fuente,
          volumen: `${f.cantidadPedidos} pedidos`,
          monto: f.montoTotal,
        }));
        break;
    }

    return q ? base.filter((f) => f.etiqueta.toLowerCase().includes(q)) : base;
  });

  ngOnInit(): void {
    this.cargarDashboard();
  }

  cargarDashboard(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.reporteApi
      .obtenerDashboardComercial(this.desde(), this.hasta())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.datos.set(res);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo cargar el dashboard comercial.'));
        },
      });
  }

  exportarCsv(): void {
    this.mensajeError.set('');
    this.reporteApi
      .exportarCsv('COMERCIAL', this.desde(), this.hasta())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (csv) => {
          this.reporteApi.descargarArchivoCsv('reporte-comercial.csv', csv);
          this.mensajeExito.set('Reporte CSV comercial generado correctamente.');
        },
        error: (err) =>
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo exportar el CSV comercial.')),
      });
  }
}
