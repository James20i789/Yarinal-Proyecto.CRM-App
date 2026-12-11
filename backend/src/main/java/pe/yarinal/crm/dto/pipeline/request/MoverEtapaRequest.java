package pe.yarinal.crm.dto.pipeline.request;

import jakarta.validation.constraints.NotNull;

public record MoverEtapaRequest(
        @NotNull(message = "La etapa destino es obligatoria.")
        Long etapaDestinoId,
        String nota
) {
}
