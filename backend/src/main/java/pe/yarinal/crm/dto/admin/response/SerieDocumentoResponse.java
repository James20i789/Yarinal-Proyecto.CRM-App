package pe.yarinal.crm.dto.admin.response;

import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;

public record SerieDocumentoResponse(
        Long id,
        TipoDocumentoSerie tipoDocumento,
        String serie,
        int correlativoActual,
        int longitudCorrelativo,
        String proximoEjemplo,
        boolean activo
) {
}
