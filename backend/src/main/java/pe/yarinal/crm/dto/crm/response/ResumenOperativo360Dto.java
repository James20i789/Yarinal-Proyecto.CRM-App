package pe.yarinal.crm.dto.crm.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ResumenOperativo360Dto(
        int totalComprasCantidad,
        BigDecimal totalComprasMonto,
        Instant ultimaCompraEn,
        int oportunidadesAbiertas,
        BigDecimal montoOportunidadesAbiertas,
        int ticketsAbiertos
) {
}
