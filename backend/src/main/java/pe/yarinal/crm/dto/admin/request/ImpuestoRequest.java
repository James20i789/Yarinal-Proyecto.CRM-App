package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import pe.yarinal.crm.entity.enums.TipoImpuesto;

public record ImpuestoRequest(
        @NotBlank(message = "El codigo de impuesto es obligatorio.")
        @Size(max = 20)
        String codigo,

        @NotBlank(message = "El nombre del impuesto es obligatorio.")
        @Size(max = 80)
        String nombre,

        @NotNull(message = "La tasa porcentual es obligatoria.")
        @DecimalMin(value = "0.00", message = "La tasa no puede ser negativa.")
        @DecimalMax(value = "100.00", message = "La tasa no puede superar 100.00.")
        BigDecimal tasa,

        @NotNull(message = "El tipo de impuesto es obligatorio.")
        TipoImpuesto tipo,

        boolean porDefecto,

        boolean activo
) {
}
