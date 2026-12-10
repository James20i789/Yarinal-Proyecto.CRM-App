package pe.yarinal.crm.dto.admin.response;

import java.time.Instant;
import java.util.List;

public record EquipoResponse(
        Long id,
        String nombre,
        String descripcion,
        boolean activo,
        Long ultimoAsignadoId,
        List<EquipoMiembroResponse> miembros,
        Instant fechaCreacion
) {
}
