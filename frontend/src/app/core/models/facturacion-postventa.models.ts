export type EstadoFactura =
  | 'EMITIDA'
  | 'PAGADA_PARCIAL'
  | 'PAGADA'
  | 'VENCIDA'
  | 'ANULADA';

export type MetodoPago =
  | 'EFECTIVO'
  | 'TARJETA'
  | 'TRANSFERENCIA'
  | 'BILLETERA_QR';

export type PrioridadTicket = 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA';

export type EstadoTicket =
  | 'ABIERTO'
  | 'EN_PROCESO'
  | 'ESPERANDO_CLIENTE'
  | 'RESUELTO'
  | 'CERRADO';

export const METODOS_PAGO: readonly MetodoPago[] = [
  'EFECTIVO',
  'TARJETA',
  'TRANSFERENCIA',
  'BILLETERA_QR',
];

export const PRIORIDADES_TICKET: readonly PrioridadTicket[] = [
  'CRITICA',
  'ALTA',
  'MEDIA',
  'BAJA',
];

export const ESTADOS_TICKET: readonly EstadoTicket[] = [
  'ABIERTO',
  'EN_PROCESO',
  'ESPERANDO_CLIENTE',
  'RESUELTO',
  'CERRADO',
];

export function varianteEstadoFactura(
  estado: EstadoFactura
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'PAGADA':
      return 'exito';
    case 'PAGADA_PARCIAL':
      return 'info';
    case 'EMITIDA':
      return 'alerta';
    case 'VENCIDA':
    case 'ANULADA':
      return 'error';
  }
}

export function variantePrioridadTicket(
  prioridad: PrioridadTicket
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (prioridad) {
    case 'CRITICA':
      return 'error';
    case 'ALTA':
      return 'alerta';
    case 'MEDIA':
      return 'info';
    case 'BAJA':
      return 'neutro';
  }
}

export function varianteEstadoTicket(
  estado: EstadoTicket
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'RESUELTO':
      return 'exito';
    case 'EN_PROCESO':
      return 'info';
    case 'ABIERTO':
    case 'ESPERANDO_CLIENTE':
      return 'alerta';
    case 'CERRADO':
      return 'neutro';
  }
}

export interface ResumenCalculoPagoMixto {
  readonly montoRecibido: number;
  readonly montoEfectivo: number;
  readonly montoNoEfectivo: number;
  readonly montoAplicado: number;
  readonly vueltoExacto: number;
  readonly saldoRestanteEstimado: number;
  readonly sobrepagoElectronicoInvalido: boolean;
}

/**
 * Calcula en enteros de centavos el monto recibido, aplicado y vuelto exacto
 * evitando errores de punto flotante binario en tiempo real en el formulario.
 */
export function calcularResumenPagoMixto(
  saldoFactura: number,
  detalles: readonly { readonly metodo: MetodoPago; readonly monto: number }[],
  montoAplicarManual?: number | null
): ResumenCalculoPagoMixto {
  const saldoCts = Math.max(0, Math.round(saldoFactura * 100));
  let recibidoCts = 0;
  let efectivoCts = 0;
  let noEfectivoCts = 0;

  for (const d of detalles) {
    const mCts = Math.max(0, Math.round((Number(d.monto) || 0) * 100));
    recibidoCts += mCts;
    if (d.metodo === 'EFECTIVO') {
      efectivoCts += mCts;
    } else {
      noEfectivoCts += mCts;
    }
  }

  const manualCts =
    montoAplicarManual !== undefined && montoAplicarManual !== null && montoAplicarManual > 0
      ? Math.round(montoAplicarManual * 100)
      : null;

  const aplicadoCts =
    manualCts !== null
      ? Math.min(manualCts, saldoCts, recibidoCts)
      : Math.min(recibidoCts, saldoCts);

  const vueltoCts = Math.max(0, recibidoCts - aplicadoCts);
  const sobrepagoElectronicoInvalido = noEfectivoCts > aplicadoCts || vueltoCts > efectivoCts;
  const restanteCts = Math.max(0, saldoCts - aplicadoCts);

  return {
    montoRecibido: recibidoCts / 100,
    montoEfectivo: efectivoCts / 100,
    montoNoEfectivo: noEfectivoCts / 100,
    montoAplicado: aplicadoCts / 100,
    vueltoExacto: sobrepagoElectronicoInvalido ? 0 : vueltoCts / 100,
    saldoRestanteEstimado: restanteCts / 100,
    sobrepagoElectronicoInvalido,
  };
}

export interface EmitirFacturaLineaInput {
  readonly pedidoLineaId: number;
  readonly cantidad: number;
}

export interface EmitirFacturaRequest {
  readonly pedidoId: number;
  readonly fechaEmision: string | null;
  readonly fechaVencimiento: string | null;
  readonly observaciones: string | null;
  readonly lineas: readonly EmitirFacturaLineaInput[];
}

