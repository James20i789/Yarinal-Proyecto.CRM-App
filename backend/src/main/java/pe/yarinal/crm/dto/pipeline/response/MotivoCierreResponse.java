package pe.yarinal.crm.dto.pipeline.response;

import pe.yarinal.crm.entity.enums.TipoMotivoCierre;

public record MotivoCierreResponse(
        Long id,
        String codigo,
        String nombre,
        TipoMotivoCierre tipo,
        boolean activo
) {
}
