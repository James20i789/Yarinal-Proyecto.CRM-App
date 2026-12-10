package pe.yarinal.crm.dto.admin.response;

import java.time.Instant;

public record ConfiguracionEmpresaResponse(
        Long id,
        String nombreComercial,
        String razonSocial,
        String ruc,
        String direccionFiscal,
        String telefono,
        String emailContacto,
        String moneda,
        String zonaHoraria,
        ImpuestoResponse impuestoDefecto,
        String logoUrl,
        Instant fechaActualizacion
) {
}
