package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record UsuarioCrearRequest(
        @NotBlank(message = "El username es obligatorio.")
        @Size(min = 3, max = 50, message = "El username debe tener entre 3 y 50 caracteres.")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "El username solo admite letras, numeros, punto, guion y guion bajo.")
        String username,

        @NotBlank(message = "El correo electronico es obligatorio.")
        @Email(message = "Formato de correo electronico invalido.")
        @Size(max = 150)
        String email,

        @NotBlank(message = "La contrasena inicial es obligatoria.")
        @Size(min = 8, max = 100, message = "La contrasena debe tener al menos 8 caracteres.")
        String password,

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
