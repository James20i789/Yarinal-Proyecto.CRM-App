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
import { DashboardCobranzaResponse } from '../../../core/models/automatizacion-reporte.models';
import { ReporteApiService } from '../../../core/services/reporte-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

@Component({
  selector: 'app-reporte-cobranza',
  imports: [FormsModule, DecimalPipe, KpiCardComponent, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-rep">
      <div class="barra-filtros panel-superficie">
        <div class="campo-form">
          <label for="cob-desde">Desde</label>
          <input id="cob-desde" type="date" class="control-input" [ngModel]="desde()" (ngModelChange)="desde.set($event)" />
        </div>
        <div class="campo-form">
          <label for="cob-hasta">Hasta</label>
          <input id="cob-hasta" type="date" class="control-input" [ngModel]="hasta()" (ngModelChange)="hasta.set($event)" />
        </div>
        <div class="campo-form">
          <label for="cob-corte">Corte Aging</label>
          <input id="cob-corte" type="date" class="control-input" [ngModel]="fechaCorte()" (ngModelChange)="fechaCorte.set($event)" />
        </div>
        <div class="campo-form campo-flex">
          <label for="cob-buscar">Filtrar por método o vendedor</label>
          <input
            id="cob-buscar"
            type="search"
            class="control-input"
            placeholder="EFECTIVO, TARJETA, vendedor..."
            [ngModel]="filtroTexto()"
            (ngModelChange)="filtroTexto.set($event)"
          />
        </div>
        <button type="button" class="btn btn-secundario btn-sm" (click)="cargarDashboard()">
          Actualizar SQL
        </button>
        @if (puedeExportar()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="exportarCsv()">
            Exportar CSV Cobranza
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
            etiqueta="Total Cuentas por Cobrar"
            [valor]="'PEN ' + (d.kpis.totalPorCobrar | number:'1.2-2')"
            [detalle]="'Corte ' + d.kpis.fechaCorte"
          />
          <app-kpi-card
            etiqueta="Tramo 0 – 30 días"
            [valor]="'PEN ' + (d.kpis.tramo0a30 | number:'1.2-2')"
            detalle="Vigente / mora temprana"
          />
          <app-kpi-card
            etiqueta="Tramo 31 – 60 días"
            [valor]="'PEN ' + (d.kpis.tramo31a60 | number:'1.2-2')"
            detalle="Seguimiento preventivo"
          />
          <app-kpi-card
            etiqueta="Tramo 61 – 90 días"
            [valor]="'PEN ' + (d.kpis.tramo61a90 | number:'1.2-2')"
            detalle="Cobranza prioritaria"
          />
          <app-kpi-card
            etiqueta="Tramo +90 días"
            [valor]="'PEN ' + (d.kpis.tramoMas90 | number:'1.2-2')"
            detalle="Cartera vencida crítica"
          />
          <app-kpi-card
            etiqueta="Total Cobrado (Periodo)"
            [valor]="'PEN ' + (d.kpis.totalCobradoPeriodo | number:'1.2-2')"
            detalle="Pagos activos no revertidos"
          />
        </div>

        <div class="grilla-dos-paneles">
          <section class="panel-superficie bloque-tabla">
            <h2 class="titulo-sec">Cobros por Método de Pago</h2>
            <div class="tabla-contenedor">
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>Método de pago</th>
                    <th>Pagos registrados</th>
                    <th>Monto recibido</th>
                  </tr>
                </thead>
                <tbody>
                  @for (m of metodosFiltrados(); track m.metodoPago) {
                    <tr>
                      <td><app-badge-estado [texto]="m.metodoPago" variante="exito" /></td>
                      <td>{{ m.cantidadPagos }}</td>
                      <td><strong>PEN {{ m.montoRecibidoTotal | number:'1.2-2' }}</strong></td>
                    </tr>
                  } @empty {
                    <tr><td colspan="3" class="estado-vacio">Sin cobros registrados en el periodo.</td></tr>
                  }
                </tbody>
              </table>
            </div>
          </section>

          <section class="panel-superficie bloque-tabla">
            <h2 class="titulo-sec">Actividad Comercial por Usuario / Vendedor</h2>
            <div class="tabla-contenedor">
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>Usuario</th>
                    <th>Actividades timeline</th>
                    <th>Tareas completadas</th>
                    <th>Tareas pendientes</th>
                  </tr>
                </thead>
                <tbody>
                  @for (a of actividadFiltrada(); track a.usuarioId) {
                    <tr>
                      <td><strong>{{ a.nombreCompleto }}</strong> (<code>{{ a.username }}</code>)</td>
                      <td>{{ a.actividadesRegistradas }}</td>
                      <td>{{ a.tareasCompletadas }}</td>
                      <td>{{ a.tareasPendientes }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </section>
        </div>
      } @else if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Ejecutando agregaciones SQL de cobranza...</div>
      }
    </div>
  `,
  styles: `
    .vista-rep { display: flex; flex-direction: column; gap: var(--esp-4); }
    .campo-flex { flex: 1 1 220px; }
    .grilla-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: var(--esp-3); }
    .grilla-dos-paneles { display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: var(--esp-4); }
    .bloque-tabla { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .titulo-sec { margin: 0; font-size: var(--fs-base); }
  `,
})
export class ReporteCobranzaComponent implements OnInit {
  private readonly reporteApi = inject(ReporteApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly puedeExportar = computed(() => this.authService.tienePermiso('REPORTE:EXPORTAR'));

  readonly desde = signal(new Date(Date.now() - 180 * 86_400_000).toISOString().slice(0, 10));
  readonly hasta = signal(new Date().toISOString().slice(0, 10));
  readonly fechaCorte = signal(new Date().toISOString().slice(0, 10));
  readonly filtroTexto = signal('');

  readonly datos = signal<DashboardCobranzaResponse | null>(null);
  readonly cargando = signal(false);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');

  readonly metodosFiltrados = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    return q
      ? d.cobrosPorMetodoPago.filter((m) => m.metodoPago.toLowerCase().includes(q))
      : d.cobrosPorMetodoPago;
  });

  readonly actividadFiltrada = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const q = this.filtroTexto().trim().toLowerCase();
    return q
      ? d.actividadPorVendedor.filter((a) =>
          `${a.username} ${a.nombreCompleto}`.toLowerCase().includes(q)
        )
      : d.actividadPorVendedor;
  });

  ngOnInit(): void {
    this.cargarDashboard();
  }

  cargarDashboard(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.reporteApi
      .obtenerDashboardCobranza(this.desde(), this.hasta(), this.fechaCorte())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.datos.set(res);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo cargar el reporte de cobranza.'));
        },
      });
  }

  exportarCsv(): void {
    this.mensajeError.set('');
    this.reporteApi
      .exportarCsv('COBRANZA', this.desde(), this.hasta(), this.fechaCorte())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (csv) => {
          this.reporteApi.descargarArchivoCsv('reporte-cobranza.csv', csv);
          this.mensajeExito.set('Reporte CSV de cobranza generado correctamente.');
        },
        error: (err) =>
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo exportar el CSV de cobranza.')),
      });
  }
}
