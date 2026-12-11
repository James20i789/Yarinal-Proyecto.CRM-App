package pe.yarinal.crm.dto.lead.request;

import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;

public record ConversionLeadRequest(
        boolean crearEmpresa,
        Long empresaExistenteId,

        @Size(max = 200)
        String empresaRazonSocial,

        @Size(min = 8, max = 20)
        String empresaRuc,

        @Size(max = 80)
        String empresaRubro,

        @Size(max = 60)
        String rolEnEmpresa,

        Long contactoExistenteId,

        CicloVidaCrm cicloVidaContacto,

        @Size(max = 500)
        String notasConversion
) {
}
