package pe.yarinal.crm.dto.inventario;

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
import pe.yarinal.crm.entity.enums.EstadoConteoFisico;
import pe.yarinal.crm.entity.enums.TipoAlmacen;
import pe.yarinal.crm.entity.enums.TipoLoteSerie;
import pe.yarinal.crm.entity.enums.TipoMovimientoStock;
import pe.yarinal.crm.entity.enums.TipoUbicacion;

public final class InventarioDtos {

    private InventarioDtos() {
    }

    public record AlmacenRequest(
            @NotBlank @Size(max = 30) String codigo,
            @NotBlank @Size(max = 120) String nombre,
            @Size(max = 255) String direccion,
            @NotNull TipoAlmacen tipo,
            boolean activo
    ) {
    }

    public record AlmacenResponse(
            Long id,
            String codigo,
            String nombre,
            String direccion,
            TipoAlmacen tipo,
            boolean activo
    ) {
    }

    public record UbicacionRequest(
            @NotNull Long almacenId,
            @NotBlank @Size(max = 40) String codigo,
            @NotBlank @Size(max = 120) String nombre,
            @NotNull TipoUbicacion tipo,
            boolean activo
    ) {
    }

    public record UbicacionResponse(
            Long id,
            Long almacenId,
            String almacenCodigo,
            String codigo,
            String nombre,
            TipoUbicacion tipo,
            boolean activo
    ) {
    }

    public record LoteSerieRequest(
            @NotNull Long varianteId,
            @NotBlank @Size(max = 80) String codigo,
            @NotNull TipoLoteSerie tipo,
            LocalDate fechaFabricacion,
            LocalDate fechaVencimiento,
            boolean activo
    ) {
    }

    public record LoteSerieResponse(
            Long id,
            Long varianteId,
            String varianteSku,
            String codigo,
            TipoLoteSerie tipo,
            LocalDate fechaFabricacion,
            LocalDate fechaVencimiento,
            boolean activo
    ) {
    }

    public record ExistenciaResponse(
            Long id,
            Long varianteId,
            String sku,
            String productoNombre,
            String varianteNombre,
            Long almacenId,
            String almacenNombre,
            Long ubicacionId,
            String ubicacionCodigo,
            Long loteId,
            String loteCodigo,
            LocalDate loteVencimiento,
            BigDecimal cantFisica,
            BigDecimal cantReservada,
            BigDecimal cantDisponible,
            BigDecimal costoPromedio,
            BigDecimal valorizado
    ) {
    }

    public record MovimientoStockRequest(
            @NotNull TipoMovimientoStock tipo,
            @NotNull Long varianteId,
            Long ubicacionOrigenId,
            Long ubicacionDestinoId,
            Long loteId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidad,
            @DecimalMin("0.0000") BigDecimal costoUnitario,
            @NotBlank @Size(max = 255) String motivo,
            String docOrigenTipo,
            Long docOrigenId
    ) {
    }

    public record MovimientoStockResponse(
            Long id,
            TipoMovimientoStock tipo,
            Long varianteId,
            String sku,
            String varianteNombre,
            Long ubicacionOrigenId,
            String ubicacionOrigenCodigo,
            Long ubicacionDestinoId,
            String ubicacionDestinoCodigo,
            Long loteId,
            String loteCodigo,
            BigDecimal cantidad,
            BigDecimal costoUnitario,
            BigDecimal saldoResultante,
            String motivo,
            String docOrigenTipo,
            Long docOrigenId,
            String username,
            Instant fecha
    ) {
    }

    public record ReglaReabastecimientoRequest(
            @NotNull Long varianteId,
            @NotNull Long almacenId,
            @NotNull @DecimalMin("0.0000") BigDecimal stockMinimo,
            @NotNull @DecimalMin("0.0000") BigDecimal stockMaximo,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidadReorden,
            boolean activo
    ) {
    }

    public record AlertaReabastecimientoResponse(
            Long reglaId,
            Long varianteId,
            String sku,
            String varianteNombre,
            Long almacenId,
            String almacenNombre,
            BigDecimal stockDisponible,
            BigDecimal stockMinimo,
            BigDecimal stockMaximo,
            BigDecimal cantidadReorden,
            boolean alertaStockBajo
    ) {
    }

    public record ConteoLineaInput(
            @NotNull Long varianteId,
            @NotNull Long ubicacionId,
            Long loteId,
            @NotNull @DecimalMin("0.0000") BigDecimal cantContada
    ) {
    }

    public record ConteoFisicoRequest(
            @NotNull Long almacenId,
            @Size(max = 500) String observaciones,
            @NotEmpty @Valid List<ConteoLineaInput> lineas
    ) {
    }

    public record ConteoFisicoLineaResponse(
            Long id,
            Long varianteId,
            String sku,
            Long ubicacionId,
            String ubicacionCodigo,
            Long loteId,
            BigDecimal cantSistema,
            BigDecimal cantContada,
            BigDecimal diferencia
    ) {
    }

    public record ConteoFisicoResponse(
            Long id,
            String codigoDocumento,
            Long almacenId,
            String almacenNombre,
            EstadoConteoFisico estado,
            String observaciones,
            String aprobadoPorNombre,
            Instant fechaAprobacion,
            List<ConteoFisicoLineaResponse> lineas,
            Instant fechaCreacion
    ) {
    }

    public record ConciliacionKardexResponse(
            Long varianteId,
            String sku,
            BigDecimal sumaMovimientos,
            BigDecimal existenciaFisicaTotal,
            boolean conciliado
    ) {
    }
}
