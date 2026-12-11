package pe.yarinal.crm.dto.pipeline.response;

import java.math.BigDecimal;
import java.util.List;
import pe.yarinal.crm.entity.enums.TipoEtapaPipeline;

public record EtapaPipelineResponse(
        Long id,
        Long pipelineId,
        String nombre,
        Integer orden,
        BigDecimal probabilidad,
        TipoEtapaPipeline tipo,
        String color,
        List<String> camposObligatorios,
        boolean activo
) {
}
