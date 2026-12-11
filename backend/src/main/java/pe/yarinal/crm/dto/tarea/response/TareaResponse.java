package pe.yarinal.crm.dto.tarea.response;

import java.time.Instant;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EstadoTarea;
import pe.yarinal.crm.entity.enums.PrioridadTarea;
import pe.yarinal.crm.entity.enums.TipoTarea;

public record TareaResponse(
        Long id,
        String titulo,
        String descripcion,
        TipoTarea tipo,
        PrioridadTarea prioridad,
        EstadoTarea estado,
        Instant fechaVencimiento,
        Instant fechaCompletada,
        Instant recordatorioEn,
        boolean vencida,
        EntidadActividad entidadTipo,
        Long entidadId,
        Long contactoId,
        String contactoNombre,
        Long empresaId,
        String empresaRazonSocial,
        Long oportunidadId,
        String oportunidadNombre,
        Long responsableId,
        String responsableNombre,
        String resultado,
        boolean archivado,
        Instant fechaCreacion,
        Instant fechaActualizacion
) {
}
