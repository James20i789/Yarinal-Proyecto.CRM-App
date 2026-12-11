package pe.yarinal.crm.dto.tarea.request;

import java.time.Instant;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EstadoTarea;
import pe.yarinal.crm.entity.enums.PrioridadTarea;
import pe.yarinal.crm.entity.enums.TipoTarea;

public record FiltroTareaRequest(
        String q,
        Long responsableId,
        EstadoTarea estado,
        PrioridadTarea prioridad,
        TipoTarea tipo,
        EntidadActividad entidadTipo,
        Long entidadId,
        Long oportunidadId,
        Instant vencimientoDesde,
        Instant vencimientoHasta,
        Boolean soloVencidas,
        Boolean archivado,
        Integer page,
        Integer size,
        String sort
) {
}
