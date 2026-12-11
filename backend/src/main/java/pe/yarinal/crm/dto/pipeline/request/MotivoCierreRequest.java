package pe.yarinal.crm.dto.pipeline.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.TipoMotivoCierre;

public record MotivoCierreRequest(
        @NotBlank(message = "El codigo del motivo es obligatorio.")
        @Size(max = 40)
        String codigo,
        @NotBlank(message = "El nombre del motivo es obligatorio.")
        @Size(max = 120)
        String nombre,
        @NotNull(message = "El tipo de motivo es obligatorio.")
        TipoMotivoCierre tipo,
        boolean activo
) {
}
