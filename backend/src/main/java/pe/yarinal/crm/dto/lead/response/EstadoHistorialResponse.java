package pe.yarinal.crm.dto.lead.response;

import java.time.Instant;
import pe.yarinal.crm.entity.enums.EntidadEstadoHistorial;

public record EstadoHistorialResponse(
        Long id,
        EntidadEstadoHistorial entidadTipo,
        Long entidadId,
        String estadoAnterior,
        String estadoNuevo,
        String motivo,
        Long usuarioId,
        String username,
        Instant fechaCambio
) {
}
