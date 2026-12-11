package pe.yarinal.crm.dto.compra;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import pe.yarinal.crm.entity.enums.EstadoOrdenCompra;

public final class CompraDtos {

    private CompraDtos() {
    }

    public record ProveedorRequest(
            @NotBlank @Size(max = 200) String razonSocial,
            @Size(max = 150) String nombreComercial,
            @NotBlank @Size(max = 20) String ruc,
            @Size(max = 150) String email,
            @Size(max = 30) String telefono,
            @Size(max = 255) String direccion,
            @Size(max = 120) String contactoNombre,
            @Min(0) Integer condicionPagoDias,
            boolean activo
    ) {
    }

    public record ProveedorResponse(
            Long id,
            String razonSocial,
            String nombreComercial,
            String ruc,
            String email,
            String telefono,
            String direccion,
            String contactoNombre,
            Integer condicionPagoDias,
            boolean activo
    ) {
    }

    public record OrdenCompraLineaInput(
            @NotNull Long varianteId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidad,
            @NotNull @DecimalMin("0.0000") BigDecimal costoUnitario
    ) {
    }

    public record OrdenCompraRequest(
            @NotNull Long proveedorId,
            @NotNull Long almacenDestinoId,
            @Size(min = 3, max = 3) String moneda,
            LocalDate fechaEsperada,
            @Size(max = 1000) String observaciones,
            @NotEmpty @Valid List<OrdenCompraLineaInput> lineas
    ) {
    }

    public record OrdenCompraLineaResponse(
            Long id,
            Long varianteId,
            String sku,
            String descripcion,
            BigDecimal cantidad,
            BigDecimal cantRecibida,
            BigDecimal cantPendiente,
            BigDecimal costoUnitario,
            BigDecimal tasaImpuesto,
            BigDecimal subtotal,
            BigDecimal impuestoMonto,
            BigDecimal totalLinea
    ) {
    }

    public record OrdenCompraResponse(
            Long id,
            String codigoDocumento,
            Long proveedorId,
            String proveedorRazonSocial,
            Long almacenDestinoId,
            String almacenDestinoNombre,
            EstadoOrdenCompra estado,
            String moneda,
            LocalDate fechaEmision,
            LocalDate fechaEsperada,
            BigDecimal subtotal,
            BigDecimal impuestoTotal,
            BigDecimal total,
            String observaciones,
            List<OrdenCompraLineaResponse> lineas,
            Instant fechaCreacion
    ) {
    }

    public record RecepcionLineaInput(
            @NotNull Long ordenCompraLineaId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidadRecibida,
            Long loteId
    ) {
    }

    public record RecepcionCompraRequest(
            @NotNull Long ubicacionDestinoId,
            @Size(max = 500) String observaciones,
            @NotEmpty @Valid List<RecepcionLineaInput> lineas
    ) {
    }

    public record RecepcionCompraResponse(
            Long id,
            String codigoDocumento,
            Long ordenCompraId,
            String ordenCompraCodigo,
            EstadoOrdenCompra estadoOrdenActualizado,
            Long ubicacionId,
            String ubicacionCodigo,
            String observaciones,
            String username,
            Instant fechaRecepcion
    ) {
    }

    public record DevolucionProveedorRequest(
            @NotNull Long varianteId,
            @NotNull Long ubicacionOrigenId,
            Long loteId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidad,
            @NotBlank @Size(max = 255) String motivo
    ) {
    }
}
