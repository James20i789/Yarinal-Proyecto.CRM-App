package pe.yarinal.crm.dto.crm.response;

import java.time.Instant;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

public record VistaGuardadaResponse(
        Long id,
        Long usuarioId,
        String usuarioUsername,
        EntidadPersonalizable entidad,
        String nombre,
        FiltroRequest filtro,
        boolean compartida,
        Instant fechaActualizacion
) {
}
