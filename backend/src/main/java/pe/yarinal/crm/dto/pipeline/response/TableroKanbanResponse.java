package pe.yarinal.crm.dto.pipeline.response;

import java.math.BigDecimal;
import java.util.List;

public record TableroKanbanResponse(
        Long pipelineId,
        String pipelineNombre,
        int totalOportunidadesAbiertas,
        BigDecimal montoTotalAbierto,
        BigDecimal forecastPonderadoTotal,
        BigDecimal montoGanado,
        int totalGanadas,
        int totalPerdidas,
        List<ColumnaKanbanResponse> columnas
) {
}
