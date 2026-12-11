package pe.yarinal.crm.dto.tarea.response;

import java.util.List;

public record MisTareasHoyResponse(
        Long responsableId,
        String responsableNombre,
        int totalVencidas,
        int totalHoy,
        int totalProximas,
        List<TareaResponse> vencidas,
        List<TareaResponse> hoy,
        List<TareaResponse> proximas
) {
}
