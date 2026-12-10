package pe.yarinal.crm.dto.crm.response;

import java.time.Instant;

public record ContactoEmpresaVinculoResponse(
        Long empresaId,
        String empresaRazonSocial,
        String empresaRuc,
        String rol,
        boolean principal,
        Instant fechaVinculo
) {
}
