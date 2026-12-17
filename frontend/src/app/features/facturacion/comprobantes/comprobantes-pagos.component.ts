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
import { PedidoItem } from '../../../core/models/compra-venta.models';
import {
  EstadoFactura,
  FacturaItem,
  METODOS_PAGO,
  MetodoPago,
  NotaCreditoItem,
  PagoItem,
  calcularResumenPagoMixto,
  varianteEstadoFactura,
} from '../../../core/models/facturacion-postventa.models';
import { FacturacionApiService } from '../../../core/services/facturacion-api.service';
import { VentaApiService } from '../../../core/services/venta-api.service';
import { BadgeEstadoComponent } from '../../../shared/components/badge-estado/badge-estado.component';

interface LineaPagoEditable {
  metodo: MetodoPago;
  monto: number;
  referencia: string;
}

interface LineaFacturacionEditable {
  readonly pedidoLineaId: number;
  readonly sku: string;
  readonly descripcion: string;
  readonly maxCantidad: number;
  cantidad: number;
  incluir: boolean;
}

@Component({
  selector: 'app-comprobantes-pagos',
  imports: [ReactiveFormsModule, FormsModule, DatePipe, DecimalPipe, BadgeEstadoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="vista-fac">
      <div class="barra-superior panel-superficie">
        <div>
          <h2 class="titulo-sec">Comprobantes Internos (B001), Pagos Mixtos y Notas de Crédito</h2>
          <p class="dato-sec">
            Emisión total o parcial desde pedidos confirmados, cobro mixto con vuelto exacto en tiempo real y anulación atómica.
          </p>
        </div>
        @if (puedeCrear()) {
          <button type="button" class="btn btn-primario btn-sm" (click)="abrirModalEmitir()">
            + Emitir comprobante desde pedido
          </button>
        }
      </div>

      <div class="barra-filtros panel-superficie">
        <div class="campo-form campo-flex">
          <label for="buscar-fac">Buscar comprobante o cliente</label>
          <input
            id="buscar-fac"
            type="search"
            class="control-input"
            placeholder="B001-000001, cliente o pedido..."
            [ngModel]="busqueda()"
            (ngModelChange)="actualizarBusqueda($event)"
          />
        </div>
        <div class="campo-form">
          <label for="filtro-est-fac">Estado</label>
          <select
            id="filtro-est-fac"
            class="control-input"
            [ngModel]="filtroEstado()"
            (ngModelChange)="actualizarFiltroEstado($event)"
          >
            <option value="">Todos los estados</option>
            <option value="EMITIDA">EMITIDA</option>
            <option value="PAGADA_PARCIAL">PAGADA_PARCIAL</option>
            <option value="PAGADA">PAGADA</option>
            <option value="VENCIDA">VENCIDA</option>
            <option value="ANULADA">ANULADA</option>
          </select>
        </div>
      </div>

      @if (mensajeExito()) {
        <div class="alerta-banner alerta-exito" role="status">{{ mensajeExito() }}</div>
      }
      @if (mensajeError()) {
        <div class="alerta-banner alerta-error" role="alert">{{ mensajeError() }}</div>
      }

      @if (cargando()) {
        <div class="panel-superficie estado-vacio" role="status">Cargando comprobantes internos...</div>
      } @else if (facturasFiltradas().length === 0) {
        <div class="panel-superficie estado-vacio">No se encontraron comprobantes para los criterios actuales.</div>
      } @else {
        <div class="lista-docs">
          @for (f of facturasPaginadas(); track f.id) {
            <article class="panel-superficie tarjeta-doc">
              <header class="doc-cab">
                <div>
                  <code>{{ f.codigoDocumento }}</code> · Pedido <code>{{ f.pedidoCodigo }}</code>
                  <h3>{{ f.empresaNombre || f.contactoNombre || 'Cliente mostrador' }}</h3>
                  <div class="dato-sec">
                    Emisión: {{ f.fechaEmision }} · Vence: {{ f.fechaVencimiento }} ·
                    Subtotal: {{ f.moneda }} {{ f.subtotal | number:'1.2-2' }} ·
                    IGV: {{ f.moneda }} {{ f.impuestoTotal | number:'1.2-2' }} ·
                    <strong>Total: {{ f.moneda }} {{ f.total | number:'1.2-2' }}</strong> ·
                    <strong class="texto-saldo">Saldo: {{ f.moneda }} {{ f.saldo | number:'1.2-2' }}</strong>
                  </div>
                  @if (f.estado === 'ANULADA' && f.motivoAnulacion) {
                    <p class="nota-anulacion">
                      Anulada ({{ f.fechaAnulacion | date:'yyyy-MM-dd HH:mm' }}): {{ f.motivoAnulacion }}
                    </p>
                  }
                </div>

                <div class="acciones-barra">
                  <app-badge-estado [texto]="f.estado" [variante]="varianteEstado(f.estado)" />
                  <button
                    type="button"
                    class="btn btn-secundario btn-sm"
                    (click)="alternarDetalleCobranza(f)"
                  >
                    {{ facturaExpandidaId() === f.id ? 'Ocultar pagos/NC' : 'Ver pagos y NC' }}
                  </button>
                  @if (puedeCrear() && f.estado !== 'ANULADA' && f.estado !== 'PAGADA') {
                    <button
                      type="button"
                      class="btn btn-primario btn-sm"
                      (click)="abrirModalPago(f)"
                    >
                      Registrar pago
                    </button>
                    <button
                      type="button"
                      class="btn btn-secundario btn-sm"
                      (click)="abrirModalNotaCredito(f)"
                    >
                      Emitir NC
                    </button>
                  }
                  @if (puedeAnular() && f.estado !== 'ANULADA') {
                    <button
                      type="button"
                      class="btn btn-peligro btn-sm"
                      (click)="abrirModalAnular(f)"
                    >
                      Anular comprobante
                    </button>
                  }
                </div>
              </header>

              <div class="tabla-contenedor">
                <table class="tabla-datos">
                  <thead>
                    <tr>
                      <th>SKU / Descripción</th>
                      <th>Cant.</th>
                      <th>P. Unitario</th>
                      <th>Desc. %</th>
                      <th>Subtotal</th>
                      <th>IGV</th>
                      <th>Total línea</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (l of f.lineas; track l.id) {
                      <tr>
                        <td><code>{{ l.sku }}</code> — {{ l.descripcion }}</td>
                        <td>{{ l.cantidad | number:'1.0-4' }}</td>
                        <td>{{ f.moneda }} {{ l.precioUnitario | number:'1.2-2' }}</td>
                        <td>{{ l.descuentoPct | number:'1.0-2' }}%</td>
                        <td>{{ f.moneda }} {{ l.subtotal | number:'1.2-2' }}</td>
                        <td>{{ f.moneda }} {{ l.impuestoMonto | number:'1.2-2' }}</td>
                        <td><strong>{{ f.moneda }} {{ l.totalLinea | number:'1.2-2' }}</strong></td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>

              @if (facturaExpandidaId() === f.id) {
                <div class="panel-historial">
                  <div class="subpanel">
                    <h4>Pagos registrados ({{ pagosFacturaActual().length }})</h4>
                    @if (pagosFacturaActual().length === 0) {
                      <p class="dato-sec">Sin pagos registrados sobre este comprobante.</p>
                    } @else {
                      <ul class="lista-compacta">
                        @for (p of pagosFacturaActual(); track p.id) {
                          <li>
                            <div>
                              <code>{{ p.codigoDocumento }}</code> ·
                              Aplicado: <strong>{{ p.moneda }} {{ p.montoAplicado | number:'1.2-2' }}</strong> ·
                              Recibido: {{ p.moneda }} {{ p.montoRecibido | number:'1.2-2' }} ·
                              Vuelto: <strong>{{ p.moneda }} {{ p.vuelto | number:'1.2-2' }}</strong>
                              <span class="dato-sec">
                                ({{ formatDetallesPago(p) }})
                              </span>
                            </div>
                            <app-badge-estado
                              [texto]="p.revertido ? 'REVERTIDO' : 'ACTIVO'"
                              [variante]="p.revertido ? 'error' : 'exito'"
                            />
                          </li>
                        }
                      </ul>
                    }
                  </div>

                  <div class="subpanel">
                    <h4>Notas de crédito ({{ notasCreditoActual().length }})</h4>
                    @if (notasCreditoActual().length === 0) {
                      <p class="dato-sec">Sin notas de crédito emitidas.</p>
                    } @else {
                      <ul class="lista-compacta">
                        @for (nc of notasCreditoActual(); track nc.id) {
                          <li>
                            <div>
                              <code>{{ nc.codigoDocumento }}</code> ·
                              <strong>{{ nc.moneda }} {{ nc.monto | number:'1.2-2' }}</strong> —
                              {{ nc.motivo }}
                            </div>
                            <span class="dato-sec">{{ nc.fechaEmision | date:'yyyy-MM-dd HH:mm' }}</span>
                          </li>
                        }
                      </ul>
                    }
                  </div>
                </div>
              }
            </article>
          }
        </div>

        <div class="panel-superficie paginador">
          <span>
            Mostrando {{ facturasPaginadas().length }} de {{ facturasFiltradas().length }} comprobantes
            (Página {{ paginaActual() + 1 }} de {{ totalPaginas() }})
          </span>
          <div class="paginador-controles">
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="paginaActual() === 0"
              (click)="cambiarPagina(-1)"
            >
              Anterior
            </button>
            <button
              type="button"
              class="btn btn-secundario btn-sm"
              [disabled]="paginaActual() + 1 >= totalPaginas()"
              (click)="cambiarPagina(1)"
            >
              Siguiente
            </button>
          </div>
        </div>
      }

      <!-- Modal Emitir Comprobante desde Pedido -->
      <dialog #modalEmitir class="modal-nativo modal-ancho" (close)="errorModal.set('')">
        <form [formGroup]="formEmitir" (ngSubmit)="confirmarEmision()">
          <header class="modal-cabecera">
            <h3 class="modal-titulo">Emitir Comprobante Interno (B001) desde Pedido</h3>
            <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalEmitir()">Cerrar</button>
          </header>
          <div class="modal-cuerpo">
            @if (errorModal()) {
              <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
            }
            <div class="grilla-form">
              <div class="campo-form">
                <label for="ped-origen">Pedido confirmado o entregado</label>
                <select
                  id="ped-origen"
                  class="control-input"
                  formControlName="pedidoId"
                  (change)="alCambiarPedidoSeleccionado()"
                >
                  <option [ngValue]="0">-- Seleccione un pedido --</option>
                  @for (ped of pedidosFacturables(); track ped.id) {
                    <option [ngValue]="ped.id">
                      {{ ped.codigoDocumento }} — {{ ped.empresaRazonSocial || ped.contactoNombre || 'Cliente' }} ({{ ped.moneda }} {{ ped.total | number:'1.2-2' }})
                    </option>
                  }
                </select>
              </div>
              <div class="campo-form">
                <label for="fac-emision">Fecha de emisión</label>
                <input id="fac-emision" type="date" class="control-input" formControlName="fechaEmision" />
              </div>
              <div class="campo-form">
                <label for="fac-vencimiento">Fecha de vencimiento</label>
                <input id="fac-vencimiento" type="date" class="control-input" formControlName="fechaVencimiento" />
              </div>
            </div>

            <label class="check-linea">
              <input
                type="checkbox"
                [ngModel]="modoFacturacionParcial()"
                [ngModelOptions]="{ standalone: true }"
                (ngModelChange)="modoFacturacionParcial.set($event)"
              />
              Facturación parcial por línea (desmarcar para facturar todo el saldo pendiente del pedido)
            </label>

            @if (modoFacturacionParcial() && lineasFacturacionParcial().length > 0) {
              <div class="tabla-contenedor">
                <table class="tabla-datos">
                  <thead>
                    <tr>
                      <th>Facturar</th>
                      <th>SKU / Producto</th>
                      <th>Cant. pedido</th>
                      <th>Cant. a facturar</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (lf of lineasFacturacionParcial(); track lf.pedidoLineaId) {
                      <tr>
                        <td>
                          <input
                            type="checkbox"
                            [(ngModel)]="lf.incluir"
                            [ngModelOptions]="{ standalone: true }"
                          />
                        </td>
                        <td><code>{{ lf.sku }}</code> — {{ lf.descripcion }}</td>
                        <td>{{ lf.maxCantidad | number:'1.0-4' }}</td>
                        <td>
                          <input
                            type="number"
                            class="control-input input-corto"
                            step="0.01"
                            min="0.0001"
                            [max]="lf.maxCantidad"
                            [(ngModel)]="lf.cantidad"
                            [ngModelOptions]="{ standalone: true }"
                          />
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            }

            <div class="campo-form">
              <label for="fac-obs">Observaciones</label>
              <input id="fac-obs" type="text" class="control-input" formControlName="observaciones" />
            </div>
          </div>
          <footer class="modal-pie">
            <button type="button" class="btn btn-secundario" (click)="cerrarModalEmitir()">Cancelar</button>
            <button
              type="submit"
              class="btn btn-primario"
              [disabled]="guardando() || formEmitir.invalid || formEmitir.controls.pedidoId.value <= 0"
            >
              Emitir comprobante B001
            </button>
          </footer>
        </form>
      </dialog>

      <!-- Modal Registrar Pago Mixto con Vuelto Exacto en Tiempo Real -->
      <dialog #modalPago class="modal-nativo modal-ancho" (close)="errorModal.set('')">
        @if (facturaActiva(); as fac) {
          <form (ngSubmit)="confirmarPago()">
            <header class="modal-cabecera">
              <h3 class="modal-titulo">Registrar Pago Parcial o Mixto · {{ fac.codigoDocumento }}</h3>
              <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalPago()">Cerrar</button>
            </header>
            <div class="modal-cuerpo">
              @if (errorModal()) {
                <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
              }

              <div class="resumen-vuelto panel-superficie">
                <div>
                  <span class="dato-sec">Saldo pendiente</span>
                  <strong>{{ fac.moneda }} {{ fac.saldo | number:'1.2-2' }}</strong>
                </div>
                <div>
                  <span class="dato-sec">Total recibido</span>
                  <strong>{{ fac.moneda }} {{ resumenPago().montoRecibido | number:'1.2-2' }}</strong>
                </div>
                <div>
                  <span class="dato-sec">Monto a aplicar</span>
                  <strong>{{ fac.moneda }} {{ resumenPago().montoAplicado | number:'1.2-2' }}</strong>
                </div>
                <div class="caja-vuelto">
                  <span class="dato-sec">Vuelto exacto</span>
                  <strong class="monto-vuelto" data-testid="vuelto-tiempo-real">
                    {{ fac.moneda }} {{ resumenPago().vueltoExacto | number:'1.2-2' }}
                  </strong>
                </div>
                <div>
                  <span class="dato-sec">Saldo restante est.</span>
                  <strong>{{ fac.moneda }} {{ resumenPago().saldoRestanteEstimado | number:'1.2-2' }}</strong>
                </div>
              </div>

              @if (resumenPago().sobrepagoElectronicoInvalido) {
                <div class="alerta-banner alerta-error" role="alert">
                  Los medios electrónicos (tarjeta, transferencia o QR) no pueden superar el monto aplicado para generar vuelto en efectivo.
                </div>
              }

              <div class="lineas-pago">
                <div class="cab-lineas-pago">
                  <strong>Medios de pago combinados</strong>
                  <button type="button" class="btn btn-secundario btn-sm" (click)="agregarLineaPago()">
                    + Agregar medio de pago
                  </button>
                </div>

                @for (lp of lineasPago(); track $index) {
                  <div class="fila-pago">
                    <select
                      class="control-input"
                      aria-label="Método de pago"
                      [ngModel]="lp.metodo"
                      [ngModelOptions]="{ standalone: true }"
                      (ngModelChange)="actualizarLineaPago($index, 'metodo', $event)"
                    >
                      @for (m of metodosPago; track m) {
                        <option [value]="m">{{ m }}</option>
                      }
                    </select>
                    <input
                      type="number"
                      class="control-input"
                      aria-label="Monto recibido"
                      step="0.01"
                      min="0.01"
                      [ngModel]="lp.monto"
                      [ngModelOptions]="{ standalone: true }"
                      (ngModelChange)="actualizarLineaPago($index, 'monto', $event)"
                    />
                    <input
                      type="text"
                      class="control-input"
                      placeholder="Referencia (POS, operación, QR...)"
                      [ngModel]="lp.referencia"
                      [ngModelOptions]="{ standalone: true }"
                      (ngModelChange)="actualizarLineaPago($index, 'referencia', $event)"
                    />
                    @if (lineasPago().length > 1) {
                      <button
                        type="button"
                        class="btn btn-peligro btn-sm"
                        (click)="quitarLineaPago($index)"
                      >
                        Quitar
                      </button>
                    }
                  </div>
                }
              </div>

              <div class="grilla-form">
                <div class="campo-form">
                  <label for="pago-aplicar-manual">Monto específico a aplicar (opcional)</label>
                  <input
                    id="pago-aplicar-manual"
                    type="number"
                    step="0.01"
                    min="0"
                    class="control-input"
                    placeholder="Dejar en 0 para aplicar automático hasta cubrir saldo"
                    [ngModel]="montoAplicarManual()"
                    [ngModelOptions]="{ standalone: true }"
                    (ngModelChange)="montoAplicarManual.set(Number($event) || 0)"
                  />
                </div>
                <div class="campo-form">
                  <label for="pago-obs">Observaciones del cobro</label>
                  <input
                    id="pago-obs"
                    type="text"
                    class="control-input"
                    [ngModel]="observacionesPago()"
                    [ngModelOptions]="{ standalone: true }"
                    (ngModelChange)="observacionesPago.set($event)"
                  />
                </div>
              </div>
            </div>
            <footer class="modal-pie">
              <button type="button" class="btn btn-secundario" (click)="cerrarModalPago()">Cancelar</button>
              <button
                type="submit"
                class="btn btn-primario"
                [disabled]="
                  guardando() ||
                  resumenPago().montoAplicado <= 0 ||
                  resumenPago().sobrepagoElectronicoInvalido
                "
              >
                Confirmar pago ({{ fac.moneda }} {{ resumenPago().montoAplicado | number:'1.2-2' }})
              </button>
            </footer>
          </form>
        }
      </dialog>

      <!-- Modal Emitir Nota de Crédito -->
      <dialog #modalNc class="modal-nativo" (close)="errorModal.set('')">
        @if (facturaActiva(); as fac) {
          <form [formGroup]="formNotaCredito" (ngSubmit)="confirmarNotaCredito()">
            <header class="modal-cabecera">
              <h3 class="modal-titulo">Emitir Nota de Crédito (NC01) · {{ fac.codigoDocumento }}</h3>
              <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalNc()">Cerrar</button>
            </header>
            <div class="modal-cuerpo">
              @if (errorModal()) {
                <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
              }
              <p class="dato-sec">
                Saldo pendiente actual del comprobante: <strong>{{ fac.moneda }} {{ fac.saldo | number:'1.2-2' }}</strong>
              </p>
              <div class="campo-form">
                <label for="nc-monto">Monto a acreditar ({{ fac.moneda }})</label>
                <input
                  id="nc-monto"
                  type="number"
                  step="0.01"
                  min="0.01"
                  [max]="fac.saldo"
                  class="control-input"
                  formControlName="monto"
                />
              </div>
              <div class="campo-form">
                <label for="nc-motivo">Motivo de la nota de crédito</label>
                <input id="nc-motivo" type="text" class="control-input" formControlName="motivo" />
              </div>
            </div>
            <footer class="modal-pie">
              <button type="button" class="btn btn-secundario" (click)="cerrarModalNc()">Cancelar</button>
              <button
                type="submit"
                class="btn btn-primario"
                [disabled]="guardando() || formNotaCredito.invalid"
              >
                Emitir nota de crédito
              </button>
            </footer>
          </form>
        }
      </dialog>

      <!-- Modal Anulación Atómica con Confirmación Explícita -->
      <dialog #modalAnular class="modal-nativo" (close)="errorModal.set('')">
        @if (facturaActiva(); as fac) {
          <form (ngSubmit)="confirmarAnulacion()">
            <header class="modal-cabecera">
              <h3 class="modal-titulo">Anulación Atómica · {{ fac.codigoDocumento }}</h3>
              <button type="button" class="btn btn-secundario btn-sm" (click)="cerrarModalAnular()">Cerrar</button>
            </header>
            <div class="modal-cuerpo">
              @if (errorModal()) {
                <div class="alerta-banner alerta-error" role="alert">{{ errorModal() }}</div>
              }
              <div class="alerta-banner alerta-error">
                <strong>Acción transaccional irreversible:</strong> se marcarán todos los pagos activos como
                <code>REVERTIDO</code>, se liberará la cantidad facturada en el pedido
                <code>{{ fac.pedidoCodigo }}</code> y el comprobante pasará a <code>ANULADA</code> con saldo 0.00.
              </div>
              <div class="campo-form">
                <label for="anu-motivo">Motivo obligatorio de anulación</label>
                <input
                  id="anu-motivo"
                  type="text"
                  class="control-input"
                  placeholder="Ej. Devolución total de mercadería o error en emisión"
                  [ngModel]="motivoAnulacion()"
                  [ngModelOptions]="{ standalone: true }"
                  (ngModelChange)="motivoAnulacion.set($event)"
                />
              </div>
              <label class="check-linea">
                <input
                  type="checkbox"
                  [ngModel]="revertirStockAnulacion()"
                  [ngModelOptions]="{ standalone: true }"
                  (ngModelChange)="revertirStockAnulacion.set($event)"
                />
                Revertir también el stock entregado al almacén mediante movimiento inmutable DEVOLUCION
              </label>
              <label class="check-linea">
                <input
                  type="checkbox"
                  [ngModel]="confirmacionAnulacionExplicita()"
                  [ngModelOptions]="{ standalone: true }"
                  (ngModelChange)="confirmacionAnulacionExplicita.set($event)"
                />
                Confirmo explícitamente la anulación atómica de {{ fac.codigoDocumento }}
              </label>
            </div>
            <footer class="modal-pie">
              <button type="button" class="btn btn-secundario" (click)="cerrarModalAnular()">Cancelar</button>
              <button
                type="submit"
                class="btn btn-peligro"
                [disabled]="
                  guardando() ||
                  !motivoAnulacion().trim() ||
                  !confirmacionAnulacionExplicita()
                "
              >
                Confirmar anulación atómica
              </button>
            </footer>
          </form>
        }
      </dialog>
    </div>
  `,
  styles: `
    .vista-fac { display: flex; flex-direction: column; gap: var(--esp-4); }
    .barra-superior { display: flex; justify-content: space-between; align-items: safe center; flex-wrap: wrap; gap: var(--esp-3); padding: var(--esp-4); }
    .titulo-sec { margin: 0 0 var(--esp-1); font-size: var(--fs-lg); }
    .campo-flex { flex: 1 1 260px; }
    .lista-docs { display: flex; flex-direction: column; gap: var(--esp-4); }
    .tarjeta-doc { padding: var(--esp-4); display: flex; flex-direction: column; gap: var(--esp-3); }
    .doc-cab { display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: var(--esp-3); }
    .doc-cab h3 { margin: var(--esp-1) 0; font-size: var(--fs-base); }
    .acciones-barra { display: flex; flex-wrap: wrap; align-items: safe center; gap: var(--esp-2); }
    .dato-sec { font-size: var(--fs-xs); color: var(--color-texto-3); margin: 0; }
    .texto-saldo { color: var(--color-primario-700); }
    .nota-anulacion { margin: var(--esp-1) 0 0; font-size: var(--fs-xs); color: var(--color-error); font-weight: 600; }
    .panel-historial { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: var(--esp-3); padding: var(--esp-3); background-color: var(--color-fondo); border-radius: var(--radio-md); border: 1px solid var(--color-borde); }
    .subpanel h4 { margin: 0 0 var(--esp-2); font-size: var(--fs-sm); }
    .lista-compacta { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--esp-2); font-size: var(--fs-xs); }
    .lista-compacta li { display: flex; justify-content: space-between; align-items: safe center; gap: var(--esp-2); padding: var(--esp-2); background: var(--color-superficie); border-radius: var(--radio-sm); border: 1px solid var(--color-borde); }
    .resumen-vuelto { display: grid; grid-template-columns: repeat(auto-fit, minmax(135px, 1fr)); gap: var(--esp-3); padding: var(--esp-3); background-color: var(--color-superficie-alt); }
    .resumen-vuelto > div { display: flex; flex-direction: column; gap: 2px; }
    .caja-vuelto { padding: var(--esp-2); border-radius: var(--radio-md); background-color: var(--color-primario-suave); }
    .monto-vuelto { font-size: var(--fs-lg); color: var(--color-primario-700); }
    .lineas-pago { display: flex; flex-direction: column; gap: var(--esp-2); }
    .cab-lineas-pago { display: flex; justify-content: space-between; align-items: safe center; }
    .fila-pago { display: grid; grid-template-columns: 165px 130px minmax(160px, 1fr) auto; gap: var(--esp-2); align-items: center; }
    .input-corto { max-inline-size: 130px; }
    @media (max-width: 680px) {
      .fila-pago { grid-template-columns: 1fr; }
    }
  `,
})
export class ComprobantesPagosComponent implements OnInit {
  private readonly facturacionApi = inject(FacturacionApiService);
  private readonly ventaApi = inject(VentaApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  private readonly modalEmitirRef = viewChild<ElementRef<HTMLDialogElement>>('modalEmitir');
  private readonly modalPagoRef = viewChild<ElementRef<HTMLDialogElement>>('modalPago');
  private readonly modalNcRef = viewChild<ElementRef<HTMLDialogElement>>('modalNc');
  private readonly modalAnularRef = viewChild<ElementRef<HTMLDialogElement>>('modalAnular');

  protected readonly Number = Number;
  readonly metodosPago = METODOS_PAGO;
  readonly varianteEstado = varianteEstadoFactura;

  readonly puedeCrear = computed(() => this.authService.tienePermiso('FACTURACION:CREAR'));
  readonly puedeAnular = computed(() => this.authService.tienePermiso('FACTURACION:ELIMINAR'));

  readonly facturas = signal<readonly FacturaItem[]>([]);
  readonly pedidos = signal<readonly PedidoItem[]>([]);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly mensajeExito = signal('');
  readonly mensajeError = signal('');
  readonly errorModal = signal('');

  readonly busqueda = signal('');
  readonly filtroEstado = signal<EstadoFactura | ''>('');
  readonly paginaActual = signal(0);
  readonly tamanoPagina = 6;

  readonly facturaActiva = signal<FacturaItem | null>(null);
  readonly facturaExpandidaId = signal<number | null>(null);
  readonly pagosFacturaActual = signal<readonly PagoItem[]>([]);
  readonly notasCreditoActual = signal<readonly NotaCreditoItem[]>([]);

  readonly modoFacturacionParcial = signal(false);
  readonly lineasFacturacionParcial = signal<LineaFacturacionEditable[]>([]);

  readonly lineasPago = signal<readonly LineaPagoEditable[]>([
    { metodo: 'EFECTIVO', monto: 0, referencia: '' },
  ]);
  readonly montoAplicarManual = signal<number>(0);
  readonly observacionesPago = signal('');

  readonly motivoAnulacion = signal('');
  readonly revertirStockAnulacion = signal(true);
  readonly confirmacionAnulacionExplicita = signal(false);

  readonly pedidosFacturables = computed(() =>
    this.pedidos().filter((p) => p.estado !== 'BORRADOR' && p.estado !== 'CANCELADO')
  );

  readonly facturasFiltradas = computed(() => {
    const q = this.busqueda().trim().toLowerCase();
    const est = this.filtroEstado();
    return this.facturas().filter((f) => {
      if (est && f.estado !== est) return false;
      if (!q) return true;
      const texto = `${f.codigoDocumento} ${f.pedidoCodigo} ${f.empresaNombre ?? ''} ${f.contactoNombre ?? ''}`.toLowerCase();
      return texto.includes(q);
    });
  });

  readonly totalPaginas = computed(() =>
    Math.max(1, Math.ceil(this.facturasFiltradas().length / this.tamanoPagina))
  );

  readonly facturasPaginadas = computed(() => {
    const ini = this.paginaActual() * this.tamanoPagina;
    return this.facturasFiltradas().slice(ini, ini + this.tamanoPagina);
  });

  readonly resumenPago = computed(() => {
    const fac = this.facturaActiva();
    return calcularResumenPagoMixto(
      fac ? fac.saldo : 0,
      this.lineasPago(),
      this.montoAplicarManual() > 0 ? this.montoAplicarManual() : null
    );
  });

  private readonly hoyIso = new Date().toISOString().slice(0, 10);
  private readonly vence30Iso = new Date(Date.now() + 30 * 86_400_000).toISOString().slice(0, 10);

  readonly formEmitir = this.fb.group({
    pedidoId: [0, [Validators.required, Validators.min(1)]],
    fechaEmision: [this.hoyIso, [Validators.required]],
    fechaVencimiento: [this.vence30Iso, [Validators.required]],
    observaciones: [''],
  });

  readonly formNotaCredito = this.fb.group({
    monto: [0, [Validators.required, Validators.min(0.01)]],
    motivo: ['', [Validators.required]],
  });

  ngOnInit(): void {
    this.cargarFacturas();
  }

  cargarFacturas(): void {
    this.cargando.set(true);
    this.mensajeError.set('');
    this.facturacionApi
      .listarFacturas()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.facturas.set(lista);
          this.cargando.set(false);
        },
        error: (err) => {
          this.cargando.set(false);
          this.mensajeError.set(extraerMensajeError(err, 'No se pudieron cargar los comprobantes.'));
        },
      });
  }

  actualizarBusqueda(valor: string): void {
    this.busqueda.set(valor);
    this.paginaActual.set(0);
  }

  actualizarFiltroEstado(estado: EstadoFactura | ''): void {
    this.filtroEstado.set(estado);
    this.paginaActual.set(0);
  }

  cambiarPagina(delta: number): void {
    const sig = this.paginaActual() + delta;
    if (sig >= 0 && sig < this.totalPaginas()) {
      this.paginaActual.set(sig);
    }
  }

  formatDetallesPago(p: PagoItem): string {
    return p.detalles.map((d) => `${d.metodo}: ${d.monto.toFixed(2)}`).join(' + ');
  }

  alternarDetalleCobranza(f: FacturaItem): void {
    if (this.facturaExpandidaId() === f.id) {
      this.facturaExpandidaId.set(null);
      return;
    }
    this.facturaExpandidaId.set(f.id);
    this.cargarHistorialFactura(f.id);
  }

  cargarHistorialFactura(facturaId: number): void {
    this.facturacionApi
      .listarPagos(facturaId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (lista) => this.pagosFacturaActual.set(lista) });
    this.facturacionApi
      .listarNotasCredito(facturaId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (lista) => this.notasCreditoActual.set(lista) });
  }

  abrirModalEmitir(): void {
    this.errorModal.set('');
    this.modoFacturacionParcial.set(false);
    this.lineasFacturacionParcial.set([]);
    this.formEmitir.reset({
      pedidoId: 0,
      fechaEmision: this.hoyIso,
      fechaVencimiento: this.vence30Iso,
      observaciones: '',
    });
    this.ventaApi
      .listarPedidos()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (lista) => this.pedidos.set(lista) });
    this.modalEmitirRef()?.nativeElement.showModal?.();
  }

  cerrarModalEmitir(): void {
    this.modalEmitirRef()?.nativeElement.close?.();
  }

  alCambiarPedidoSeleccionado(): void {
    const pedId = Number(this.formEmitir.controls.pedidoId.value);
    const ped = this.pedidos().find((p) => p.id === pedId);
    if (!ped) {
      this.lineasFacturacionParcial.set([]);
      return;
    }
    this.lineasFacturacionParcial.set(
      ped.lineas.map((l) => ({
        pedidoLineaId: l.id,
        sku: l.sku,
        descripcion: l.descripcion,
        maxCantidad: l.cantidad,
        cantidad: l.cantidad,
        incluir: true,
      }))
    );
  }

  confirmarEmision(): void {
    if (this.formEmitir.invalid) return;
    const v = this.formEmitir.getRawValue();
    const lineas = this.modoFacturacionParcial()
      ? this.lineasFacturacionParcial()
          .filter((l) => l.incluir && l.cantidad > 0)
          .map((l) => ({ pedidoLineaId: l.pedidoLineaId, cantidad: Number(l.cantidad) }))
      : [];

    if (this.modoFacturacionParcial() && lineas.length === 0) {
      this.errorModal.set('Seleccione al menos una línea con cantidad válida para facturación parcial.');
      return;
    }

    this.guardando.set(true);
    this.facturacionApi
      .emitirFactura({
        pedidoId: Number(v.pedidoId),
        fechaEmision: v.fechaEmision || null,
        fechaVencimiento: v.fechaVencimiento || null,
        observaciones: v.observaciones.trim() || null,
        lineas,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (fac) => {
          this.guardando.set(false);
          this.cerrarModalEmitir();
          this.mensajeExito.set(`Comprobante ${fac.codigoDocumento} emitido por ${fac.moneda} ${fac.total.toFixed(2)}.`);
          this.cargarFacturas();
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo emitir el comprobante.'));
        },
      });
  }

  abrirModalPago(f: FacturaItem): void {
    this.errorModal.set('');
    this.facturaActiva.set(f);
    this.lineasPago.set([{ metodo: 'EFECTIVO', monto: f.saldo, referencia: '' }]);
    this.montoAplicarManual.set(0);
    this.observacionesPago.set('');
    this.modalPagoRef()?.nativeElement.showModal?.();
  }

  cerrarModalPago(): void {
    this.modalPagoRef()?.nativeElement.close?.();
  }

  agregarLineaPago(): void {
    this.lineasPago.update((actual) => [
      ...actual,
      { metodo: 'TARJETA', monto: 0, referencia: '' },
    ]);
  }

  quitarLineaPago(idx: number): void {
    this.lineasPago.update((actual) => actual.filter((_, i) => i !== idx));
  }

  actualizarLineaPago(
    idx: number,
    campo: 'metodo' | 'monto' | 'referencia',
    valor: MetodoPago | number | string
  ): void {
    this.lineasPago.update((actual) =>
      actual.map((item, i) => {
        if (i !== idx) return item;
        if (campo === 'metodo') return { ...item, metodo: valor as MetodoPago };
        if (campo === 'monto') return { ...item, monto: Number(valor) || 0 };
        return { ...item, referencia: String(valor) };
      })
    );
  }

  confirmarPago(): void {
    const fac = this.facturaActiva();
    if (!fac) return;
    const resumen = this.resumenPago();
    if (resumen.montoAplicado <= 0 || resumen.sobrepagoElectronicoInvalido) return;

    this.guardando.set(true);
    this.facturacionApi
      .registrarPago(fac.id, {
        montoAplicar: this.montoAplicarManual() > 0 ? this.montoAplicarManual() : null,
        observaciones: this.observacionesPago().trim() || null,
        detalles: this.lineasPago()
          .filter((l) => l.monto > 0)
          .map((l) => ({
            metodo: l.metodo,
            monto: Number(l.monto),
            referencia: l.referencia.trim() || null,
          })),
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pago) => {
          this.guardando.set(false);
          this.cerrarModalPago();
          this.mensajeExito.set(
            `Pago ${pago.codigoDocumento} registrado. Aplicado: ${pago.moneda} ${pago.montoAplicado.toFixed(2)} · Vuelto exacto: ${pago.moneda} ${pago.vuelto.toFixed(2)}.`
          );
          this.cargarFacturas();
          if (this.facturaExpandidaId() === fac.id) {
            this.cargarHistorialFactura(fac.id);
          }
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo registrar el pago.'));
        },
      });
  }

  abrirModalNotaCredito(f: FacturaItem): void {
    this.errorModal.set('');
    this.facturaActiva.set(f);
    this.formNotaCredito.reset({ monto: f.saldo, motivo: '' });
    this.modalNcRef()?.nativeElement.showModal?.();
  }

  cerrarModalNc(): void {
    this.modalNcRef()?.nativeElement.close?.();
  }

  confirmarNotaCredito(): void {
    const fac = this.facturaActiva();
    if (!fac || this.formNotaCredito.invalid) return;
    const v = this.formNotaCredito.getRawValue();

    this.guardando.set(true);
    this.facturacionApi
      .emitirNotaCredito(fac.id, { monto: Number(v.monto), motivo: v.motivo.trim() })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (nc) => {
          this.guardando.set(false);
          this.cerrarModalNc();
          this.mensajeExito.set(
            `Nota de crédito ${nc.codigoDocumento} emitida por ${nc.moneda} ${nc.monto.toFixed(2)}.`
          );
          this.cargarFacturas();
          if (this.facturaExpandidaId() === fac.id) {
            this.cargarHistorialFactura(fac.id);
          }
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo emitir la nota de crédito.'));
        },
      });
  }

  abrirModalAnular(f: FacturaItem): void {
    this.errorModal.set('');
    this.facturaActiva.set(f);
    this.motivoAnulacion.set('');
    this.revertirStockAnulacion.set(true);
    this.confirmacionAnulacionExplicita.set(false);
    this.modalAnularRef()?.nativeElement.showModal?.();
  }

  cerrarModalAnular(): void {
    this.modalAnularRef()?.nativeElement.close?.();
  }

  confirmarAnulacion(): void {
    const fac = this.facturaActiva();
    if (!fac || !this.motivoAnulacion().trim() || !this.confirmacionAnulacionExplicita()) return;

    this.guardando.set(true);
    this.facturacionApi
      .anularFactura(fac.id, {
        motivo: this.motivoAnulacion().trim(),
        revertirStock: this.revertirStockAnulacion(),
        ubicacionDevolucionId: null,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.guardando.set(false);
          this.cerrarModalAnular();
          this.mensajeExito.set(
            `Comprobante ${res.codigoDocumento} anulado atómicamente (pagos y stock revertidos).`
          );
          this.cargarFacturas();
          if (this.facturaExpandidaId() === fac.id) {
            this.cargarHistorialFactura(fac.id);
          }
        },
        error: (err) => {
          this.guardando.set(false);
          this.errorModal.set(extraerMensajeError(err, 'No se pudo anular el comprobante.'));
        },
      });
  }
}
