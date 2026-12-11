package pe.yarinal.crm.dto.lead.response;

import java.time.Instant;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;

public record LeadResponse(
        Long id,
        String nombres,
        String apellidos,
        String nombreCompleto,
        String email,
        String telefono,
        String empresaNombre,
        String empresaRuc,
        String cargo,
        FuenteLead fuente,
        String utmSource,
        String utmMedium,
        String utmCampaign,
        EstadoLead estado,
        String motivoDescarte,
        int score,
        Long propietarioId,
        String propietarioNombre,
        Long equipoId,
        String equipoNombre,
        String notas,
        Instant ultimaActividadEn,
        Long contactoId,
        Long empresaId,
        Long oportunidadId,
        boolean archivado,
        Instant fechaCreacion,
        Instant fechaActualizacion
) {
}
