export type DisparadorAutomatizacion =
  | 'LEAD_NUEVO'
  | 'OPORTUNIDAD_INACTIVA'
  | 'STOCK_BAJO'
  | 'FACTURA_VENCIDA';

export type ResultadoEjecucionRegla = 'EXITOSA' | 'OMITIDA' | 'ERROR';

export type EstadoEnvioCorreo = 'ENVIADO_SMTP' | 'REGISTRADO_LOCAL' | 'ERROR_SMTP';

export type TipoReporteCsv = 'COMERCIAL' | 'INVENTARIO' | 'COBRANZA';

export const DISPARADORES_AUTOMATIZACION: readonly DisparadorAutomatizacion[] = [
  'LEAD_NUEVO',
  'OPORTUNIDAD_INACTIVA',
  'STOCK_BAJO',
  'FACTURA_VENCIDA',
];

export interface PlantillaCorreoRequest {
  readonly codigo: string;
  readonly nombre: string;
  readonly asunto: string;
  readonly cuerpo: string;
  readonly variables: readonly string[];
  readonly activo: boolean;
}

export interface PlantillaCorreoItem {
  readonly id: number;
  readonly codigo: string;
  readonly nombre: string;
  readonly asunto: string;
  readonly cuerpo: string;
  readonly variables: readonly string[] | null;
  readonly activo: boolean;
  readonly fechaActualizacion: string;
}

export interface ReglaAutomatizacionRequest {
  readonly codigo: string;
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly disparador: DisparadorAutomatizacion;
  readonly condiciones: Readonly<Record<string, unknown>>;
  readonly acciones: Readonly<Record<string, unknown>>;
  readonly plantillaId: number | null;
  readonly activo: boolean;
}

export interface ReglaAutomatizacionItem {
  readonly id: number;
  readonly codigo: string;
  readonly nombre: string;
  readonly descripcion: string | null;
  readonly disparador: DisparadorAutomatizacion;
  readonly condiciones: Readonly<Record<string, unknown>> | null;
  readonly acciones: Readonly<Record<string, unknown>>;
  readonly plantillaId: number | null;
  readonly plantillaCodigo: string | null;
  readonly activo: boolean;
  readonly fechaActualizacion: string;
}

export interface ReglaEjecucionItem {
  readonly id: number;
  readonly reglaId: number;
  readonly reglaCodigo: string;
  readonly reglaNombre: string;
  readonly claveIdemp: string;
  readonly entidadTipo: string;
  readonly entidadId: number;
  readonly resultado: ResultadoEjecucionRegla;
  readonly detalle: string | null;
  readonly fechaEjecucion: string;
}

export interface EnvioCorreoLogItem {
  readonly id: number;
  readonly reglaEjecucionId: number | null;
  readonly plantillaId: number | null;
  readonly plantillaCodigo: string | null;
  readonly destinatario: string;
  readonly asuntoRenderizado: string;
  readonly cuerpoRenderizado: string;
  readonly estadoEnvio: EstadoEnvioCorreo;
  readonly detalleSmtp: string | null;
  readonly fechaRegistro: string;
}

export interface ResumenCicloAutomatizacion {
  readonly reglasEvaluadas: number;
  readonly nuevasEjecuciones: number;
  readonly ejecucionesOmitidasPorIdempotencia: number;
  readonly tareasGeneradas: number;
  readonly correosRegistrados: number;
  readonly ejecutadoEn: string;
}

// ==================== M12 REPORTES Y DASHBOARDS ====================

export interface KpisComerciales {
  readonly totalLeads: number;
  readonly leadsConvertidos: number;
  readonly tasaConversionLeadClientePct: number;
  readonly oportunidadesGanadas: number;
  readonly oportunidadesPerdidas: number;
  readonly winRatePct: number;
  readonly cicloVentaPromedioDias: number;
  readonly ventasConfirmadasTotal: number;
  readonly forecastPonderadoTotal: number;
}

export interface EmbudoEtapaItem {
  readonly etapaId: number;
  readonly etapaNombre: string;
  readonly orden: number;
  readonly probabilidadPct: number;
  readonly cantidadOportunidades: number;
  readonly montoTotal: number;
  readonly forecastPonderado: number;
}

export interface MotivoPerdidaItem {
  readonly codigo: string;
  readonly motivo: string;
  readonly cantidad: number;
  readonly montoPerdido: number;
}

export interface VentaPeriodoItem {
  readonly periodo: string;
  readonly cantidadPedidos: number;
  readonly montoTotal: number;
}

