export type TipoProducto = 'ALMACENABLE' | 'CONSUMIBLE' | 'SERVICIO';
export type TipoAlmacen = 'FISICO' | 'TRANSITO' | 'VIRTUAL';
export type TipoUbicacion = 'INTERNA' | 'RECEPCION' | 'DESPACHO' | 'MERMA';
export type TipoLoteSerie = 'LOTE' | 'SERIE';
export type TipoMovimientoStock = 'ENTRADA' | 'SALIDA' | 'TRANSFERENCIA' | 'AJUSTE' | 'DEVOLUCION';
export type EstadoConteoFisico = 'BORRADOR' | 'EN_CONTEO' | 'APROBADO' | 'CANCELADO';

export const TIPOS_PRODUCTO: readonly TipoProducto[] = ['ALMACENABLE', 'CONSUMIBLE', 'SERVICIO'];
export const TIPOS_MOVIMIENTO_STOCK: readonly TipoMovimientoStock[] = [
  'ENTRADA',
  'SALIDA',
  'TRANSFERENCIA',
  'AJUSTE',
  'DEVOLUCION',
];

export function varianteMovimientoStock(
  tipo: TipoMovimientoStock
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (tipo) {
    case 'ENTRADA':
    case 'DEVOLUCION':
      return 'exito';
    case 'SALIDA':
      return 'error';
    case 'TRANSFERENCIA':
      return 'info';
    case 'AJUSTE':
      return 'alerta';
  }
}

export function varianteEstadoConteo(
  estado: EstadoConteoFisico
): 'exito' | 'alerta' | 'error' | 'info' | 'neutro' {
  switch (estado) {
    case 'APROBADO':
      return 'exito';
    case 'EN_CONTEO':
      return 'info';
    case 'BORRADOR':
      return 'alerta';
    case 'CANCELADO':
      return 'error';
  }
}

export interface CategoriaItem {
  readonly id: number;
  readonly nombre: string;
  readonly padreId: number | null;
  readonly ruta: string;
  readonly activo: boolean;
}

export interface CategoriaRequest {
  readonly nombre: string;
  readonly padreId: number | null;
  readonly activo: boolean;
}

export interface VarianteItem {
  readonly id: number;
  readonly productoId: number;
  readonly productoNombre: string;
  readonly sku: string;
  readonly codigoBarras: string | null;
  readonly nombreVariante: string;
  readonly atributos: Readonly<Record<string, string>> | null;
  readonly precioVenta: number;
  readonly costoPromedio: number;
  readonly porDefecto: boolean;
  readonly activo: boolean;
}

export interface VarianteRequest {
  readonly sku: string;
  readonly codigoBarras: string | null;
  readonly nombreVariante: string;
  readonly atributos: Readonly<Record<string, string>> | null;
  readonly precioVenta: number;
  readonly costoPromedio: number | null;
  readonly porDefecto: boolean;
  readonly activo: boolean;
}

export interface KitComponenteItem {
  readonly id: number;
  readonly componenteVarianteId: number;
  readonly componenteSku: string;
  readonly componenteNombre: string;
  readonly cantidad: number;
}

export interface ProductoItem {
  readonly id: number;
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly categoriaId: number;
  readonly categoriaRuta: string;
  readonly unidadMedida: string;
  readonly tipo: TipoProducto;
  readonly esKit: boolean;
  readonly impuestoId: number;
  readonly impuestoCodigo: string;
  readonly impuestoTasa: number;
  readonly precioVenta: number;
  readonly ctrlLote: boolean;
  readonly ctrlSerie: boolean;
  readonly activo: boolean;
  readonly variantes: readonly VarianteItem[];
  readonly componentesKit: readonly KitComponenteItem[];
  readonly fechaActualizacion: string;
}

export interface ProductoRequest {
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly categoriaId: number;
  readonly unidadMedida: string;
  readonly tipo: TipoProducto;
  readonly esKit: boolean;
  readonly impuestoId: number;
  readonly precioVenta: number;
  readonly ctrlLote: boolean;
  readonly ctrlSerie: boolean;
  readonly activo: boolean;
  readonly variantes: readonly VarianteRequest[];
  readonly componentesKit: readonly { readonly componenteVarianteId: number; readonly cantidad: number }[];
}

export interface FiltroProductoRequest {
  readonly q?: string | null;
  readonly categoriaId?: number | null;
  readonly tipo?: TipoProducto | null;
  readonly esKit?: boolean | null;
  readonly activo?: boolean | null;
  readonly page?: number | null;
  readonly size?: number | null;
  readonly sort?: string | null;
}

export interface ListaPrecioItemEntry {
  readonly id: number;
  readonly listaPrecioId: number;
  readonly varianteId: number;
  readonly varianteSku: string;
  readonly varianteNombre: string;
  readonly cantidadMinima: number;
  readonly precioFijo: number | null;
  readonly descuentoPorcentaje: number | null;
}

export interface ListaPrecioItem {
  readonly id: number;
  readonly codigo: string;
  readonly nombre: string;
  readonly segmento: string;
  readonly moneda: string;
  readonly vigenteDesde: string | null;
  readonly vigenteHasta: string | null;
  readonly prioridad: number;
  readonly activo: boolean;
  readonly items: readonly ListaPrecioItemEntry[];
}

