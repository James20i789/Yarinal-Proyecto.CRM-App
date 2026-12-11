package pe.yarinal.crm.dto.lead.response;

import java.util.List;

public record ImportacionCsvLeadResponse(
        boolean soloVistaPrevia,
        List<String> cabecerasDetectadas,
        int totalFilas,
        int validasOCreadas,
        int duplicados,
        int errores,
        List<FilaImportacionLeadDto> filas
) {
}