export interface FacturaLineaItem {
  readonly id: number;
  readonly pedidoLineaId: number;
  readonly varianteId: number;
  readonly sku: string;
  readonly descripcion: string;
  readonly cantidad: number;
  readonly precioUnitario: number;
  readonly descuentoPct: number;
  readonly tasaImpuesto: number;
  readonly subtotal: number;
  readonly impuestoMonto: number;
  readonly totalLinea: number;
}

export interface FacturaItem {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly pedidoId: number;
  readonly pedidoCodigo: string;
  readonly contactoId: number | null;
  readonly contactoNombre: string | null;
  readonly empresaId: number | null;
  readonly empresaNombre: string | null;
  readonly estado: EstadoFactura;
  readonly moneda: string;
  readonly fechaEmision: string;
  readonly fechaVencimiento: string;
  readonly subtotal: number;
  readonly impuestoTotal: number;
  readonly total: number;
  readonly saldo: number;
  readonly observaciones: string | null;
  readonly motivoAnulacion: string | null;
  readonly fechaAnulacion: string | null;
  readonly lineas: readonly FacturaLineaItem[];
  readonly fechaCreacion: string;
}

export interface PagoDetalleInput {
  readonly metodo: MetodoPago;
  readonly monto: number;
  readonly referencia: string | null;
}

export interface RegistrarPagoRequest {
  readonly montoAplicar: number | null;
  readonly observaciones: string | null;
  readonly detalles: readonly PagoDetalleInput[];
}

export interface PagoDetalleItem {
  readonly id: number;
  readonly metodo: MetodoPago;
  readonly monto: number;
  readonly referencia: string | null;
}

export interface PagoItem {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly facturaId: number;
  readonly facturaCodigo: string;
  readonly estadoFacturaActualizado: EstadoFactura;
  readonly moneda: string;
  readonly montoAplicado: number;
  readonly montoRecibido: number;
  readonly vuelto: number;
  readonly saldoRestanteFactura: number;
  readonly revertido: boolean;
  readonly observaciones: string | null;
  readonly username: string | null;
  readonly fechaPago: string;
  readonly detalles: readonly PagoDetalleItem[];
}

export interface NotaCreditoRequest {
  readonly motivo: string;
  readonly monto: number;
}

export interface NotaCreditoItem {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly facturaId: number;
  readonly facturaCodigo: string;
  readonly estadoFacturaActualizado: EstadoFactura;
  readonly motivo: string;
  readonly monto: number;
  readonly saldoRestanteFactura: number;
  readonly moneda: string;
  readonly username: string | null;
  readonly fechaEmision: string;
}

export interface AnularFacturaRequest {
  readonly motivo: string;
  readonly revertirStock: boolean;
  readonly ubicacionDevolucionId: number | null;
}

export interface ItemAntiguedadItem {
  readonly facturaId: number;
  readonly codigoDocumento: string;
  readonly clienteNombre: string;
  readonly fechaEmision: string;
  readonly fechaVencimiento: string;
  readonly diasVencidos: number;
  readonly tramo: '0-30' | '31-60' | '61-90' | '+90' | string;
  readonly moneda: string;
  readonly total: number;
  readonly saldo: number;
}

export interface AntiguedadSaldosResponse {
  readonly fechaCorte: string;
  readonly totalPorCobrar: number;
  readonly tramo0a30: number;
  readonly tramo31a60: number;
  readonly tramo61a90: number;
  readonly tramoMas90: number;
  readonly items: readonly ItemAntiguedadItem[];
}

export interface TicketRequest {
  readonly asunto: string;
  readonly descripcion: string | null;
  readonly categoria: string | null;
  readonly prioridad: PrioridadTicket;
  readonly contactoId: number | null;
  readonly empresaId: number | null;
  readonly pedidoId: number | null;
  readonly responsableId: number | null;
}

export interface CambioEstadoTicketRequest {
  readonly estado: EstadoTicket;
  readonly comentario: string | null;
}

export interface TicketItem {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly asunto: string;
  readonly descripcion: string | null;
  readonly categoria: string;
  readonly prioridad: PrioridadTicket;
  readonly estado: EstadoTicket;
  readonly contactoId: number | null;
  readonly contactoNombre: string | null;
  readonly empresaId: number | null;
  readonly empresaNombre: string | null;
  readonly pedidoId: number | null;
  readonly pedidoCodigo: string | null;
  readonly responsableId: number | null;
  readonly responsableNombre: string | null;
  readonly limiteRespuesta: string;
  readonly limiteResolucion: string;
  readonly primeraRespuestaEn: string | null;
  readonly resueltoEn: string | null;
  readonly cerradoEn: string | null;
  readonly slaPausado: boolean;
  readonly slaPausadoDesde: string | null;
  readonly slaPausaSegundos: number;
  readonly slaRespuestaVencido: boolean;
  readonly slaResolucionVencido: boolean;
  readonly resolucionDetalle: string | null;
  readonly fechaCreacion: string;
}