export interface ListaPrecioRequest {
  readonly codigo: string;
  readonly nombre: string;
  readonly segmento: string;
  readonly moneda: string;
  readonly vigenteDesde: string | null;
  readonly vigenteHasta: string | null;
  readonly prioridad: number;
  readonly activo: boolean;
}

export interface ListaPrecioItemRequest {
  readonly varianteId: number;
  readonly cantidadMinima: number;
  readonly precioFijo: number | null;
  readonly descuentoPorcentaje: number | null;
}

export interface PrecioResueltoResponse {
  readonly varianteId: number;
  readonly sku: string;
  readonly listaPrecioId: number | null;
  readonly listaPrecioCodigo: string | null;
  readonly cantidad: number;
  readonly precioBase: number;
  readonly descuentoAplicadoPorcentaje: number;
  readonly precioUnitarioFinal: number;
  readonly subtotalFinal: number;
}

export interface AlmacenItem {
  readonly id: number;
  readonly codigo: string;
  readonly nombre: string;
  readonly direccion: string | null;
  readonly tipo: TipoAlmacen;
  readonly activo: boolean;
}

export interface UbicacionItem {
  readonly id: number;
  readonly almacenId: number;
  readonly almacenCodigo: string;
  readonly codigo: string;
  readonly nombre: string;
  readonly tipo: TipoUbicacion;
  readonly activo: boolean;
}

export interface ExistenciaItem {
  readonly id: number;
  readonly varianteId: number;
  readonly sku: string;
  readonly productoNombre: string;
  readonly varianteNombre: string;
  readonly almacenId: number;
  readonly almacenNombre: string;
  readonly ubicacionId: number;
  readonly ubicacionCodigo: string;
  readonly loteId: number | null;
  readonly loteCodigo: string | null;
  readonly loteVencimiento: string | null;
  readonly cantFisica: number;
  readonly cantReservada: number;
  readonly cantDisponible: number;
  readonly costoPromedio: number;
  readonly valorizado: number;
}

export interface MovimientoStockRequest {
  readonly tipo: TipoMovimientoStock;
  readonly varianteId: number;
  readonly ubicacionOrigenId: number | null;
  readonly ubicacionDestinoId: number | null;
  readonly loteId: number | null;
  readonly cantidad: number;
  readonly costoUnitario: number | null;
  readonly motivo: string;
  readonly docOrigenTipo: string | null;
  readonly docOrigenId: number | null;
}

export interface MovimientoStockItem {
  readonly id: number;
  readonly tipo: TipoMovimientoStock;
  readonly varianteId: number;
  readonly sku: string;
  readonly varianteNombre: string;
  readonly ubicacionOrigenId: number | null;
  readonly ubicacionOrigenCodigo: string | null;
  readonly ubicacionDestinoId: number | null;
  readonly ubicacionDestinoCodigo: string | null;
  readonly loteId: number | null;
  readonly loteCodigo: string | null;
  readonly cantidad: number;
  readonly costoUnitario: number;
  readonly saldoResultante: number;
  readonly motivo: string;
  readonly docOrigenTipo: string | null;
  readonly docOrigenId: number | null;
  readonly username: string | null;
  readonly fecha: string;
}

export interface ConciliacionKardexResponse {
  readonly varianteId: number;
  readonly sku: string;
  readonly sumaMovimientos: number;
  readonly existenciaFisicaTotal: number;
  readonly conciliado: boolean;
}

export interface AlertaReabastecimientoItem {
  readonly reglaId: number;
  readonly varianteId: number;
  readonly sku: string;
  readonly varianteNombre: string;
  readonly almacenId: number;
  readonly almacenNombre: string;
  readonly stockDisponible: number;
  readonly stockMinimo: number;
  readonly stockMaximo: number;
  readonly cantidadReorden: number;
  readonly alertaStockBajo: boolean;
}

export interface ReglaReabastecimientoRequest {
  readonly varianteId: number;
  readonly almacenId: number;
  readonly stockMinimo: number;
  readonly stockMaximo: number;
  readonly cantidadReorden: number;
  readonly activo: boolean;
}

export interface ConteoFisicoLineaItem {
  readonly id: number;
  readonly varianteId: number;
  readonly sku: string;
  readonly ubicacionId: number;
  readonly ubicacionCodigo: string;
  readonly loteId: number | null;
  readonly cantSistema: number;
  readonly cantContada: number;
  readonly diferencia: number;
}

export interface ConteoFisicoItem {
  readonly id: number;
  readonly codigoDocumento: string;
  readonly almacenId: number;
  readonly almacenNombre: string;
  readonly estado: EstadoConteoFisico;
  readonly observaciones: string | null;
  readonly aprobadoPorNombre: string | null;
  readonly fechaAprobacion: string | null;
  readonly lineas: readonly ConteoFisicoLineaItem[];
  readonly fechaCreacion: string;
}

export interface ConteoFisicoRequest {
  readonly almacenId: number;
  readonly observaciones: string | null;
  readonly lineas: readonly {
    readonly varianteId: number;
    readonly ubicacionId: number;
    readonly loteId: number | null;
    readonly cantContada: number;
  }[];
}
