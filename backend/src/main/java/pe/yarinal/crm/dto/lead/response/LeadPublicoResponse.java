package pe.yarinal.crm.dto.lead.response;

import java.time.Instant;

/**
 * Respuesta minima del endpoint publico de captacion (sin exponer PII ni detalles internos).
 */
public record LeadPublicoResponse(
        Long referenciaId,
        String mensaje,
        Instant recibidoEnUtc
) {
}
