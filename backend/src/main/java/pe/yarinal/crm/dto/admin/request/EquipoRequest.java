package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EquipoRequest(
        @NotBlank(message = "El nombre del equipo es obligatorio.")
        @Size(max = 80)
        String nombre,

        @Size(max = 255)
        String descripcion,

        boolean activo
) {
}
