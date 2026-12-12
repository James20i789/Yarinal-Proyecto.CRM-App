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
  CotizacionItem,
  EstadoCotizacion,
  varianteEstadoCotizacion,
} from '../../../core/models/compra-venta.models';
import { VentaApiService } from '../../../core/services/venta-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-cotizaciones-venta',
  imports: [ReactiveFormsModule, FormsModule, DecimalPipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-cot">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">Cotizaciones Comerciales Versionadas</h2>
          <p class="dato-sec">
            Cálculo de descuentos e impuestos 100% en servidor. Las cotizaciones aceptadas se convierten a pedido congelando precios.
          </p>
        </div>
        @if (puedeCrear()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">
            + Nueva cotización
          </button>
        }
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Cargando cotizaciones...</div>
      } @else if (cotizaciones().length === 0) {
        <div class="panel-superficie estado-vacio">No existen cotizaciones registradas.</div>
      } @else {
        <div class="lista-docs">
          @for (c of cotizaciones(); track c.id) {
            <section class="panel-superficie tarjeta-doc">
              <header class="doc-cab">
                <div>
                  <code>{{ c.codigoDocumento }}</code> · <span class="dato-sec">v{{ c.versionDoc }}</span>
                  <h3>{{ c.empresaRazonSocial || c.contactoNombre || 'Cliente general' }}</h3>
                  <div class="dato-sec">
                    Vigencia: {{ c.fechaVigencia }} · Desc. global: {{ c.descuentoGlobalPct }}% ·
                    Subtotal: {{ c.moneda }} {{ c.subtotal | number:'1.2-2' }} ·
                    IGV: {{ c.moneda }} {{ c.impuestoTotal | number:'1.2-2' }} ·
                    <strong>Total: {{ c.moneda }} {{ c.total | number:'1.2-2' }}</strong>
                  </div>
                </div>
                <div class="acciones-barra">
                  <app-badge-estado [texto]="c.estado" [variante]="varianteEstado(c.estado)" />
                  @if (puedeEditar() && c.estado === 'BORRADOR') {
                    <button type="button" class="btn btn-secundario btn-sm" (click)="cambiarEstado(c, 'ENVIADA')">
                      Marcar Enviada
                    </button>
                  }
                  @if (puedeEditar() && c.estado === 'ENVIADA') {
                    <button type="button" class="btn btn-primario btn-sm" (click)="cambiarEstado(c, 'ACEPTADA')">
                      Aceptar
                    </button>
                    <button type="button" class="btn btn-peligro btn-sm" (click)="cambiarEstado(c, 'RECHAZADA')">
                      Rechazar
                    </button>
                  }
                  @if (puedeCrear() && c.estado === 'ACEPTADA') {
                    <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalConvertir(c)">
                      Convertir a Pedido
                    </button>
                  }
                </div>
              </header>

              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>SKU / Descripción</th>
                    <th>Cant.</th>
                    <th>P. Unit.</th>
                    <th>Desc. %</th>
                    <th>Subtotal</th>
                    <th>Total línea</th>
                  </tr>
                </thead>
                <tbody>
                  @for (l of c.lineas; track l.id) {
                    <tr>
                      <td><code>{{ l.sku }}</code> — {{ l.descripcion }}</td>
                      <td>{{ l.cantidad | number:'1.0-4' }}</td>
                      <td>{{ c.moneda }} {{ l.precioUnitario | number:'1.2-2' }}</td>
                      <td>{{ l.descuentoPct }}%</td>
                      <td>{{ c.moneda }} {{ l.subtotal | number:'1.2-2' }}</td>
                      <td><strong>{{ c.moneda }} {{ l.totalLinea | number:'1.2-2' }}</strong></td>
                    </tr>
                  }
                </tbody>
              </table>
            </section>
          }
        </div>
      }

      <!-- Modal Crear Cotizacion -->
      <dialog #modalCot class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Nueva cotización</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalCrear()">Cerrar</button>
        </div>
        <form [formGroup]="formCot" (ngSubmit)="guardarCotizacion()">
          <div class="modal-cuerpo">
            @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="cot-vig">Fecha vigencia *</label>
                <input id="cot-vig" type="date" class="control-input" formControlName="fechaVigencia" />
              </div>
              <div class="campo-formulario">
                <label for="cot-desc">Descuento global (%)</label>
                <input id="cot-desc" type="number" min="0" max="100" step="0.5" class="control-input" formControlName="descuentoGlobalPct" />
              </div>
              <div class="campo-formulario">
                <label for="cot-var">ID Variante *</label>
                <input id="cot-var" type="number" min="1" class="control-input" formControlName="varianteId" />
              </div>
              <div class="campo-formulario">
                <label for="cot-cant">Cantidad *</label>
                <input id="cot-cant" type="number" min="0.0001" step="1" class="control-input" formControlName="cantidad" />
              </div>
              <div class="campo-formulario">
                <label for="cot-dlin">Descuento línea (%)</label>
                <input id="cot-dlin" type="number" min="0" max="100" step="0.5" class="control-input" formControlName="descuentoLineaPct" />
              </div>
              <div class="campo-formulario">
                <label for="cot-lp">ID Lista de precios (opc.)</label>
                <input id="cot-lp" type="number" min="1" class="control-input" formControlName="listaPrecioId" />
              </div>
            </div>
            <div class="campo-formulario">
              <label for="cot-obs">Observaciones</label>
              <input id="cot-obs" class="control-input" formControlName="observaciones" />
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalCrear()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formCot.invalid">
              Emitir cotización
            </button>
          </div>
        </form>
      </dialog>

      <!-- Modal Convertir a Pedido -->
      <dialog #modalConv class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Convertir {{ cotConvirtiendo()?.codigoDocumento }} a Pedido</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalConvertir()">Cerrar</button>
        </div>
        <div class="modal-cuerpo">
          @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
          <div class="campo-formulario">
            <label for="conv-alm">ID Almacén de despacho *</label>
            <input id="conv-alm" type="number" min="1" class="control-input" [(ngModel)]="almacenConversionId" />
          </div>
          <div class="campo-formulario">
            <label for="conv-obs">Observaciones del pedido</label>
            <input id="conv-obs" class="control-input" [(ngModel)]="obsConversion" />
          </div>
        </div>
        <div class="modal-pie">
          <button type="button" class="btn btn-secundario" (click)="cerrarModalConvertir()">Cancelar</button>
          <button type="button" class="btn btn-primario" [disabled]="guardando() || !almacenConversionId" (click)="confirmarConversion()">
            Crear pedido con precios congelados
          </button>
        </div>
      </dialog>
    </div>
  `,
  styles: `
    .vista-cot { display: flex; flex-direction: column; gap: var(--esp-4); }
    .barra-superior { display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-3); padding: var(--esp-4); }
    .titulo-sec { margin: 0 0 var(--esp-1); font-size: var(--fs-lg); }
    .lista-docs { display: flex; flex-direction: column; gap: var(--esp-4); }
    .tarjeta-doc { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .doc-cab { display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: var(--esp-3); }
    .doc-cab h3 { margin: var(--esp-1) 0 0; font-size: var(--fs-md); }
    .acciones-barra { display: flex; flex-wrap: wrap; align-items: safe center; gap: var(--esp-2); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); }
    .grilla-dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: var(--esp-3); }
  `,
})
export class CotizacionesVentaComponent implements OnInit {
  private readonly ventaApi = inject(VentaApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalCotRef = viewChild<ElementRef<HTMLDialogElement>>('modalCot');
  private readonly modalConvRef = viewChild<ElementRef<HTMLDialogElement>>('modalConv');

  readonly varianteEstado = varianteEstadoCotizacion;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('VENTA:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('VENTA:EDITAR'));

  readonly cotizaciones = signal<readonly CotizacionItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');
  readonly cotConvirtiendo = signal<CotizacionItem | null>(null);

  almacenConversionId = 1;
  obsConversion = '';

  readonly formCot = this.fb.group({
    fechaVigencia: ['', [Validators.required]],
    descuentoGlobalPct: [0, [Validators.min(0), Validators.max(100)]],
    varianteId: [1, [Validators.required, Validators.min(1)]],
    cantidad: [1, [Validators.required, Validators.min(0.0001)]],
    descuentoLineaPct: [0, [Validators.min(0), Validators.max(100)]],
    listaPrecioId: [null as number | null],
    observaciones: [''],
  });

  ngOnInit(): void {
    this.cargarCotizaciones();
  }

  cargarCotizaciones(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.ventaApi
      .listarCotizaciones()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.cotizaciones.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar las cotizaciones.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.errorModal.set('');
    const enQuinceDias = new Date(Date.now() + 15 * 86400 * 1000).toISOString().slice(0, 10);
    this.formCot.reset({
      fechaVigencia: enQuinceDias,
      descuentoGlobalPct: 0,
      varianteId: 1,
      cantidad: 1,
      descuentoLineaPct: 0,
      listaPrecioId: null,
      observaciones: '',
    });
    this.modalCotRef()?.nativeElement.showModal?.();
  }

  cerrarModalCrear(): void {
    this.modalCotRef()?.nativeElement.close?.();
  }

  guardarCotizacion(): void {
    if (this.formCot.invalid) return;
    const v = this.formCot.getRawValue();
    this.guardando.set(true);
    this.ventaApi
      .crearCotizacion({
        contactoId: null,
        empresaId: null,
        oportunidadId: null,
        listaPrecioId: v.listaPrecioId ? Number(v.listaPrecioId) : null,
        moneda: 'PEN',
        fechaVigencia: v.fechaVigencia,
        descuentoGlobalPct: Number(v.descuentoGlobalPct),
        observaciones: v.observaciones.trim() || null,
        lineas: [
          {
            varianteId: Number(v.varianteId),
            cantidad: Number(v.cantidad),
            precioUnitarioOpcional: null,
            descuentoPct: Number(v.descuentoLineaPct),
          },
        ],
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalCrear();
          this.mensajeExito.set(`Cotización ${res.codigoDocumento} emitida (Total: ${res.moneda} ${res.total}).`);
          this.cargarCotizaciones();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo emitir la cotización.'));
        },
      });
  }

  cambiarEstado(c: CotizacionItem, estado: EstadoCotizacion): void {
    this.mensajeError.set('');
    this.ventaApi
      .cambiarEstadoCotizacion(c.id, estado)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.mensajeExito.set(`Cotización ${res.codigoDocumento} actualizada a ${res.estado}.`);
          this.cargarCotizaciones();
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo actualizar el estado.')),
      });
  }

  abrirModalConvertir(c: CotizacionItem): void {
    this.cotConvirtiendo.set(c);
    this.almacenConversionId = 1;
    this.obsConversion = '';
    this.errorModal.set('');
    this.modalConvRef()?.nativeElement.showModal?.();
  }

  cerrarModalConvertir(): void {
    this.modalConvRef()?.nativeElement.close?.();
  }

  confirmarConversion(): void {
    const c = this.cotConvirtiendo();
    if (!c) return;
    this.guardando.set(true);
    this.ventaApi
      .convertirAPedido(c.id, Number(this.almacenConversionId), this.obsConversion)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (ped) => {
          this.guardando.set(false);
          this.cerrarModalConvertir();
          this.mensajeExito.set(`Pedido ${ped.codigoDocumento} generado con precios congelados.`);
          this.cargarCotizaciones();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo convertir a pedido.'));
        },
      });
  }
}
