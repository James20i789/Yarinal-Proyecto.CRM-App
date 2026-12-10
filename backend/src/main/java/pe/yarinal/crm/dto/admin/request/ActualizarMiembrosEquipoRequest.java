package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ActualizarMiembrosEquipoRequest(
        @NotNull(message = "La lista de miembros del equipo es obligatoria.")
        List<@Valid EquipoMiembroItemRequest> miembros
) {
}
