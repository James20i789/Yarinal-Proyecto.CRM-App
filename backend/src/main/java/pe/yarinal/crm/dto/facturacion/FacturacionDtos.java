package pe.yarinal.crm.dto.facturacion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import pe.yarinal.crm.entity.enums.EstadoFactura;
import pe.yarinal.crm.entity.enums.MetodoPago;

public final class FacturacionDtos {

    private FacturacionDtos() {
    }

    public record EmitirFacturaLineaInput(
            @NotNull Long pedidoLineaId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidad
    ) {
    }

    public record EmitirFacturaRequest(
            @NotNull Long pedidoId,
            LocalDate fechaEmision,
            LocalDate fechaVencimiento,
            @Size(max = 1000) String observaciones,
            @Valid List<EmitirFacturaLineaInput> lineas
    ) {
    }

    public record FacturaLineaResponse(
            Long id,
            Long pedidoLineaId,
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

    public record FacturaResponse(
            Long id,
            String codigoDocumento,
            Long pedidoId,
            String pedidoCodigo,
            Long contactoId,
            String contactoNombre,
            Long empresaId,
            String empresaNombre,
            EstadoFactura estado,
            String moneda,
            LocalDate fechaEmision,
            LocalDate fechaVencimiento,
            BigDecimal subtotal,
            BigDecimal impuestoTotal,
            BigDecimal total,
            BigDecimal saldo,
            String observaciones,
            String motivoAnulacion,
            Instant fechaAnulacion,
            List<FacturaLineaResponse> lineas,
            Instant fechaCreacion
    ) {
    }

    public record PagoDetalleInput(
            @NotNull MetodoPago metodo,
            @NotNull @DecimalMin("0.01") BigDecimal monto,
            @Size(max = 100) String referencia
    ) {
    }

    public record RegistrarPagoRequest(
            @DecimalMin("0.01") BigDecimal montoAplicar,
            @Size(max = 500) String observaciones,
            @NotEmpty @Valid List<PagoDetalleInput> detalles
    ) {
    }

    public record PagoDetalleResponse(
            Long id,
            MetodoPago metodo,
            BigDecimal monto,
            String referencia
    ) {
    }

    public record PagoResponse(
            Long id,
            String codigoDocumento,
            Long facturaId,
            String facturaCodigo,
            EstadoFactura estadoFacturaActualizado,
            String moneda,
            BigDecimal montoAplicado,
            BigDecimal montoRecibido,
            BigDecimal vuelto,
            BigDecimal saldoRestanteFactura,
            boolean revertido,
            String observaciones,
            String username,
            Instant fechaPago,
            List<PagoDetalleResponse> detalles
    ) {
    }

    public record NotaCreditoRequest(
            @NotBlank @Size(max = 500) String motivo,
            @NotNull @DecimalMin("0.01") BigDecimal monto
    ) {
    }

    public record NotaCreditoResponse(
            Long id,
            String codigoDocumento,
            Long facturaId,
            String facturaCodigo,
            EstadoFactura estadoFacturaActualizado,
            String motivo,
            BigDecimal monto,
            BigDecimal saldoRestanteFactura,
            String moneda,
            String username,
            Instant fechaEmision
    ) {
    }

    public record AnularFacturaRequest(
            @NotBlank @Size(max = 500) String motivo,
            boolean revertirStock,
            Long ubicacionDevolucionId
    ) {
    }

    public record ItemAntiguedadResponse(
            Long facturaId,
            String codigoDocumento,
            String clienteNombre,
            LocalDate fechaEmision,
            LocalDate fechaVencimiento,
            long diasVencidos,
            String tramo,
            String moneda,
            BigDecimal total,
            BigDecimal saldo
    ) {
    }

    public record AntiguedadSaldosResponse(
            LocalDate fechaCorte,
            BigDecimal totalPorCobrar,
            BigDecimal tramo0a30,
            BigDecimal tramo31a60,
            BigDecimal tramo61a90,
            BigDecimal tramoMas90,
            List<ItemAntiguedadResponse> items
    ) {
    }
}
