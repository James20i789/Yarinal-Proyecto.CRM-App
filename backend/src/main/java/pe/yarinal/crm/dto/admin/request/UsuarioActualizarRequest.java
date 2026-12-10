package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record UsuarioActualizarRequest(
        @NotBlank(message = "El correo electronico es obligatorio.")
        @Email(message = "Formato de correo electronico invalido.")
        @Size(max = 150)
        String email,

        @NotBlank(message = "El nombre completo es obligatorio.")
        @Size(max = 150)
        String nombreCompleto,

        @Size(max = 30)
        String telefono,

        boolean activo,

        @NotEmpty(message = "Debe asignar al menos un rol al usuario.")
        Set<@NotBlank String> roles
) {
}
