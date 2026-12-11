package pe.yarinal.crm.dto.tarea.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.EstadoTarea;

public record CambioEstadoTareaRequest(
        @NotNull(message = "El estado es obligatorio.")
        EstadoTarea estado,
        @Size(max = 1000)
        String resultado
) {
}