export interface VentaVendedorItem {
  readonly vendedorId: number;
  readonly vendedorNombre: string;
  readonly cantidadPedidos: number;
  readonly montoTotal: number;
}

export interface VentaProductoItem {
  readonly varianteId: number;
  readonly sku: string;
  readonly productoNombre: string;
  readonly cantidadVendida: number;
  readonly montoTotal: number;
}

export interface VentaCategoriaItem {
  readonly categoriaId: number;
  readonly categoriaNombre: string;
  readonly cantidadVendida: number;
  readonly montoTotal: number;
}

export interface VentaFuenteItem {
  readonly fuente: string;
  readonly cantidadPedidos: number;
  readonly montoTotal: number;
}

export interface DashboardComercialResponse {
  readonly desde: string;
  readonly hasta: string;
  readonly kpis: KpisComerciales;
  readonly embudoPorEtapa: readonly EmbudoEtapaItem[];
  readonly motivosPerdida: readonly MotivoPerdidaItem[];
  readonly ventasPorPeriodo: readonly VentaPeriodoItem[];
  readonly ventasPorVendedor: readonly VentaVendedorItem[];
  readonly ventasPorProducto: readonly VentaProductoItem[];
  readonly ventasPorCategoria: readonly VentaCategoriaItem[];
  readonly ventasPorFuente: readonly VentaFuenteItem[];
}

export interface KpisInventario {
  readonly stockValorizadoTotal: number;
  readonly totalUnidadesFisicas: number;
  readonly totalSkusConStockBajo: number;
  readonly totalProductosSinMovimiento: number;
}

export interface StockValorizadoAlmacenItem {
  readonly almacenId: number;
  readonly almacenCodigo: string;
  readonly almacenNombre: string;
  readonly unidadesFisicas: number;
  readonly unidadesDisponibles: number;
  readonly valorizadoTotal: number;
}

export interface RotacionProductoItem {
  readonly varianteId: number;
  readonly sku: string;
  readonly nombreVariante: string;
  readonly salidasPeriodo: number;
  readonly stockActual: number;
  readonly indiceRotacion: number;
}

export interface ProductoSinMovimientoItem {
  readonly varianteId: number;
  readonly sku: string;
  readonly nombreVariante: string;
  readonly stockActual: number;
  readonly valorizado: number;
}

export interface StockBajoReporteItem {
  readonly varianteId: number;
  readonly sku: string;
  readonly almacenNombre: string;
  readonly stockDisponible: number;
  readonly stockMinimo: number;
  readonly cantidadReorden: number;
}

export interface KardexResumenTipoItem {
  readonly tipoMovimiento: string;
  readonly cantidadMovimientos: number;
  readonly unidadesTotales: number;
}

export interface DashboardInventarioResponse {
  readonly desde: string;
  readonly hasta: string;
  readonly kpis: KpisInventario;
  readonly stockValorizadoPorAlmacen: readonly StockValorizadoAlmacenItem[];
  readonly rotacionInventario: readonly RotacionProductoItem[];
  readonly productosSinMovimiento: readonly ProductoSinMovimientoItem[];
  readonly alertasStockBajo: readonly StockBajoReporteItem[];
  readonly resumenKardexPorTipo: readonly KardexResumenTipoItem[];
}

export interface KpisCobranza {
  readonly fechaCorte: string;
  readonly totalPorCobrar: number;
  readonly tramo0a30: number;
  readonly tramo31a60: number;
  readonly tramo61a90: number;
  readonly tramoMas90: number;
  readonly totalCobradoPeriodo: number;
}

export interface CobroMetodoPagoItem {
  readonly metodoPago: string;
  readonly cantidadPagos: number;
  readonly montoRecibidoTotal: number;
}

export interface ActividadVendedorItem {
  readonly usuarioId: number;
  readonly username: string;
  readonly nombreCompleto: string;
  readonly actividadesRegistradas: number;
  readonly tareasCompletadas: number;
  readonly tareasPendientes: number;
}

export interface DashboardCobranzaResponse {
  readonly desde: string;
  readonly hasta: string;
  readonly kpis: KpisCobranza;
  readonly cobrosPorMetodoPago: readonly CobroMetodoPagoItem[];
  readonly actividadPorVendedor: readonly ActividadVendedorItem[];
}

export function previsualizarPlantillaTexto(
  textoBase: string,
  valoresEjemplo: Readonly<Record<string, string>>
): string {
  return textoBase.replace(/\{\{\s*([a-zA-Z0-9_]+)\s*}}/g, (_m, clave: string) => {
    return valoresEjemplo[clave] ?? `[${clave}]`;
  });
}
