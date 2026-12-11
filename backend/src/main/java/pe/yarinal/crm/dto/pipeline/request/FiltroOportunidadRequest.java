package pe.yarinal.crm.dto.pipeline.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;

public record FiltroOportunidadRequest(
        String q,
        Long pipelineId,
        Long etapaId,
        EstadoOportunidad estado,
        Long propietarioId,
        Long equipoId,
        Long contactoId,
        Long empresaId,
        BigDecimal montoMin,
        BigDecimal montoMax,
        LocalDate cierreDesde,
        LocalDate cierreHasta,
        Boolean archivado,
        Integer page,
        Integer size,
        String sort
) {
}
