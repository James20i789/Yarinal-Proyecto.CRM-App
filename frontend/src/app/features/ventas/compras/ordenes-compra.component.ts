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
  OrdenCompraItem,
  ProveedorItem,
  varianteEstadoOc,
} from '../../../core/models/compra-venta.models';
import { CompraApiService } from '../../../core/services/compra-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-ordenes-compra',
  imports: [ReactiveFormsModule, FormsModule, DecimalPipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-oc">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">Órdenes de Compra y Recepciones</h2>
          <p class="dato-sec">
            Al recibir mercadería se generan movimientos inmutables de ENTRADA en inventario y se recalcula el costo promedio ponderado.
          </p>
        </div>
        @if (puedeCrear()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">
            + Nueva orden de compra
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
        <div class="panel-superficie estado-vacio" role="status">Cargando órdenes de compra...</div>
      } @else if (ordenes().length === 0) {
        <div class="panel-superficie estado-vacio">No existen órdenes de compra registradas.</div>
      } @else {
        <div class="lista-docs">
          @for (oc of ordenes(); track oc.id) {
            <section class="panel-superficie tarjeta-doc">
              <header class="doc-cab">
                <div>
                  <code>{{ oc.codigoDocumento }}</code> · <span class="dato-sec">{{ oc.almacenDestinoNombre }}</span>
                  <h3>{{ oc.proveedorRazonSocial }}</h3>
                  <div class="dato-sec">
                    Emisión: {{ oc.fechaEmision }} · Subtotal: {{ oc.moneda }} {{ oc.subtotal | number:'1.2-2' }} ·
                    IGV: {{ oc.moneda }} {{ oc.impuestoTotal | number:'1.2-2' }} ·
                    <strong>Total: {{ oc.moneda }} {{ oc.total | number:'1.2-2' }}</strong>
                  </div>
                </div>
                <div class="acciones-barra">
                  <app-badge-estado [texto]="oc.estado" [variante]="varianteEstado(oc.estado)" />
                  @if (puedeEditar() && oc.estado === 'BORRADOR') {
                    <button type="button" class="btn btn-primario btn-sm" (click)="confirmarOrden(oc)">
                      Confirmar OC
                    </button>
                  }
                  @if (puedeEditar() && (oc.estado === 'CONFIRMADA' || oc.estado === 'RECIBIDA_PARCIAL')) {
                    <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalRecibir(oc)">
                      Recibir mercadería
                    </button>
                  }
                  @if (puedeEliminar() && (oc.estado === 'BORRADOR' || oc.estado === 'CONFIRMADA')) {
                    <button type="button" class="btn btn-peligro btn-sm" (click)="cancelarOrden(oc)">
                      Cancelar OC
                    </button>
                  }
                </div>
              </header>

              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>SKU / Descripción</th>
                    <th>Pedido</th>
                    <th>Recibido</th>
                    <th>Pendiente</th>
                    <th>Costo Unit.</th>
                    <th>Total línea</th>
                  </tr>
                </thead>
                <tbody>
                  @for (l of oc.lineas; track l.id) {
                    <tr>
                      <td><code>{{ l.sku }}</code> — {{ l.descripcion }}</td>
                      <td>{{ l.cantidad | number:'1.0-4' }}</td>
                      <td>{{ l.cantRecibida | number:'1.0-4' }}</td>
                      <td><strong>{{ l.cantPendiente | number:'1.0-4' }}</strong></td>
                      <td>{{ oc.moneda }} {{ l.costoUnitario | number:'1.4-4' }}</td>
                      <td><strong>{{ oc.moneda }} {{ l.totalLinea | number:'1.2-2' }}</strong></td>
                    </tr>
                  }
                </tbody>
              </table>
            </section>
          }
        </div>
      }

      <!-- Modal Crear OC -->
      <dialog #modalOc class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Nueva orden de compra</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalCrear()">Cerrar</button>
        </div>
        <form [formGroup]="formOc" (ngSubmit)="guardarOrden()">
          <div class="modal-cuerpo">
            @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="oc-prov">Proveedor *</label>
                <select id="oc-prov" class="control-input" formControlName="proveedorId">
                  @for (pr of proveedores(); track pr.id) {
                    <option [ngValue]="pr.id">{{ pr.razonSocial }} ({{ pr.ruc }})</option>
                  }
                </select>
              </div>
              <div class="campo-formulario">
                <label for="oc-alm">ID Almacén destino *</label>
                <input id="oc-alm" type="number" min="1" class="control-input" formControlName="almacenDestinoId" />
              </div>
              <div class="campo-formulario">
                <label for="oc-var">ID Variante *</label>
                <input id="oc-var" type="number" min="1" class="control-input" formControlName="varianteId" />
              </div>
              <div class="campo-formulario">
                <label for="oc-cant">Cantidad *</label>
                <input id="oc-cant" type="number" min="0.0001" step="1" class="control-input" formControlName="cantidad" />
              </div>
              <div class="campo-formulario">
                <label for="oc-costo">Costo unitario (PEN) *</label>
                <input id="oc-costo" type="number" min="0" step="0.01" class="control-input" formControlName="costoUnitario" />
              </div>
              <div class="campo-formulario">
                <label for="oc-esp">Fecha esperada</label>
                <input id="oc-esp" type="date" class="control-input" formControlName="fechaEsperada" />
              </div>
            </div>
            <div class="campo-formulario">
              <label for="oc-obs">Observaciones</label>
              <input id="oc-obs" class="control-input" formControlName="observaciones" />
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalCrear()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formOc.invalid">Crear OC</button>
          </div>
        </form>
      </dialog>

      <!-- Modal Recibir Mercaderia -->
      <dialog #modalRec class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Recibir mercadería · {{ ocRecibiendo()?.codigoDocumento }}</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalRecibir()">Cerrar</button>
        </div>
        <div class="modal-cuerpo">
          @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
          <div class="campo-formulario">
            <label for="rec-ubi">ID Ubicación destino (del almacén de la OC) *</label>
            <input id="rec-ubi" type="number" min="1" class="control-input" [(ngModel)]="ubicacionRecepcionId" />
          </div>
          <div class="campo-formulario">
            <label for="rec-obs">Observaciones de recepción</label>
            <input id="rec-obs" class="control-input" [(ngModel)]="obsRecepcion" />
          </div>
        </div>
        <div class="modal-pie">
          <button type="button" class="btn btn-secundario" (click)="cerrarModalRecibir()">Cancelar</button>
          <button type="button" class="btn btn-primario" [disabled]="guardando() || !ubicacionRecepcionId" (click)="confirmarRecepcionTotal()">
            Recibir saldo pendiente
          </button>
        </div>
      </dialog>
    </div>
  `,
  styles: `
    .vista-oc { display: flex; flex-direction: column; gap: var(--esp-4); }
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
export class OrdenesCompraComponent implements OnInit {
  private readonly compraApi = inject(CompraApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalOcRef = viewChild<ElementRef<HTMLDialogElement>>('modalOc');
  private readonly modalRecRef = viewChild<ElementRef<HTMLDialogElement>>('modalRec');

  readonly varianteEstado = varianteEstadoOc;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('COMPRA:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('COMPRA:EDITAR'));
  readonly puedeEliminar = computed(() => this.authService.tienePermiso('COMPRA:ELIMINAR'));

  readonly proveedores = signal<readonly ProveedorItem[]>([]);
  readonly ordenes = signal<readonly OrdenCompraItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');
  readonly ocRecibiendo = signal<OrdenCompraItem | null>(null);

  ubicacionRecepcionId = 1;
  obsRecepcion = '';

  readonly formOc = this.fb.group({
    proveedorId: [0, [Validators.required, Validators.min(1)]],
    almacenDestinoId: [1, [Validators.required, Validators.min(1)]],
    varianteId: [1, [Validators.required, Validators.min(1)]],
    cantidad: [10, [Validators.required, Validators.min(0.0001)]],
    costoUnitario: [100, [Validators.required, Validators.min(0)]],
    fechaEsperada: [''],
    observaciones: [''],
  });

  ngOnInit(): void {
    this.compraApi
      .listarProveedores()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (p) => this.proveedores.set(p), error: () => this.proveedores.set([]) });
    this.cargarOrdenes();
  }

  cargarOrdenes(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.compraApi
      .listarOrdenes()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.ordenes.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar las órdenes de compra.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.errorModal.set('');
    this.formOc.reset({
      proveedorId: this.proveedores()[0]?.id ?? 0,
      almacenDestinoId: 1,
      varianteId: 1,
      cantidad: 10,
      costoUnitario: 100,
      fechaEsperada: '',
      observaciones: '',
    });
    this.modalOcRef()?.nativeElement.showModal?.();
  }

  cerrarModalCrear(): void {
    this.modalOcRef()?.nativeElement.close?.();
  }

  guardarOrden(): void {
    if (this.formOc.invalid) return;
    const v = this.formOc.getRawValue();
    this.guardando.set(true);
    this.compraApi
      .crearOrden({
        proveedorId: Number(v.proveedorId),
        almacenDestinoId: Number(v.almacenDestinoId),
        moneda: 'PEN',
        fechaEsperada: v.fechaEsperada || null,
        observaciones: v.observaciones.trim() || null,
        lineas: [
          {
            varianteId: Number(v.varianteId),
            cantidad: Number(v.cantidad),
            costoUnitario: Number(v.costoUnitario),
          },
        ],
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalCrear();
          this.mensajeExito.set(`Orden de compra ${res.codigoDocumento} creada.`);
          this.cargarOrdenes();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo crear la orden de compra.'));
        },
      });
  }

  confirmarOrden(oc: OrdenCompraItem): void {
    this.mensajeError.set('');
    this.compraApi
      .confirmarOrden(oc.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.mensajeExito.set(`Orden ${res.codigoDocumento} confirmada.`);
          this.cargarOrdenes();
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo confirmar la orden.')),
      });
  }

  cancelarOrden(oc: OrdenCompraItem): void {
    this.mensajeError.set('');
    this.compraApi
      .cancelarOrden(oc.id, 'Cancelada desde panel operativo')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.mensajeExito.set(`Orden ${res.codigoDocumento} cancelada.`);
          this.cargarOrdenes();
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo cancelar la orden.')),
      });
  }

  abrirModalRecibir(oc: OrdenCompraItem): void {
    this.ocRecibiendo.set(oc);
    this.ubicacionRecepcionId = 1;
    this.obsRecepcion = '';
    this.errorModal.set('');
    this.modalRecRef()?.nativeElement.showModal?.();
  }

  cerrarModalRecibir(): void {
    this.modalRecRef()?.nativeElement.close?.();
  }

  confirmarRecepcionTotal(): void {
    const oc = this.ocRecibiendo();
    if (!oc) return;
    const lineasPend = oc.lineas
      .filter((l) => l.cantPendiente > 0)
      .map((l) => ({ ordenCompraLineaId: l.id, cantidadRecibida: l.cantPendiente, loteId: null }));
    if (lineasPend.length === 0) return;

    this.guardando.set(true);
    this.compraApi
      .recibirMercaderia(oc.id, {
        ubicacionDestinoId: Number(this.ubicacionRecepcionId),
        observaciones: this.obsRecepcion.trim() || null,
        lineas: lineasPend,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalRecibir();
          this.mensajeExito.set(
            `Recepción ${res.codigoDocumento} registrada (${res.estadoOrdenActualizado}).`
          );
          this.cargarOrdenes();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo registrar la recepción.'));
        },
      });
  }
}
