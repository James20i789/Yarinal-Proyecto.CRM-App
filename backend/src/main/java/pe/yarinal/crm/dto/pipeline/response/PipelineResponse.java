package pe.yarinal.crm.dto.pipeline.response;

import java.time.Instant;
import java.util.List;

public record PipelineResponse(
        Long id,
        String nombre,
        String descripcion,
        boolean porDefecto,
        boolean activo,
        List<EtapaPipelineResponse> etapas,
        Instant fechaActualizacion
) {
}
