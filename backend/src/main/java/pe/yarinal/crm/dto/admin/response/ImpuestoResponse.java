package pe.yarinal.crm.dto.admin.response;

import java.math.BigDecimal;
import pe.yarinal.crm.entity.enums.TipoImpuesto;

public record ImpuestoResponse(
        Long id,
        String codigo,
        String nombre,
        BigDecimal tasa,
        TipoImpuesto tipo,
        boolean porDefecto,
        boolean activo
) {
}
