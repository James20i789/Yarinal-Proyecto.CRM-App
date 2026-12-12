export type EstadoOrdenCompra =
  | 'BORRADOR'
  | 'CONFIRMADA'
  | 'RECIBIDA_PARCIAL'
  | 'RECIBIDA'
  | 'CANCELADA';

export type EstadoCotizacion = 'BORRADOR' | 'ENVIADA' | 'ACEPTADA' | 'RECHAZADA' | 'VENCIDA';

export type EstadoPedido =
  | 'BORRADOR'
  | 'CONFIRMADO'
  | 'EN_PREPARACION'
  | 'ENTREGADO_PARCIAL'
  | 'ENTREGADO'
  | 'FACTURADO'
  | 'CANCELADO';

export function varianteEstadoOc(
  estado: EstadoOrdenCompra
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'RECIBIDA':
      return 'exito';
    case 'CONFIRMADA':
    case 'RECIBIDA_PARCIAL':
      return 'info';
    case 'BORRADOR':
      return 'alerta';
    case 'CANCELADA':
      return 'error';
  }
}

export function varianteEstadoCotizacion(
  estado: EstadoCotizacion
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'ACEPTADA':
      return 'exito';
    case 'ENVIADA':
      return 'info';
    case 'BORRADOR':
      return 'alerta';
    case 'RECHAZADA':
    case 'VENCIDA':
      return 'error';
  }
}

export function varianteEstadoPedido(
  estado: EstadoPedido
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'ENTREGADO':
    case 'FACTURADO':
      return 'exito';
    case 'CONFIRMADO':
    case 'EN_PREPARACION':
    case 'ENTREGADO_PARCIAL':
      return 'info';
    case 'BORRADOR':
      return 'alerta';
    case 'CANCELADO':
      return 'error';
  }
}

export interface ProveedorItem {
  readonly id: number;
  readonly razonSocial: string;
  readonly nombreComercial: string | null;
  readonly ruc: string;
  readonly email: string | null;
  readonly telefono: string | null;
  readonly direccion: string | null;
  readonly contactoNombre: string | null;
  readonly condicionPagoDias: number;
  readonly activo: boolean;
}

export interface ProveedorRequest {
  readonly razonSocial: string;
  readonly nombreComercial: string | null;
  readonly ruc: string;
  readonly email: string | null;
  readonly telefono: string | null;
  readonly direccion: string | null;
  readonly contactoNombre: string | null;
  readonly condicionPagoDias: number;
  readonly activo: boolean;
}

export interface OrdenCompraLineaItem {
  readonly id: number;
  readonly varianteId: number;
  readonly sku: string;
  readonly descripcion: string;
  readonly cantidad: number;
  readonly cantRecibida: number;
  readonly cantPendiente: number;
  readonly costoUnitario: number;
  readonly tasaImpuesto: number;
  readonly subtotal: number;
  readonly impuestoMonto: number;
  readonly totalLinea: number;
}

export interface OrdenCompraItem {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly proveedorId: number;
  readonly proveedorRazonSocial: string;
  readonly almacenDestinoId: number;
  readonly almacenDestinoNombre: string;
  readonly estado: EstadoOrdenCompra;
  readonly moneda: string;
  readonly fechaEmision: string;
  readonly fechaEsperada: string | null;
  readonly subtotal: number;
  readonly impuestoTotal: number;
  readonly total: number;
  readonly observaciones: string | null;
  readonly lineas: readonly OrdenCompraLineaItem[];
  readonly fechaCreacion: string;
}

export interface OrdenCompraRequest {
  readonly proveedorId: number;
  readonly almacenDestinoId: number;
  readonly moneda: string;
  readonly fechaEsperada: string | null;
  readonly observaciones: string | null;
  readonly lineas: readonly {
    readonly varianteId: number;
    readonly cantidad: number;
    readonly costoUnitario: number;
  }[];
}

export interface RecepcionCompraRequest {
  readonly ubicacionDestinoId: number;
  readonly observaciones: string | null;
  readonly lineas: readonly {
    readonly ordenCompraLineaId: number;
    readonly cantidadRecibida: number;
    readonly loteId: number | null;
  }[];
}

