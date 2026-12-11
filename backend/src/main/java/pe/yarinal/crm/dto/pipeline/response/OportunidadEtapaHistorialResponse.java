package pe.yarinal.crm.dto.pipeline.response;

import java.time.Instant;

public record OportunidadEtapaHistorialResponse(
        Long id,
        Long oportunidadId,
        Long etapaAnteriorId,
        String etapaAnteriorNombre,
        Long etapaNuevaId,
        String etapaNuevaNombre,
        Long permanenciaSegundos,
        Long usuarioId,
        String username,
        Instant fechaCambio
) {
}
