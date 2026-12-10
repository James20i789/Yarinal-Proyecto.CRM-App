package pe.yarinal.crm.dto.crm.response;

import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;

public record EmpresaResumenResponse(
        Long id,
        String razonSocial,
        String ruc,
        TamanoEmpresa tamano,
        CicloVidaCrm cicloVida
) {
}
