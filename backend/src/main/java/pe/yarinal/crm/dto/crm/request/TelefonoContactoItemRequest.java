package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TelefonoContactoItemRequest(
        @NotBlank(message = "El numero telefonico no puede estar vacio.")
        @Size(max = 30)
        String telefono,

        @Size(max = 30)
        String etiqueta,

        boolean principal
) {
}
