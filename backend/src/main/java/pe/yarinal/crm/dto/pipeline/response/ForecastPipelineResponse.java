package pe.yarinal.crm.dto.pipeline.response;

import java.math.BigDecimal;
import java.util.List;

public record ForecastPipelineResponse(
        Long pipelineId,
        String pipelineNombre,
        int totalAbiertas,
        BigDecimal montoTotalAbierto,
        BigDecimal forecastPonderadoTotal,
        int totalGanadas,
        BigDecimal montoGanadoTotal,
        int totalPerdidas,
        BigDecimal tasaConversionPorcentaje,
        List<ForecastEtapaItem> porEtapa,
        List<ForecastPropietarioItem> porPropietario
) {
    public record ForecastEtapaItem(
            Long etapaId,
            String etapaNombre,
            BigDecimal probabilidad,
            int cantidad,
            BigDecimal montoTotal,
            BigDecimal montoPonderado
    ) {
    }

    public record ForecastPropietarioItem(
            Long propietarioId,
            String propietarioNombre,
            int cantidadAbiertas,
            BigDecimal montoAbierto,
            BigDecimal forecastPonderado,
            int cantidadGanadas,
            BigDecimal montoGanado
    ) {
    }
}
