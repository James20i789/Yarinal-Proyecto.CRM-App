package pe.yarinal.crm.dto.crm.response;

import java.util.List;

public record EmpresaFicha360Response(
        EmpresaResponse empresa,
        List<EmpresaResumenResponse> sucursales,
        List<EmpresaContactoVinculoResponse> contactosVinculados,
        ResumenOperativo360Dto resumenOperativo,
        List<ActividadTimelineResponse> lineaTiempoReciente
) {
}
