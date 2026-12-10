package pe.yarinal.crm.dto.crm.response;

import java.time.Instant;
import java.util.Map;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.TipoActividad;

public record ActividadTimelineResponse(
        Long id,
        TipoActividad tipo,
        EntidadActividad entidadTipo,
        Long entidadId,
        Long contactoId,
        Long empresaId,
        String resumen,
        String detalle,
        Map<String, Object> metadata,
        Long usuarioId,
        String username,
        Instant fechaEvento
) {
}
