package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailContactoItemRequest(
        @NotBlank(message = "El correo electronico no puede estar vacio.")
        @Email(message = "Formato de correo electronico invalido.")
        @Size(max = 150)
        String email,

        boolean principal
) {
}
