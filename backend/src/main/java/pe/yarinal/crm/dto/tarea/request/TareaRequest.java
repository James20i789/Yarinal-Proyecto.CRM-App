package pe.yarinal.crm.dto.tarea.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.PrioridadTarea;
import pe.yarinal.crm.entity.enums.TipoTarea;

public record TareaRequest(
        @NotBlank(message = "El titulo de la tarea es obligatorio.")
        @Size(max = 200)
        String titulo,
        @Size(max = 2000)
        String descripcion,
        @NotNull(message = "El tipo de tarea es obligatorio.")
        TipoTarea tipo,
        @NotNull(message = "La prioridad es obligatoria.")
        PrioridadTarea prioridad,
        @NotNull(message = "La fecha de vencimiento es obligatoria.")
        Instant fechaVencimiento,
        Instant recordatorioEn,
        EntidadActividad entidadTipo,
        Long entidadId,
        Long contactoId,
        Long empresaId,
        Long oportunidadId,
        Long responsableId
) {
}
