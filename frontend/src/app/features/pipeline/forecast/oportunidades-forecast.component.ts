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
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import { descargarBlobCsv } from '../../../core/models/crm.models';
import {
  ESTADOS_OPORTUNIDAD,
  EstadoOportunidad,
  FiltroOportunidadRequest,
  ForecastPipelineResponse,
  OportunidadItem,
  PipelineItem,
  varianteEstadoOportunidad,
} from '../../../core/models/pipeline-tarea.models';
import { PipelineApiService } from '../../../core/services/pipeline-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

@Component({
  selector: 'app-oportunidades-forecast',
  imports: [FormsModule, DecimalPipe, BadgeEstadoComponent, DataTableComponent, KpiCardComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-forecast">
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (forecast(); as fc) {
        <div class="grilla-kpis">
          <app-kpi-card
            etiqueta="Pronóstico ponderado"
            [valor]="'PEN ' + (fc.forecastPonderadoTotal | number:'1.2-2')"
            [detalle]="'Sobre ' + fc.totalAbiertas + ' oportunidades abiertas'"
          />
          <app-kpi-card
            etiqueta="Monto bruto abierto"
            [valor]="'PEN ' + (fc.montoTotalAbierto | number:'1.2-2')"
            [detalle]="fc.pipelineNombre"
          />
          <app-kpi-card
            etiqueta="Monto ganado"
            [valor]="'PEN ' + (fc.montoGanadoTotal | number:'1.2-2')"
            [detalle]="'Ganadas: ' + fc.totalGanadas + ' · Perdidas: ' + fc.totalPerdidas"
          />
          <app-kpi-card
            etiqueta="Tasa de cierre"
            [valor]="(fc.tasaConversionPorcentaje | number:'1.1-2') + '%'"
            detalle="Ganadas / (Ganadas + Perdidas)"
          />
        </div>

        <div class="grilla-tablas-fc">
          <section class="panel-superficie tabla-contenedor">
            <h3 class="titulo-sec">Pronóstico por etapa</h3>
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th>Etapa</th>
                  <th>Prob.</th>
                  <th>Cant.</th>
                  <th>Bruto</th>
                  <th>Ponderado</th>
                </tr>
              </thead>
              <tbody>
                @for (e of fc.porEtapa; track e.etapaId) {
                  <tr>
                    <td><strong>{{ e.etapaNombre }}</strong></td>
                    <td>{{ e.probabilidad }}%</td>
                    <td>{{ e.cantidad }}</td>
                    <td>PEN {{ e.montoTotal | number:'1.2-2' }}</td>
                    <td><strong>PEN {{ e.montoPonderado | number:'1.2-2' }}</strong></td>
                  </tr>
                }
              </tbody>
            </table>
          </section>

          <section class="panel-superficie tabla-contenedor">
            <h3 class="titulo-sec">Pronóstico por propietario</h3>
            <table class="tabla-datos">
              <thead>
                <tr>
                  <th>Propietario</th>
                  <th>Abiertas</th>
                  <th>Forecast pond.</th>
                  <th>Ganado</th>
                </tr>
              </thead>
              <tbody>
                @for (p of fc.porPropietario; track p.propietarioNombre) {
                  <tr>
                    <td><strong>{{ p.propietarioNombre }}</strong></td>
                    <td>{{ p.cantidadAbiertas }}</td>
                    <td><strong>PEN {{ p.forecastPonderado | number:'1.2-2' }}</strong></td>
                    <td>PEN {{ p.montoGanado | number:'1.2-2' }} ({{ p.cantidadGanadas }})</td>
                  </tr>
                }
              </tbody>
            </table>
          </section>
        </div>
      }

      <div class="barra-filtros panel-superficie">
        <div class="campo-formulario filtro-q">
          <label for="fc-q">Buscar oportunidad</label>
          <input id="fc-q" class="control-input" [(ngModel)]="filtroQ" placeholder="Nombre de oportunidad..." (keyup.enter)="aplicarFiltros()" />
        </div>

        <div class="campo-formulario">
          <label for="fc-pip">Pipeline</label>
          <select id="fc-pip" class="control-input" [(ngModel)]="filtroPipelineId" (change)="alCambiarPipeline()">
            <option [ngValue]="null">Todos</option>
            @for (p of pipelines(); track p.id) {
              <option [ngValue]="p.id">{{ p.nombre }}</option>
            }
          </select>
        </div>

        <div class="campo-formulario">
          <label for="fc-est">Estado</label>
          <select id="fc-est" class="control-input" [(ngModel)]="filtroEstado" (change)="aplicarFiltros()">
            <option value="">Todos</option>
            @for (e of estadosOp; track e) {
              <option [value]="e">{{ e }}</option>
            }
          </select>
        </div>

        <div class="campo-formulario filtro-num">
          <label for="fc-min">Monto mín.</label>
          <input id="fc-min" type="number" min="0" class="control-input" [(ngModel)]="filtroMontoMin" />
        </div>

        <div class="acciones-barra">
          <button type="button" class="btn btn-secundario btn-sm" (click)="aplicarFiltros()">Filtrar</button>
          <button type="button" class="btn btn-secundario btn-sm" (click)="limpiarFiltros()">Limpiar</button>
          @if (puedeExportar()) {
            <button type="button" class="btn btn-primario btn-sm" (click)="exportarCsv()">Exportar CSV</button>
          }
        </div>
      </div>

      <app-data-table
        ariaLabel="Lista filtrable de oportunidades"
        etiquetaEntidad="oportunidades"
        [cargando]="cargandoLista()"
        [error]="errorTabla()"
        [vacio]="oportunidades().length === 0"
        [pagina]="pagina()"
        (cambioPagina)="irAPagina($event)"
        (cambioTamano)="cambiarTamano($event)"
        (reintentar)="cargarLista()"
      >
        <table class="tabla-datos">
          <thead>
            <tr>
              <th>Oportunidad</th>
              <th>Etapa</th>
              <th>Estado</th>
              <th>Monto</th>
              <th>Ponderado</th>
              <th>Cierre esp.</th>
              <th>Propietario</th>
            </tr>
          </thead>
          <tbody>
            @for (op of oportunidades(); track op.id) {
              <tr>
                <td>
                  <strong>{{ op.nombre }}</strong>
                  <div class="dato-sec">{{ op.empresaRazonSocial || op.contactoNombre || op.pipelineNombre }}</div>
                </td>
                <td>{{ op.etapaNombre }} ({{ op.probabilidad }}%)</td>
                <td><app-badge-estado [texto]="op.estado" [variante]="varianteEstado(op.estado)" /></td>
                <td>{{ op.moneda }} {{ op.monto | number:'1.2-2' }}</td>
                <td><strong>{{ op.moneda }} {{ op.montoPonderado | number:'1.2-2' }}</strong></td>
                <td>{{ op.fechaCierreEsp || '—' }}</td>
                <td>{{ op.propietarioNombre || 'Sin asignar' }}</td>
              </tr>
            }
          </tbody>
        </table>
      </app-data-table>
    </div>
  `,
  styles: `
    .vista-forecast { display: flex; flex-direction: column; gap: var(--esp-4); }
    .grilla-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
    .grilla-tablas-fc { display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: var(--esp-4); }
    .titulo-sec { margin: 0; padding: var(--esp-3) var(--esp-4); font-size: var(--fs-md); border-block-end: 1px solid var(--color-borde); }
    .filtro-q { flex: 1 1 220px; }
    .filtro-num { max-inline-size: 130px; }
    .acciones-barra { display: flex; flex-wrap: wrap; gap: var(--esp-2); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); }
  `,
})
export class OportunidadesForecastComponent implements OnInit {
  private readonly pipelineApi = inject(PipelineApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly estadosOp = ESTADOS_OPORTUNIDAD;
  readonly varianteEstado = varianteEstadoOportunidad;
  readonly puedeExportar = computed(() => this.authService.tienePermiso('PIPELINE:EXPORTAR'));

  readonly pipelines = signal<readonly PipelineItem[]>([]);
  readonly forecast = signal<ForecastPipelineResponse | null>(null);
  readonly pagina = signal<PageResponse<OportunidadItem> | null>(null);
  readonly oportunidades = computed(() => this.pagina()?.content ?? []);
  readonly paginaActual = signal(0);
  readonly tamanoPagina = signal(20);
  readonly cargandoLista = signal(false);
  readonly errorTabla = signal('');
  readonly mensajeError = signal('');

  filtroQ = '';
  filtroPipelineId: number | null = null;
  filtroEstado: EstadoOportunidad | '' = '';
  filtroMontoMin: number | null = null;

  ngOnInit(): void {
    this.pipelineApi
      .listarPipelines()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.pipelines.set(lista),
        error: () => this.pipelines.set([]),
      });
    this.cargarForecast();
    this.cargarLista();
  }

  alCambiarPipeline(): void {
    this.cargarForecast();
    this.aplicarFiltros();
  }

  cargarForecast(): void {
    this.pipelineApi
      .obtenerForecast(this.filtroPipelineId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (fc) => this.forecast.set(fc),
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo cargar el forecast.')),
      });
  }

  private construirFiltro(): FiltroOportunidadRequest {
    return {
      q: this.filtroQ.trim() || null,
      pipelineId: this.filtroPipelineId,
      estado: this.filtroEstado || null,
      montoMin: this.filtroMontoMin !== null && String(this.filtroMontoMin) !== '' ? Number(this.filtroMontoMin) : null,
      archivado: false,
      page: this.paginaActual(),
      size: this.tamanoPagina(),
      sort: 'monto,desc',
    };
  }

  cargarLista(): void {
    this.cargandoLista.set(true);
    this.errorTabla.set('');
    this.pipelineApi
      .buscarOportunidades(this.construirFiltro())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.pagina.set(res);
          this.cargandoLista.set(false);
        },
        error: (err) => {
          this.errorTabla.set(extraerMensajeError(err, 'No se pudo cargar la lista de oportunidades.'));
          this.cargandoLista.set(false);
        },
      });
  }

  aplicarFiltros(): void {
    this.paginaActual.set(0);
    this.cargarLista();
  }

  limpiarFiltros(): void {
    this.filtroQ = '';
    this.filtroPipelineId = null;
    this.filtroEstado = '';
    this.filtroMontoMin = null;
    this.paginaActual.set(0);
    this.cargarForecast();
    this.cargarLista();
  }

  irAPagina(p: number): void {
    this.paginaActual.set(p);
    this.cargarLista();
  }

  cambiarTamano(s: number): void {
    this.tamanoPagina.set(s);
    this.paginaActual.set(0);
    this.cargarLista();
  }

  exportarCsv(): void {
    this.pipelineApi
      .exportarCsv(this.construirFiltro())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (blob) => descargarBlobCsv(blob, 'oportunidades-yarinal.csv'),
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo exportar CSV.')),
      });
  }
}
