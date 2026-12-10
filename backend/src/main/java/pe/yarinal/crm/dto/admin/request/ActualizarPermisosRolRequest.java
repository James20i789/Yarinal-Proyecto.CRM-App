package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record ActualizarPermisosRolRequest(
        @NotNull(message = "La lista de codigos de permisos es obligatoria.")
        Set<@NotBlank String> permisos
) {
}
