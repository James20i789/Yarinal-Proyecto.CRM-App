package pe.yarinal.crm.dto.admin.response;

import pe.yarinal.crm.entity.enums.TipoParametro;

public record ParametroSistemaResponse(
        Long id,
        String clave,
        String valor,
        TipoParametro tipo,
        String descripcion
) {
}
