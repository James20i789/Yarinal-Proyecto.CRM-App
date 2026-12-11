package pe.yarinal.crm.dto.pipeline.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;

public record OportunidadResponse(
        Long id,
        String nombre,
        Long pipelineId,
        String pipelineNombre,
        Long etapaId,
        String etapaNombre,
        Integer etapaOrden,
        Long contactoId,
        String contactoNombre,
        Long empresaId,
        String empresaRazonSocial,
        Long leadOrigenId,
        BigDecimal monto,
        String moneda,
        BigDecimal probabilidad,
        BigDecimal montoPonderado,
        LocalDate fechaCierreEsp,
        Instant fechaCierreReal,
        EstadoOportunidad estado,
        Long motivoCierreId,
        String motivoCierreNombre,
        String motivoCierreDetalle,
        Long propietarioId,
        String propietarioNombre,
        Long equipoId,
        String equipoNombre,
        String notas,
        Instant ultimaActividadEn,
        Instant etapaIngresadaEn,
        boolean archivado,
        Instant fechaCreacion,
        Instant fechaActualizacion
) {
}
