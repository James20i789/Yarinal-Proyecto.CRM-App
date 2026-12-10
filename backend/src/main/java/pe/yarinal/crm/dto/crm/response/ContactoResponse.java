package pe.yarinal.crm.dto.crm.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;

public record ContactoResponse(
        Long id,
        String nombres,
        String apellidos,
        String nombreCompleto,
        TipoDocumentoIdentidad tipoDoc,
        String numDoc,
        String cargo,
        LocalDate fechaNacimiento,
        CanalPreferido canalPreferido,
        CicloVidaCrm cicloVida,
        SegmentoRfm segmentoRfm,
        Long propietarioId,
        String propietarioNombre,
        String notas,
        String emailPrincipal,
        String telefonoPrincipal,
        List<EmailContactoResponse> emails,
        List<TelefonoContactoResponse> telefonos,
        List<DireccionResponse> direcciones,
        List<ContactoEmpresaVinculoResponse> empresas,
        List<EtiquetaResponse> etiquetas,
        Map<String, String> propiedadesPersonalizadas,
        Instant ultimaActividadEn,
        Instant ultimaCompraEn,
        int totalComprasCant,
        BigDecimal totalComprasMonto,
        boolean anonimizado,
        boolean archivado,
        Instant fechaCreacion,
        Instant fechaActualizacion
) {
}
