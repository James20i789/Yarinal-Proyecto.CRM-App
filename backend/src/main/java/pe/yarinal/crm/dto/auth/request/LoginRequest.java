package pe.yarinal.crm.dto.auth.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "El nombre de usuario es obligatorio.")
        @Size(max = 50, message = "El usuario no debe exceder 50 caracteres.")
        String username,

        @NotBlank(message = "La contrasena es obligatoria.")
        @Size(max = 100, message = "La contrasena no debe exceder 100 caracteres.")
        String password
) {
}
