package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;

public record CambioCicloVidaRequest(
        @NotNull(message = "La nueva etapa de ciclo de vida es obligatoria.")
        CicloVidaCrm cicloVida,

        @Size(max = 255)
        String motivo
) {
}
