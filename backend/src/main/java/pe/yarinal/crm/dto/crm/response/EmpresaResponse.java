package pe.yarinal.crm.dto.crm.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;

public record EmpresaResponse(
        Long id,
        String razonSocial,
        String nombreComercial,
        String ruc,
        String rubro,
        TamanoEmpresa tamano,
        String sitioWeb,
        String telefono,
        String email,
        Long matrizId,
        String matrizRazonSocial,
        Long propietarioId,
        String propietarioNombre,
        CicloVidaCrm cicloVida,
        String notas,
        List<DireccionResponse> direcciones,
        List<EtiquetaResponse> etiquetas,
        Map<String, String> propiedadesPersonalizadas,
        Instant ultimaActividadEn,
        boolean archivado,
        Instant fechaCreacion,
        Instant fechaActualizacion
) {
}
