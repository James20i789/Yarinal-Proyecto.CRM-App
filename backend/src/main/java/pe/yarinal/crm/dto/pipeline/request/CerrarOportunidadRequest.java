package pe.yarinal.crm.dto.pipeline.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;

public record CerrarOportunidadRequest(
        @NotNull(message = "El resultado de cierre (GANADA o PERDIDA) es obligatorio.")
        EstadoOportunidad estadoFinal,
        Long motivoCierreId,
        @Size(max = 500)
        String motivoDetalle
) {
}
