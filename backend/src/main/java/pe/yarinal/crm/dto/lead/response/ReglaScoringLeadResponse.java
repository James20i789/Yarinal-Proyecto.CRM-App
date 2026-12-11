package pe.yarinal.crm.dto.lead.response;

import java.time.Instant;
import pe.yarinal.crm.entity.enums.CriterioScoringLead;

public record ReglaScoringLeadResponse(
        Long id,
        String codigo,
        String nombre,
        CriterioScoringLead criterio,
        String valorCriterio,
        int puntos,
        boolean activo,
        Instant fechaActualizacion
) {
}
