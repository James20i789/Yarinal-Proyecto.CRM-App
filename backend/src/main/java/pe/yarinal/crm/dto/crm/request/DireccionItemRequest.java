package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DireccionItemRequest(
        @Size(max = 30)
        String tipo,

        @NotBlank(message = "La linea de direccion es obligatoria.")
        @Size(max = 255)
        String linea,

        @Size(max = 80)
        String ciudad,

        @Size(max = 80)
        String region,

        @Size(max = 60)
        String pais,

        @Size(max = 20)
        String codigoPostal,

        boolean principal
) {
}
