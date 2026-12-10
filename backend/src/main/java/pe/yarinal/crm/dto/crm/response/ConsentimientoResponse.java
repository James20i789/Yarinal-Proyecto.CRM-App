package pe.yarinal.crm.dto.crm.response;

import java.time.Instant;

public record ConsentimientoResponse(
        Long id,
        String finalidad,
        boolean otorgado,
        String canal,
        String evidencia,
        Instant fecha,
        Long registradoPor
) {
}
