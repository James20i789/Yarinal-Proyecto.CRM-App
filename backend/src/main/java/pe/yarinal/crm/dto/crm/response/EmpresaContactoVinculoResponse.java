package pe.yarinal.crm.dto.crm.response;

import java.time.Instant;

public record EmpresaContactoVinculoResponse(
        Long contactoId,
        String nombreCompleto,
        String cargo,
        String emailPrincipal,
        String rol,
        boolean principal,
        Instant fechaVinculo
) {
}
