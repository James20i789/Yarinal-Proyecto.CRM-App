package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConsentimientoRequest(
        @NotBlank(message = "La finalidad del consentimiento es obligatoria.")
        @Size(max = 60)
        String finalidad,

        boolean otorgado,

        @NotBlank(message = "El canal de obtencion o revocacion es obligatorio.")
        @Size(max = 30)
        String canal,

        @Size(max = 255)
        String evidencia
) {
}
