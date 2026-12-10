package pe.yarinal.crm.dto.admin.response;

import java.time.Instant;
import java.util.Map;

public record AuditoriaResponse(
        Long id,
        String entidad,
        Long entidadId,
        String accion,
        Long usuarioId,
        String username,
        Instant fecha,
        Map<String, Object> cambios
) {
}
