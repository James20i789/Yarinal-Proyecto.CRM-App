package pe.yarinal.crm.dto.tarea.request;

import jakarta.validation.constraints.Size;

public record CompletarTareaRequest(
        @Size(max = 1000)
        String resultado
) {
}
