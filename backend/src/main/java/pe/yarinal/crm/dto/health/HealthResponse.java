package pe.yarinal.crm.dto.health;

import java.time.Instant;

public record HealthResponse(
        String estado,
        String nombreComercial,
        String version,
        String perfilActivo,
        Instant timestampUtc,
        DatabaseHealthDto baseDatos
) {
}
