package pe.yarinal.crm.dto.pipeline.response;

import java.math.BigDecimal;
import java.util.List;

public record ColumnaKanbanResponse(
        EtapaPipelineResponse etapa,
        int totalOportunidades,
        BigDecimal montoTotal,
        BigDecimal montoPonderado,
        List<OportunidadResponse> oportunidades
) {
}
