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
  ListaPrecioItem,
  PrecioResueltoResponse,
} from '../../../core/models/catalogo-inventario.models';
import { CatalogoApiService } from '../../../core/services/catalogo-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-listas-precios',
  imports: [FormsModule, DecimalPipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-precios">
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      <!-- Simulador interactivo de precio resuelto -->
      <section class="panel-superficie bloque-sim">
        <h3>Simulador de Precio por Lista y Volumen</h3>
        <div class="barra-sim">
          <div class="campo-formulario">
            <label for="sim-var">ID Variante *</label>
            <input id="sim-var" type="number" min="1" class="control-input" [(ngModel)]="simVarianteId" />
          </div>
          <div class="campo-formulario">
            <label for="sim-lp">Lista de precios</label>
            <select id="sim-lp" class="control-input" [(ngModel)]="simListaId">
              <option [ngValue]="null">Precio base (sin lista)</option>
              @for (lp of listas(); track lp.id) {
                <option [ngValue]="lp.id">{{ lp.codigo }} — {{ lp.nombre }}</option>
              }
            </select>
          </div>
          <div class="campo-formulario">
            <label for="sim-cant">Cantidad *</label>
            <input id="sim-cant" type="number" min="1" step="1" class="control-input" [(ngModel)]="simCantidad" />
          </div>
          <button type="button" class="btn btn-primario" [disabled]="!simVarianteId || simCantidad <= 0" (click)="simularPrecio()">
            Calcular precio
          </button>
        </div>

        @if (precioResuelto(); as pr) {
          <div class="alerta-banner alerta-exito" role="status">
            <strong>SKU {{ pr.sku }}</strong> · Cantidad: {{ pr.cantidad | number:'1.0-4' }} ·
            Precio base: PEN {{ pr.precioBase | number:'1.2-2' }} ·
            Descuento: {{ pr.descuentoAplicadoPorcentaje | number:'1.2-2' }}% ·
            <strong>Unitario final: PEN {{ pr.precioUnitarioFinal | number:'1.2-2' }}</strong> ·
            <strong>Subtotal: PEN {{ pr.subtotalFinal | number:'1.2-2' }}</strong>
          </div>
        }
      </section>

      <!-- Listas configuradas -->
      <div class="grilla-listas">
        @for (lp of listas(); track lp.id) {
          <section class="panel-superficie tarjeta-lp">
            <header class="lp-cab">
              <div>
                <code>{{ lp.codigo }}</code>
                <h4>{{ lp.nombre }}</h4>
              </div>
              <app-badge-estado [texto]="lp.segmento + ' · ' + lp.moneda" variante="info" />
            </header>

            @if (lp.items.length === 0) {
              <p class="dato-sec">Sin reglas de volumen específicas registradas.</p>
            } @else {
              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>SKU</th>
                    <th>Cant. mín.</th>
                    <th>Regla</th>
                  </tr>
                </thead>
                <tbody>
                  @for (it of lp.items; track it.id) {
                    <tr>
                      <td><code>{{ it.varianteSku }}</code></td>
                      <td>≥ {{ it.cantidadMinima | number:'1.0-2' }}</td>
                      <td>
                        @if (it.precioFijo !== null) {
                          PEN {{ it.precioFijo | number:'1.2-2' }}
                        } @else {
                          -{{ it.descuentoPorcentaje | number:'1.2-2' }}%
                        }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            }
          </section>
        }
      </div>
    </div>
  `,
  styles: `
    .vista-precios { display: flex; flex-direction: column; gap: var(--esp-4); }
    .bloque-sim { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .bloque-sim h3 { margin: 0; font-size: var(--fs-md); }
    .barra-sim { display: flex; flex-wrap: wrap; align-items: flex-end; gap: var(--esp-3); }
    .grilla-listas { display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: var(--esp-4); }
    .tarjeta-lp { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .lp-cab { display: flex; justify-content: space-between; align-items: flex-start; gap: var(--esp-2); }
    .lp-cab h4 { margin: var(--esp-1) 0 0; font-size: var(--fs-md); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); margin: 0; }
  `,
})
export class ListasPreciosComponent implements OnInit {
  private readonly catalogoApi = inject(CatalogoApiService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly puedeEditar = computed(() => this.authService.tienePermiso('CATALOGO:EDITAR'));
  readonly listas = signal<readonly ListaPrecioItem[]>([]);
  readonly precioResuelto = signal<PrecioResueltoResponse | null>(null);
  readonly mensajeError = signal('');

  simVarianteId = 1;
  simListaId: number | null = null;
  simCantidad = 10;

  ngOnInit(): void {
    this.catalogoApi
      .listarListasPrecios()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.listas.set(res);
          const may = res.find((l) => l.codigo === 'LP-MAYORISTA') ?? res[0] ?? null;
          this.simListaId = may ? may.id : null;
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar las listas de precios.')),
      });
  }

  simularPrecio(): void {
    this.mensajeError.set('');
    this.catalogoApi
      .resolverPrecio(Number(this.simVarianteId), this.simListaId, Number(this.simCantidad))
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => this.precioResuelto.set(res),
        error: (err) => {
          this.precioResuelto.set(null);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudo resolver el precio.'));
        },
      });
  }
}
