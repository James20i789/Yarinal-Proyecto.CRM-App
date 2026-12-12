import { DatePipe, DecimalPipe } from '@angular/common';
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
  PedidoItem,
  varianteEstadoPedido,
} from '../../../core/models/compra-venta.models';
import { VentaApiService } from '../../../core/services/venta-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

@Component({
  selector: 'app-pedidos-entregas',
  imports: [ReactiveFormsModule, FormsModule, DatePipe, DecimalPipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-ped">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">Pedidos de Venta, Reservas y Entregas</h2>
          <p class="dato-sec">
            Confirmar un pedido reserva stock atómicamente; entregar descuenta físico y reservado; cancelar libera reservas.
          </p>
        </div>
        @if (puedeCrear()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalCrear()">
            + Nuevo pedido directo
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
        <div class="panel-superficie estado-vacio" role="status">Cargando pedidos...</div>
      } @else if (pedidos().length === 0) {
        <div class="panel-superficie estado-vacio">No existen pedidos de venta registrados.</div>
      } @else {
        <div class="lista-docs">
          @for (p of pedidos(); track p.id) {
            <section class="panel-superficie tarjeta-doc">
              <header class="doc-cab">
                <div>
                  <code>{{ p.codigoDocumento }}</code> · <span class="dato-sec">{{ p.almacenNombre }}</span>
                  <h3>{{ p.empresaRazonSocial || p.contactoNombre || 'Cliente directo' }}</h3>
                  <div class="dato-sec">
                    Creado: {{ p.fechaCreacion | date:'yyyy-MM-dd HH:mm' }} ·
                    Subtotal: {{ p.moneda }} {{ p.subtotal | number:'1.2-2' }} ·
                    IGV: {{ p.moneda }} {{ p.impuestoTotal | number:'1.2-2' }} ·
                    <strong>Total: {{ p.moneda }} {{ p.total | number:'1.2-2' }}</strong>
                  </div>
                </div>
                <div class="acciones-barra">
                  <app-badge-estado [texto]="p.estado" [variante]="varianteEstado(p.estado)" />
                  @if (puedeEditar() && p.estado === 'BORRADOR') {
                    <button type="button" class="btn btn-primario btn-sm" (click)="confirmarPedido(p)">
                      Confirmar y reservar stock
                    </button>
                  }
                  @if (puedeEditar() && (p.estado === 'CONFIRMADO' || p.estado === 'EN_PREPARACION' || p.estado === 'ENTREGADO_PARCIAL')) {
                    <button type="button" class="btn btn-primario btn-sm" (click)="entregarTodoPendiente(p)">
                      Registrar entrega total
                    </button>
                  }
                  @if (puedeEliminar() && (p.estado === 'BORRADOR' || p.estado === 'CONFIRMADO' || p.estado === 'EN_PREPARACION')) {
                    <button type="button" class="btn btn-peligro btn-sm" (click)="cancelarPedido(p)">
                      Cancelar y liberar reserva
                    </button>
                  }
                </div>
              </header>

              <table class="tabla-datos">
                <thead>
                  <tr>
                    <th>SKU / Descripción</th>
                    <th>Pedido</th>
                    <th>Entregado</th>
                    <th>Pendiente</th>
                    <th>P. Unit. Congelado</th>
                    <th>Total línea</th>
                  </tr>
                </thead>
                <tbody>
                  @for (l of p.lineas; track l.id) {
                    <tr>
                      <td><code>{{ l.sku }}</code> — {{ l.descripcion }}</td>
                      <td>{{ l.cantidad | number:'1.0-4' }}</td>
                      <td>{{ l.cantEntregada | number:'1.0-4' }}</td>
                      <td><strong>{{ l.cantPendienteEntrega | number:'1.0-4' }}</strong></td>
                      <td>{{ p.moneda }} {{ l.precioUnitario | number:'1.2-2' }}</td>
                      <td><strong>{{ p.moneda }} {{ l.totalLinea | number:'1.2-2' }}</strong></td>
                    </tr>
                  }
                </tbody>
              </table>
            </section>
          }
        </div>
      }

      <!-- Modal Crear Pedido -->
      <dialog #modalPed class="modal-nativo" (close)="errorModal.set('')">
        <div class="modal-cabecera">
          <h3 class="modal-titulo">Nuevo pedido de venta</h3>
          <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalCrear()">Cerrar</button>
        </div>
        <form [formGroup]="formPed" (ngSubmit)="guardarPedido()">
          <div class="modal-cuerpo">
            @if (errorModal()) { <div class="alerta-banner alerta-error">{{ errorModal() }}</div> }
            <div class="grilla-dos">
              <div class="campo-formulario">
                <label for="ped-alm">ID Almacén *</label>
                <input id="ped-alm" type="number" min="1" class="control-input" formControlName="almacenId" />
              </div>
              <div class="campo-formulario">
                <label for="ped-var">ID Variante *</label>
                <input id="ped-var" type="number" min="1" class="control-input" formControlName="varianteId" />
              </div>
              <div class="campo-formulario">
                <label for="ped-cant">Cantidad *</label>
                <input id="ped-cant" type="number" min="0.0001" step="1" class="control-input" formControlName="cantidad" />
              </div>
              <div class="campo-formulario">
                <label for="ped-desc">Descuento global (%)</label>
                <input id="ped-desc" type="number" min="0" max="100" step="0.5" class="control-input" formControlName="descuentoGlobalPct" />
              </div>
            </div>
            <div class="campo-formulario">
              <label for="ped-obs">Observaciones</label>
              <input id="ped-obs" class="control-input" formControlName="observaciones" />
            </div>
          </div>
          <div class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalCrear()">Cancelar</button>
            <button type="submit" class="btn btn-primario" [disabled]="guardando() || formPed.invalid">
              Crear pedido
            </button>
          </div>
        </form>
      </dialog>
    </div>
  `,
  styles: `
    .vista-ped { display: flex; flex-direction: column; gap: var(--esp-4); }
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
export class PedidosEntregasComponent implements OnInit {
  private readonly ventaApi = inject(VentaApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalRef = viewChild<ElementRef<HTMLDialogElement>>('modalPed');

  readonly varianteEstado = varianteEstadoPedido;
  readonly puedeCrear = computed(() => this.authService.tienePermiso('VENTA:CREAR'));
  readonly puedeEditar = computed(() => this.authService.tienePermiso('VENTA:EDITAR'));
  readonly puedeEliminar = computed(() => this.authService.tienePermiso('VENTA:ELIMINAR'));

  readonly pedidos = signal<readonly PedidoItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly mensajeError = signal('');
  readonly mensajeExito = signal('');
  readonly errorModal = signal('');

  readonly formPed = this.fb.group({
    almacenId: [1, [Validators.required, Validators.min(1)]],
    varianteId: [1, [Validators.required, Validators.min(1)]],
    cantidad: [1, [Validators.required, Validators.min(0.0001)]],
    descuentoGlobalPct: [0, [Validators.min(0), Validators.max(100)]],
    observaciones: [''],
  });

  ngOnInit(): void {
    this.cargarPedidos();
  }

  cargarPedidos(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.ventaApi
      .listarPedidos()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.pedidos.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los pedidos.'));
        },
      });
  }

  abrirModalCrear(): void {
    this.errorModal.set('');
    this.formPed.reset({ almacenId: 1, varianteId: 1, cantidad: 1, descuentoGlobalPct: 0, observaciones: '' });
    this.modalRef()?.nativeElement.showModal?.();
  }

  cerrarModalCrear(): void {
    this.modalRef()?.nativeElement.close?.();
  }

  guardarPedido(): void {
    if (this.formPed.invalid) return;
    const v = this.formPed.getRawValue();
    this.guardando.set(true);
    this.ventaApi
      .crearPedido({
        contactoId: null,
        empresaId: null,
        almacenId: Number(v.almacenId),
        listaPrecioId: null,
        moneda: 'PEN',
        descuentoGlobalPct: Number(v.descuentoGlobalPct),
        observaciones: v.observaciones.trim() || null,
        lineas: [
          {
            varianteId: Number(v.varianteId),
            cantidad: Number(v.cantidad),
            precioUnitarioOpcional: null,
            descuentoPct: 0,
          },
        ],
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalCrear();
          this.mensajeExito.set(`Pedido ${res.codigoDocumento} creado.`);
          this.cargarPedidos();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo crear el pedido.'));
        },
      });
  }

  confirmarPedido(p: PedidoItem): void {
    this.mensajeError.set('');
    this.ventaApi
      .confirmarPedido(p.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.mensajeExito.set(`Pedido ${res.codigoDocumento} confirmado con stock reservado.`);
          this.cargarPedidos();
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo confirmar el pedido.')),
      });
  }

  entregarTodoPendiente(p: PedidoItem): void {
    const lineasPendientes = p.lineas
      .filter((l) => l.cantPendienteEntrega > 0)
      .map((l) => ({ pedidoLineaId: l.id, cantidadEntregar: l.cantPendienteEntrega }));
    if (lineasPendientes.length === 0) return;

    this.mensajeError.set('');
    this.ventaApi
      .registrarEntrega(p.id, { observaciones: 'Despacho completo desde panel', lineas: lineasPendientes })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.mensajeExito.set(`Entrega ${res.codigoDocumento} registrada (${res.estadoPedidoActualizado}).`);
          this.cargarPedidos();
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo registrar la entrega.')),
      });
  }

  cancelarPedido(p: PedidoItem): void {
    this.mensajeError.set('');
    this.ventaApi
      .cancelarPedido(p.id, 'Cancelado desde panel operativo')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.mensajeExito.set(`Pedido ${res.codigoDocumento} cancelado y reservas liberadas.`);
          this.cargarPedidos();
        },
        error: (err) => this.mensajeError.set(extraerMensajeError(err, 'No se pudo cancelar el pedido.')),
      });
  }
}
