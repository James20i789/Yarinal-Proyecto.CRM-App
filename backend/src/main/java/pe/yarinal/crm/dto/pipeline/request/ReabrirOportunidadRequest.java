package pe.yarinal.crm.dto.pipeline.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReabrirOportunidadRequest(
        @NotNull(message = "La etapa abierta destino es obligatoria.")
        Long etapaDestinoId,
        @Size(max = 500)
        String motivo
) {
}
