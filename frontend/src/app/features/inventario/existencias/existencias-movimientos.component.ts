import { DecimalPipe } from '@angular/common';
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
import { FormsModule, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../core/auth/auth.service';
import { extraerMensajeError } from '../../../core/models/api.models';
import {
  AlmacenItem,
  ExistenciaItem,
  MovimientoStockRequest,
  TIPOS_MOVIMIENTO_STOCK,
  TipoMovimientoStock,
  UbicacionItem,
} from '../../../core/models/catalogo-inventario.models';
import { InventarioApiService } from '../../../core/services/inventario-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';
import { KpiCardComponent } from '../../../shared/components/kpi-card/kpi-card.component';

@Component({
  selector: 'app-existencias-movimientos',
  imports: [ReactiveFormsModule, FormsModule, DecimalPipe, BadgeEstadoComponent, KpiCardComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-existencias">
      <div class="grilla-kpis">
        <app-kpi-card etiqueta="Registros de stock" [valor]="String(existencias().length)" detalle="Variante × Ubicación × Lote" />
        <app-kpi-card etiqueta="Unidades físicas" [valor]="(totalFisico() | number:'1.0-2') ?? '0'" detalle="En los almacenes filtrados" />
        <app-kpi-card etiqueta="Unidades disponibles" [valor]="(totalDisponible() | number:'1.0-2') ?? '0'" detalle="Físico − Reservado" />
        <app-kpi-card etiqueta="Inventario valorizado" [valor]="'PEN ' + ((totalValorizado() | number:'1.2-2') ?? '0.00')" detalle="Costo promedio ponderado" />
      </div>

      <div class="barra-filtros panel-superficie">
        <div class="campo-formulario">
          <label for="ex-alm">Almacén</label>
          <select id="ex-alm" class="control-input" [(ngModel)]="filtroAlmacenId" (change)="cargarExistencias()">
            <option [ngValue]="null">Todos los almacenes</option>
            @for (a of almacenes(); track a.id) {
              <option [ngValue]="a.id">{{ a.codigo }} — {{ a.nombre }}</option>
            }
          </select>
        </div>

        <div class="acciones-barra">
          <button type="button" class="btn btn-secundario btn-sm" (click)="cargarExistencias()">Actualizar</button>
          @if (puedeCrear()) {
            <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalMovimiento()">
              + Registrar movimiento inmutable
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
          <div class="estado-vacio" role="status">Cargando existencias...</div>
        } @else if (existencias().length === 0) {
          <div class="estado-vacio">No existen saldos de stock para el filtro seleccionado.</div>
        } @else {
          <table class="tabla-datos">
            <thead>
              <tr>
                <th>SKU / Producto</th>
                <th>Almacén / Ubicación</th>
                <th>Lote</th>
                <th>Físico</th>
                <th>Reservado</th>
                <th>Disponible</th>
                <th>Costo Prom.</th>
                <th>Valorizado</th>
              </tr>
            </thead>
            <tbody>
              @for (ex of existencias(); track ex.id) {
                <tr>
                  <td>
                    <code>{{ ex.sku }}</code>
                    <div><strong>{{ ex.productoNombre }}</strong></div>
                    <div class="dato-sec">{{ ex.varianteNombre }}</div>
                  </td>
                  <td>
                    <div>{{ ex.almacenNombre }}</div>
                    <div class="dato-sec"><code>{{ ex.ubicacionCodigo }}</code></div>
                  </td>
                  <td>{{ ex.loteCodigo || '—' }}</td>
                  <td>{{ ex.cantFisica | number:'1.0-4' }}</td>
                  <td>{{ ex.cantReservada | number:'1.0-4' }}</td>
                  <td>
                    <app-badge-estado
                      [texto]="(ex.cantDisponible | number:'1.0-4') ?? '0'"
                      [variante]="ex.cantDisponible > 0 ? 'exito' : 'error'"
                    />
                  </td>
                  <td>PEN {{ ex.costoPromedio | number:'1.4-4' }}</td>
                  <td><strong>PEN {{ ex.valorizado | number:'1.2-2' }}</strong></td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>

      <!-- Modal Movimiento Inmutable -->
      <dialog #modalMov class="modal-nativo modal-ancho" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Registrar movimiento de stock (Kardex inmutable)</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalMovimiento()">Cerrar</button>
        </div>
        <form [formGroup]="formMov" (ngSubmit)="guardarMovimiento()">
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="mov-tipo">Tipo de movimiento *</label>
                <select id="mov-tipo" class="control-input" formControlName="tipo">
                  @for (t of tiposMovimiento; track t) {
                    <option [value]="t">{{ t }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="mov-var">ID Variante *</label>
                <input id="mov-var" type="number" min="1" class="control-input" formControlName="varianteId" />
              </div>
              <div class="campo-formulario">
                <label for="mov-orig">Ubicación origen (SALIDA / TRANSFERENCIA)</label>
                <select id="mov-orig" class="control-input" formControlName="ubicacionOrigenId">
                  <option [ngValue]="null">— Ninguna —</option>
                  @for (u of ubicaciones(); track u.id) {
                    <option [ngValue]="u.id">{{ u.almacenCodigo }} / {{ u.codigo }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="mov-dest">Ubicación destino (ENTRADA / TRANSFERENCIA)</label>
                <select id="mov-dest" class="control-input" formControlName="ubicacionDestinoId">
                  <option [ngValue]="null">— Ninguna —</option>
                  @for (u of ubicaciones(); track u.id) {
                    <option [ngValue]="u.id">{{ u.almacenCodigo }} / {{ u.codigo }}</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="mov-cant">Cantidad *</label>
                <input id="mov-cant" type="number" step="0.0001" min="0.0001" class="control-input" formControlName="cantidad" />
              </div>
              <div class="campo-formulario">
                <label for="mov-costo">Costo unitario (opcional, para ENTRADA)</label>
                <input id="mov-costo" type="number" step="0.0001" min="0" class="control-input" formControlName="costoUnitario" />
              </div>
            </div>
            <div class="campo-formulario">
              <label for="mov-motivo">Motivo *</label>
              <input id="mov-motivo" class="control-input" formControlName="motivo" placeholder="Ej: Recepción compra local, despacho pedido..." />
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalMovimiento()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formMov.invalid">
              {{ guardando() ? 'Registrando...' : 'Registrar movimiento' }}
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-existencias { display: flex; flex-direction: column; gap: var(--esp-4); }
    .grilla-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
    .acciones-barra { display: flex; flex-wrap: wrap; gap: var(--esp-2); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); }
    .grilla-dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: var(--esp-3); }
  `,
})
export class ExistenciasMovimientosComponent implements OnInit {
  private readonly invApi = inject(InventarioApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalMovRef = viewChild<ElementRef<HTMLDialogElement>>('modalMov');

  readonly String = String;
  readonly tiposMovimiento = TIPOS_MOVIMIENTO_STOCK;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('INVENTARIO:CREAR'));

  readonly almacenes = signal<readonly AlmacenItem[]>([]);
  readonly ubicaciones = signal<readonly UbicacionItem[]>([]);
  readonly existencias = signal<readonly ExistenciaItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');

  filtroAlmacenId: number | null = null;

  readonly totalFisico = computed(() =>
    this.existencias().reduce((acc, e) => acc + e.cantFisica, 0)
  );
  readonly totalDisponible = computed(() =>
    this.existencias().reduce((acc, e) => acc + e.cantDisponible, 0)
  );
  readonly totalValorizado = computed(() =>
    this.existencias().reduce((acc, e) => acc + e.valorizado, 0)
  );

  readonly formMov = this.fb.group({
    tipo: ['ENTRADA' as TipoMovimientoStock, [Validators.required]],
    varianteId: [1, [Validators.required, Validators.min(1)]],
    ubicacionOrigenId: [null as number | null],
    ubicacionDestinoId: [null as number | null],
    cantidad: [1, [Validators.required, Validators.min(0.0001)]],
    costoUnitario: [null as number | null],
    motivo: ['', [Validators.required, Validators.maxLength(255)]],
  });

  ngOnInit(): void {
    this.invApi
      .listarAlmacenes()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (a) => this.almacenes.set(a), error: () => this.almacenes.set([]) });
    this.invApi
      .listarUbicaciones()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (u) => this.ubicaciones.set(u), error: () => this.ubicaciones.set([]) });
    this.cargarExistencias();
  }

  cargarExistencias(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.invApi
      .listarExistencias(this.filtroAlmacenId, null)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.existencias.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar las existencias.'));
        },
      });
  }

  abrirModalMovimiento(): void {
    this.errorModal.set('');
    this.formMov.reset({
      tipo: 'ENTRADA',
      varianteId: this.existencias()[0]?.varianteId ?? 1,
      ubicacionOrigenId: null,
      ubicacionDestinoId: this.ubicaciones()[0]?.id ?? null,
      cantidad: 1,
      costoUnitario: null,
      motivo: '',
    });
    this.modalMovRef()?.nativeElement.showModal?.();
  }

  cerrarModalMovimiento(): void {
    this.modalMovRef()?.nativeElement.close?.();
  }

  guardarMovimiento(): void {
    if (this.formMov.invalid) return;
    const v = this.formMov.getRawValue();
    const payload: MovimientoStockRequest = {
      tipo: v.tipo,
      varianteId: Number(v.varianteId),
      ubicacionOrigenId: v.ubicacionOrigenId ? Number(v.ubicacionOrigenId) : null,
      ubicacionDestinoId: v.ubicacionDestinoId ? Number(v.ubicacionDestinoId) : null,
      loteId: null,
      cantidad: Number(v.cantidad),
      costoUnitario: v.costoUnitario !== null && String(v.costoUnitario) !== '' ? Number(v.costoUnitario) : null,
      motivo: v.motivo.trim(),
      docOrigenTipo: null,
      docOrigenId: null,
    };
    this.guardando.set(true);
    this.errorModal.set('');
    this.invApi
      .registrarMovimiento(payload)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalMovimiento();
          this.mensajeExito.set(
            `Movimiento #${res.id} (${res.tipo}) registrado. Saldo resultante: ${res.saldoResultante}.`
          );
          this.cargarExistencias();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo registrar el movimiento.'));
        },
      });
  }
}
