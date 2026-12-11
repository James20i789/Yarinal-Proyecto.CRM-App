import { DatePipe, DecimalPipe } from '@angular/common';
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
import { PageResponse, extraerMensajeError } from '../../../core/models/api.models';
import {
  AlertaReabastecimientoItem,
  ConciliacionKardexResponse,
  MovimientoStockItem,
  varianteMovimientoStock,
} from '../../../core/models/catalogo-inventario.models';
import { InventarioApiService } from '../../../core/services/inventario-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';

@Component({
  selector: 'app-kardex-alertas',
  imports: [FormsModule, DatePipe, DecimalPipe, BadgeEstadoComponent, DataTableComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-kardex">
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <!-- Alertas de Stock Bajo / Reabastecimiento -->
      <section class="panel-superficie bloque-panel">
        <div class="cabecera-bloque">
          <h3>Alertas de Reabastecimiento y Stock Mínimo</h3>
          <label class="check-linea">
            <input type="checkbox" [(ngModel)]="soloBajoStock" (change)="cargarAlertas()" />
            <span>Mostrar solo stock bajo</span>
          </label>
        </div>

        @if (alertas().length === 0) {
          <p class="dato-sec">Sin alertas activas para el filtro seleccionado.</p>
        } @else {
          <table class="tabla-datos">
            <thead>
              <tr>
                <th>SKU / Variante</th>
                <th>Almacén</th>
                <th>Disponible</th>
                <th>Mínimo / Máximo</th>
                <th>Reorden</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              @for (a of alertas(); track a.reglaId) {
                <tr>
                  <td><code>{{ a.sku }}</code> — {{ a.varianteNombre }}</td>
                  <td>{{ a.almacenNombre }}</td>
                  <td><strong>{{ a.stockDisponible | number:'1.0-4' }}</strong></td>
                  <td>{{ a.stockMinimo | number:'1.0-2' }} / {{ a.stockMaximo | number:'1.0-2' }}</td>
                  <td>{{ a.cantidadReorden | number:'1.0-2' }}</td>
                  <td>
                    <app-badge-estado
                      [texto]="a.alertaStockBajo ? 'STOCK BAJO' : 'OK'"
                      [variante]="a.alertaStockBajo ? 'error' : 'exito'"
                    />
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </section>

      <!-- Filtro de Kardex y Conciliacion -->
      <div class="barra-filtros panel-superficie">
        <div class="campo-formulario">
          <label for="kar-var">ID Variante (para filtrar kardex o conciliar)</label>
          <input id="kar-var" type="number" min="1" class="control-input" [(ngModel)]="filtroVarianteId" placeholder="Todas las variantes" />
        </div>
        <div class="acciones-barra">
          <button type="button" class="btn btn-secundario btn-sm" (click)="aplicarFiltroKardex()">Consultar Kardex</button>
          <button type="button" class="btn btn-primario btn-sm" [disabled]="!filtroVarianteId" (click)="verificarConciliacion()">
            Verificar conciliación exacta
          </button>
        </div>
      </div>

      @if (conciliacion(); as c) {
        <div class="alerta-banner" [class.alerta-exito]="c.conciliado" [class.alerta-error]="!c.conciliado" role="status">
          <strong>Conciliación SKU {{ c.sku }}:</strong>
          Suma algebraica de movimientos = <code>{{ c.sumaMovimientos | number:'1.4-4' }}</code> ·
          Existencia física total = <code>{{ c.existenciaFisicaTotal | number:'1.4-4' }}</code> ·
          <strong>{{ c.conciliado ? 'CONCILIADO (100% EXACTO)' : 'DESCUADRE DETECTADO' }}</strong>
        </div>
      }

      <app-data-table
        ariaLabel="Kardex inmutable de movimientos de stock"
        etiquetaEntidad="movimientos"
        [cargando]="cargandoKardex()"
        [error]="errorTabla()"
        [vacio]="movimientos().length === 0"
        [pagina]="pagina()"
        (cambioPagina)="irAPagina($event)"
        (cambioTamano)="cambiarTamano($event)"
        (reintentar)="cargarKardex()"
      >
        <table class="tabla-datos">
          <thead>
            <tr>
              <th>Fecha (UTC)</th>
              <th>Tipo</th>
              <th>SKU</th>
              <th>Origen → Destino</th>
              <th>Cantidad</th>
              <th>Costo Unit.</th>
              <th>Saldo</th>
              <th>Motivo / Usuario</th>
            </tr>
          </thead>
          <tbody>
            @for (m of movimientos(); track m.id) {
              <tr>
                <td>{{ m.fecha | date:'yyyy-MM-dd HH:mm:ss' }}</td>
                <td><app-badge-estado [texto]="m.tipo" [variante]="varianteMov(m.tipo)" /></td>
                <td><code>{{ m.sku }}</code></td>
                <td>{{ m.ubicacionOrigenCodigo || '—' }} → {{ m.ubicacionDestinoCodigo || '—' }}</td>
                <td><strong>{{ m.cantidad | number:'1.0-4' }}</strong></td>
                <td>PEN {{ m.costoUnitario | number:'1.4-4' }}</td>
                <td>{{ m.saldoResultante | number:'1.0-4' }}</td>
                <td>
                  <div>{{ m.motivo }}</div>
                  <div class="dato-sec">{{ m.username || 'sistema' }}</div>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </app-data-table>
    </div>
  `,
  styles: `
    .vista-kardex { display: flex; flex-direction: column; gap: var(--esp-4); }
    .bloque-panel { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .cabecera-bloque { display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-2); }
    .cabecera-bloque h3 { margin: 0; font-size: var(--fs-md); }
    .acciones-barra { display: flex; flex-wrap: wrap; gap: var(--esp-2); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); }
  `,
})
export class KardexAlertasComponent implements OnInit {
  private readonly invApi = inject(InventarioApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly varianteMov = varianteMovimientoStock;

  readonly alertas = signal<readonly AlertaReabastecimientoItem[]>([]);
  readonly conciliacion = signal<ConciliacionKardexResponse | null>(null);
  readonly pagina = signal<PageResponse<MovimientoStockItem> | null>(null);
  readonly movimientos = computed(() => this.pagina()?.content ?? []);
  readonly paginaActual = signal(0);
  readonly tamanoPagina = signal(20);
  readonly cargandoKardex = signal(false);
  readonly errorTabla = signal('');
  readonly mensajeError = signal('');

  soloBajoStock = false;
  filtroVarianteId: number | null = null;

  ngOnInit(): void {
    this.cargarAlertas();
    this.cargarKardex();
  }

  cargarAlertas(): void {
    this.invApi
      .listarReabastecimiento(this.soloBajoStock)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => this.alertas.set(lista),
        error: () => this.alertas.set([]),
      });
  }

  cargarKardex(): void {
    this.cargandoKardex.set(true);
    this.errorTabla.set('');
    this.invApi
      .consultarKardex(this.filtroVarianteId, this.paginaActual(), this.tamanoPagina())
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.pagina.set(res);
          this.cargandoKardex.set(false);
        },
        error: (err) => {
          this.errorTabla.set(extraerMensajeError(err, 'No se pudo cargar el kardex.'));
          this.cargandoKardex.set(false);
        },
      });
  }

  aplicarFiltroKardex(): void {
    this.paginaActual.set(0);
    this.conciliacion.set(null);
    this.cargarKardex();
  }

  verificarConciliacion(): void {
    if (!this.filtroVarianteId) return;
    this.mensajeError.set('');
    this.invApi
      .conciliarKardex(Number(this.filtroVarianteId))
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => this.conciliacion.set(res),
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo conciliar el kardex.')),
      });
  }

  irAPagina(p: number): void {
    this.paginaActual.set(p);
    this.cargarKardex();
  }

  cambiarTamano(s: number): void {
    this.tamanoPagina.set(s);
    this.paginaActual.set(0);
    this.cargarKardex();
  }
}
