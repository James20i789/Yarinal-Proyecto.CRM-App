package pe.yarinal.crm.dto.reporte;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ReporteDtos {

    private ReporteDtos() {
    }

    public enum TipoReporteCsv {
        COMERCIAL,
        INVENTARIO,
        COBRANZA
    }

    // ==================== 1. REPORTE COMERCIAL ====================

    public record KpisComercialesResponse(
            long totalLeads,
            long leadsConvertidos,
            BigDecimal tasaConversionLeadClientePct,
            long oportunidadesGanadas,
            long oportunidadesPerdidas,
            BigDecimal winRatePct,
            BigDecimal cicloVentaPromedioDias,
            BigDecimal ventasConfirmadasTotal,
            BigDecimal forecastPonderadoTotal
    ) {
    }

    public record EmbudoEtapaItem(
            Long etapaId,
            String etapaNombre,
            int orden,
            BigDecimal probabilidadPct,
            long cantidadOportunidades,
            BigDecimal montoTotal,
            BigDecimal forecastPonderado
    ) {
    }

    public record MotivoPerdidaItem(
            String codigo,
            String motivo,
            long cantidad,
            BigDecimal montoPerdido
    ) {
    }

    public record VentaPeriodoItem(
            String periodo,
            long cantidadPedidos,
            BigDecimal montoTotal
    ) {
    }

    public record VentaVendedorItem(
            Long vendedorId,
            String vendedorNombre,
            long cantidadPedidos,
            BigDecimal montoTotal
    ) {
    }

    public record VentaProductoItem(
            Long varianteId,
            String sku,
            String productoNombre,
            BigDecimal cantidadVendida,
            BigDecimal montoTotal
    ) {
    }

    public record VentaCategoriaItem(
            Long categoriaId,
            String categoriaNombre,
            BigDecimal cantidadVendida,
            BigDecimal montoTotal
    ) {
    }

    public record VentaFuenteItem(
            String fuente,
            long cantidadPedidos,
            BigDecimal montoTotal
    ) {
    }

    public record DashboardComercialResponse(
            LocalDate desde,
            LocalDate hasta,
            KpisComercialesResponse kpis,
            List<EmbudoEtapaItem> embudoPorEtapa,
            List<MotivoPerdidaItem> motivosPerdida,
            List<VentaPeriodoItem> ventasPorPeriodo,
            List<VentaVendedorItem> ventasPorVendedor,
            List<VentaProductoItem> ventasPorProducto,
            List<VentaCategoriaItem> ventasPorCategoria,
            List<VentaFuenteItem> ventasPorFuente
    ) {
    }

    // ==================== 2. REPORTE INVENTARIO ====================

    public record KpisInventarioResponse(
            BigDecimal stockValorizadoTotal,
            BigDecimal totalUnidadesFisicas,
            long totalSkusConStockBajo,
            long totalProductosSinMovimiento
    ) {
    }

    public record StockValorizadoAlmacenItem(
            Long almacenId,
            String almacenCodigo,
            String almacenNombre,
            BigDecimal unidadesFisicas,
            BigDecimal unidadesDisponibles,
            BigDecimal valorizadoTotal
    ) {
    }

    public record RotacionProductoItem(
            Long varianteId,
            String sku,
            String nombreVariante,
            BigDecimal salidasPeriodo,
            BigDecimal stockActual,
            BigDecimal indiceRotacion
    ) {
    }

    public record ProductoSinMovimientoItem(
            Long varianteId,
            String sku,
            String nombreVariante,
            BigDecimal stockActual,
            BigDecimal valorizado
    ) {
    }

    public record StockBajoReporteItem(
            Long varianteId,
            String sku,
            String almacenNombre,
            BigDecimal stockDisponible,
            BigDecimal stockMinimo,
            BigDecimal cantidadReorden
    ) {
    }

    public record KardexResumenTipoItem(
            String tipoMovimiento,
            long cantidadMovimientos,
            BigDecimal unidadesTotales
    ) {
    }

    public record DashboardInventarioResponse(
            LocalDate desde,
            LocalDate hasta,
            KpisInventarioResponse kpis,
            List<StockValorizadoAlmacenItem> stockValorizadoPorAlmacen,
            List<RotacionProductoItem> rotacionInventario,
            List<ProductoSinMovimientoItem> productosSinMovimiento,
            List<StockBajoReporteItem> alertasStockBajo,
            List<KardexResumenTipoItem> resumenKardexPorTipo
    ) {
    }

    // ==================== 3. REPORTE COBRANZA Y ACTIVIDAD ====================

    public record KpisCobranzaResponse(
            LocalDate fechaCorte,
            BigDecimal totalPorCobrar,
            BigDecimal tramo0a30,
            BigDecimal tramo31a60,
            BigDecimal tramo61a90,
            BigDecimal tramoMas90,
            BigDecimal totalCobradoPeriodo
    ) {
    }

    public record CobroMetodoPagoItem(
            String metodoPago,
            long cantidadPagos,
            BigDecimal montoRecibidoTotal
    ) {
    }

    public record ActividadVendedorItem(
            Long usuarioId,
            String username,
            String nombreCompleto,
            long actividadesRegistradas,
            long tareasCompletadas,
            long tareasPendientes
    ) {
    }

    public record DashboardCobranzaResponse(
            LocalDate desde,
            LocalDate hasta,
            KpisCobranzaResponse kpis,
            List<CobroMetodoPagoItem> cobrosPorMetodoPago,
            List<ActividadVendedorItem> actividadPorVendedor
    ) {
    }
}
