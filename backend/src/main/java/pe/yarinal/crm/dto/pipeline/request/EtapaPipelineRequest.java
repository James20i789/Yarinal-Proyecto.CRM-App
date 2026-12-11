package pe.yarinal.crm.dto.pipeline.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import pe.yarinal.crm.entity.enums.TipoEtapaPipeline;

public record EtapaPipelineRequest(
        @NotBlank(message = "El nombre de la etapa es obligatorio.")
        @Size(max = 100)
        String nombre,
        @NotNull(message = "El orden de la etapa es obligatorio.")
        @Min(value = 1, message = "El orden debe ser mayor o igual a 1.")
        Integer orden,
        @NotNull(message = "La probabilidad es obligatoria.")
        @DecimalMin(value = "0.00")
        @DecimalMax(value = "100.00")
        BigDecimal probabilidad,
        @NotNull(message = "El tipo de etapa es obligatorio.")
        TipoEtapaPipeline tipo,
        @Size(max = 20)
        String color,
        List<String> camposObligatorios,
        boolean activo
) {
}
