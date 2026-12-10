package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotaTimelineRequest(
        @NotBlank(message = "El resumen de la nota es obligatorio.")
        @Size(max = 255)
        String resumen,

        @Size(max = 2000)
        String detalle
) {
}
