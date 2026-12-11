package pe.yarinal.crm.dto.catalogo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import pe.yarinal.crm.entity.enums.TipoProducto;

public final class CatalogoDtos {

    private CatalogoDtos() {
    }

    public record CategoriaRequest(
            @NotBlank @Size(max = 120) String nombre,
            Long padreId,
            boolean activo
    ) {
    }

    public record CategoriaResponse(
            Long id,
            String nombre,
            Long padreId,
            String ruta,
            boolean activo
    ) {
    }

    public record VarianteRequest(
            @NotBlank @Size(max = 50) String sku,
            @Size(max = 60) String codigoBarras,
            @NotBlank @Size(max = 180) String nombreVariante,
            Map<String, String> atributos,
            @NotNull @DecimalMin("0.00") BigDecimal precioVenta,
            @DecimalMin("0.0000") BigDecimal costoPromedio,
            boolean porDefecto,
            boolean activo
    ) {
    }

    public record VarianteResponse(
            Long id,
            Long productoId,
            String productoNombre,
            String sku,
            String codigoBarras,
            String nombreVariante,
            Map<String, String> atributos,
            BigDecimal precioVenta,
            BigDecimal costoPromedio,
            boolean porDefecto,
            boolean activo
    ) {
    }

    public record KitComponenteRequest(
            @NotNull Long componenteVarianteId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidad
    ) {
    }

    public record KitComponenteResponse(
            Long id,
            Long componenteVarianteId,
            String componenteSku,
            String componenteNombre,
            BigDecimal cantidad
    ) {
    }

    public record ProductoRequest(
            @NotBlank @Size(max = 180) String nombre,
            @Size(max = 1000) String descripcion,
            @NotNull Long categoriaId,
            @NotBlank @Size(max = 20) String unidadMedida,
            @NotNull TipoProducto tipo,
            boolean esKit,
            @NotNull Long impuestoId,
            @NotNull @DecimalMin("0.00") BigDecimal precioVenta,
            boolean ctrlLote,
            boolean ctrlSerie,
            boolean activo,
            @Valid List<VarianteRequest> variantes,
            @Valid List<KitComponenteRequest> componentesKit
    ) {
    }

    public record ProductoResponse(
            Long id,
            String nombre,
            String descripcion,
            Long categoriaId,
            String categoriaRuta,
            String unidadMedida,
            TipoProducto tipo,
            boolean esKit,
            Long impuestoId,
            String impuestoCodigo,
            BigDecimal impuestoTasa,
            BigDecimal precioVenta,
            boolean ctrlLote,
            boolean ctrlSerie,
            boolean activo,
            List<VarianteResponse> variantes,
            List<KitComponenteResponse> componentesKit,
            Instant fechaActualizacion
    ) {
    }

    public record FiltroProductoRequest(
            String q,
            Long categoriaId,
            TipoProducto tipo,
            Boolean esKit,
            Boolean activo,
            Integer page,
            Integer size,
            String sort
    ) {
    }

    public record ListaPrecioRequest(
            @NotBlank @Size(max = 40) String codigo,
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Size(max = 40) String segmento,
            @Size(min = 3, max = 3) String moneda,
            LocalDate vigenteDesde,
            LocalDate vigenteHasta,
            Integer prioridad,
            boolean activo
    ) {
    }

    public record ListaPrecioItemRequest(
            @NotNull Long varianteId,
            @NotNull @DecimalMin("0.0001") BigDecimal cantidadMinima,
            @DecimalMin("0.00") BigDecimal precioFijo,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal descuentoPorcentaje
    ) {
    }

    public record ListaPrecioItemResponse(
            Long id,
            Long listaPrecioId,
            Long varianteId,
            String varianteSku,
            String varianteNombre,
            BigDecimal cantidadMinima,
            BigDecimal precioFijo,
            BigDecimal descuentoPorcentaje
    ) {
    }

    public record ListaPrecioResponse(
            Long id,
            String codigo,
            String nombre,
            String segmento,
            String moneda,
            LocalDate vigenteDesde,
            LocalDate vigenteHasta,
            Integer prioridad,
            boolean activo,
            List<ListaPrecioItemResponse> items
    ) {
    }

    public record PrecioResueltoResponse(
            Long varianteId,
            String sku,
            Long listaPrecioId,
            String listaPrecioCodigo,
            BigDecimal cantidad,
            BigDecimal precioBase,
            BigDecimal descuentoAplicadoPorcentaje,
            BigDecimal precioUnitarioFinal,
            BigDecimal subtotalFinal
    ) {
    }
}
