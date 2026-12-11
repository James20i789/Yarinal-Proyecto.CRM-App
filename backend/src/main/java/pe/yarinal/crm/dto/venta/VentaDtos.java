package pe.yarinal.crm.dto.venta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import pe.yarinal.crm.entity.enums.EstadoCotizacion;
import pe.yarinal.crm.entity.enums.EstadoPedido;

public final class VentaDtos {

    private VentaDtos() {
    }

    public record LineaVentaInput(
            @NotNull Long varianteId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidad,
            @DecimalMin("0.00") BigDecimal precioUnitarioOpcional,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal descuentoPct
    ) {
    }

    public record CotizacionRequest(
            Long contactoId,
            Long empresaId,
            Long oportunidadId,
            Long listaPrecioId,
            @Size(min = 3, max = 3) String moneda,
            @NotNull LocalDate fechaVigencia,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal descuentoGlobalPct,
            @Size(max = 1000) String observaciones,
            @NotEmpty @Valid List<LineaVentaInput> lineas
    ) {
    }

    public record CotizacionLineaResponse(
            Long id,
            Long varianteId,
            String sku,
            String descripcion,
            BigDecimal cantidad,
            BigDecimal precioUnitario,
            BigDecimal descuentoPct,
            BigDecimal tasaImpuesto,
            BigDecimal subtotal,
            BigDecimal impuestoMonto,
            BigDecimal totalLinea
    ) {
    }

    public record CotizacionResponse(
            Long id,
            String codigoDocumento,
            Integer versionDoc,
            String tokenPublico,
            Long contactoId,
            String contactoNombre,
            Long empresaId,
            String empresaRazonSocial,
            Long oportunidadId,
            Long listaPrecioId,
            EstadoCotizacion estado,
            String moneda,
            LocalDate fechaVigencia,
            BigDecimal descuentoGlobalPct,
            BigDecimal subtotal,
            BigDecimal descuentoTotal,
            BigDecimal impuestoTotal,
            BigDecimal total,
            String propietarioNombre,
            String observaciones,
            List<CotizacionLineaResponse> lineas,
            Instant fechaCreacion
    ) {
    }

    public record PedidoRequest(
            Long contactoId,
            Long empresaId,
            @NotNull Long almacenId,
            Long listaPrecioId,
            @Size(min = 3, max = 3) String moneda,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal descuentoGlobalPct,
            @Size(max = 1000) String observaciones,
            @NotEmpty @Valid List<LineaVentaInput> lineas
    ) {
    }

    public record ConvertirCotizacionRequest(
            @NotNull Long almacenId,
            @Size(max = 1000) String observaciones
    ) {
    }

    public record PedidoLineaResponse(
            Long id,
            Long varianteId,
            String sku,
            String descripcion,
            BigDecimal cantidad,
            BigDecimal cantEntregada,
            BigDecimal cantPendienteEntrega,
            BigDecimal precioUnitario,
            BigDecimal descuentoPct,
            BigDecimal tasaImpuesto,
            BigDecimal subtotal,
            BigDecimal impuestoMonto,
            BigDecimal totalLinea
    ) {
    }

    public record PedidoResponse(
            Long id,
            String codigoDocumento,
            Long cotizacionId,
            Long contactoId,
            String contactoNombre,
            Long empresaId,
            String empresaRazonSocial,
            Long almacenId,
            String almacenNombre,
            EstadoPedido estado,
            String moneda,
            BigDecimal descuentoGlobalPct,
            BigDecimal subtotal,
            BigDecimal descuentoTotal,
            BigDecimal impuestoTotal,
            BigDecimal total,
            String propietarioNombre,
            String observaciones,
            List<PedidoLineaResponse> lineas,
            Instant fechaCreacion
    ) {
    }

    public record EntregaLineaInput(
            @NotNull Long pedidoLineaId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidadEntregar
    ) {
    }

    public record EntregaVentaRequest(
            @Size(max = 500) String observaciones,
            @NotEmpty @Valid List<EntregaLineaInput> lineas
    ) {
    }

    public record EntregaVentaResponse(
            Long id,
            String codigoDocumento,
            Long pedidoId,
            String pedidoCodigo,
            EstadoPedido estadoPedidoActualizado,
            String observaciones,
            String username,
            Instant fechaEntrega
    ) {
    }
}
