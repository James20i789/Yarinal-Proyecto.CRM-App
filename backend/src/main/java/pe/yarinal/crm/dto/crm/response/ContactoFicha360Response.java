package pe.yarinal.crm.dto.crm.response;

import java.util.List;

public record ContactoFicha360Response(
        ContactoResponse contacto,
        List<ConsentimientoResponse> consentimientosVigentes,
        ResumenOperativo360Dto resumenOperativo,
        List<ActividadTimelineResponse> lineaTiempoReciente
) {
}
