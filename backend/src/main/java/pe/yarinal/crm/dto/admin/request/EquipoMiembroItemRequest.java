package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EquipoMiembroItemRequest(
        @NotNull(message = "El identificador de usuario es obligatorio.")
        Long usuarioId,

        boolean esLider,

        @Min(value = 1, message = "El orden de turno debe ser mayor o igual a 1.")
        int orden
) {
}
