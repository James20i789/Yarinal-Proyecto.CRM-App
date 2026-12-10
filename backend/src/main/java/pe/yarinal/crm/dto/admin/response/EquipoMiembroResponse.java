package pe.yarinal.crm.dto.admin.response;

import java.time.Instant;

public record EquipoMiembroResponse(
        Long usuarioId,
        String username,
        String nombreCompleto,
        boolean esLider,
        int orden,
        Instant fechaIngreso
) {
}
