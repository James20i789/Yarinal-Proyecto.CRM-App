package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FusionRegistroRequest(
        @NotNull(message = "El identificador del registro secundario a absorber es obligatorio.")
        Long secundarioId,

        @Size(max = 255)
        String motivo
) {
}