export interface RecepcionCompraResponse {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly ordenCompraId: number;
  readonly ordenCompraCodigo: string;
  readonly estadoOrdenActualizado: EstadoOrdenCompra;
  readonly ubicacionId: number;
  readonly ubicacionCodigo: string;
  readonly observaciones: string | null;
  readonly username: string | null;
  readonly fechaRecepcion: string;
}

export interface DevolucionProveedorRequest {
  readonly varianteId: number;
  readonly ubicacionOrigenId: number;
  readonly loteId: number | null;
  readonly cantidad: number;
  readonly motivo: string;
}

export interface LineaVentaInput {
  readonly varianteId: number;
  readonly cantidad: number;
  readonly precioUnitarioOpcional: number | null;
  readonly descuentoPct: number;
}

export interface CotizacionLineaItem {
  readonly id: number;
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

export interface CotizacionItem {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly versionDoc: number;
  readonly tokenPublico: string;
  readonly contactoId: number | null;
  readonly contactoNombre: string | null;
  readonly empresaId: number | null;
  readonly empresaRazonSocial: string | null;
  readonly oportunidadId: number | null;
  readonly listaPrecioId: number | null;
  readonly estado: EstadoCotizacion;
  readonly moneda: string;
  readonly fechaVigencia: string;
  readonly descuentoGlobalPct: number;
  readonly subtotal: number;
  readonly descuentoTotal: number;
  readonly impuestoTotal: number;
  readonly total: number;
  readonly propietarioNombre: string | null;
  readonly observaciones: string | null;
  readonly lineas: readonly CotizacionLineaItem[];
  readonly fechaCreacion: string;
}

export interface CotizacionRequest {
  readonly contactoId: number | null;
  readonly empresaId: number | null;
  readonly oportunidadId: number | null;
  readonly listaPrecioId: number | null;
  readonly moneda: string;
  readonly fechaVigencia: string;
  readonly descuentoGlobalPct: number;
  readonly observaciones: string | null;
  readonly lineas: readonly LineaVentaInput[];
}

export interface PedidoLineaItem {
  readonly id: number;
  readonly varianteId: number;
  readonly sku: string;
  readonly descripcion: string;
  readonly cantidad: number;
  readonly cantEntregada: number;
  readonly cantPendienteEntrega: number;
  readonly precioUnitario: number;
  readonly descuentoPct: number;
  readonly tasaImpuesto: number;
  readonly subtotal: number;
  readonly impuestoMonto: number;
  readonly totalLinea: number;
}

export interface PedidoItem {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly cotizacionId: number | null;
  readonly contactoId: number | null;
  readonly contactoNombre: string | null;
  readonly empresaId: number | null;
  readonly empresaRazonSocial: string | null;
  readonly almacenId: number;
  readonly almacenNombre: string;
  readonly estado: EstadoPedido;
  readonly moneda: string;
  readonly descuentoGlobalPct: number;
  readonly subtotal: number;
  readonly descuentoTotal: number;
  readonly impuestoTotal: number;
  readonly total: number;
  readonly propietarioNombre: string | null;
  readonly observaciones: string | null;
  readonly lineas: readonly PedidoLineaItem[];
  readonly fechaCreacion: string;
}

export interface PedidoRequest {
  readonly contactoId: number | null;
  readonly empresaId: number | null;
  readonly almacenId: number;
  readonly listaPrecioId: number | null;
  readonly moneda: string;
  readonly descuentoGlobalPct: number;
  readonly observaciones: string | null;
  readonly lineas: readonly LineaVentaInput[];
}

export interface EntregaVentaRequest {
  readonly observaciones: string | null;
  readonly lineas: readonly {
    readonly pedidoLineaId: number;
    readonly cantidadEntregar: number;
  }[];
}

export interface EntregaVentaResponse {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly pedidoId: number;
  readonly pedidoCodigo: string;
  readonly estadoPedidoActualizado: EstadoPedido;
  readonly observaciones: string | null;
  readonly username: string | null;
  readonly fechaEntrega: string;
}
