package pe.yarinal.crm.dto.lead.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.EstadoLead;

public record CambioEstadoLeadRequest(
        @NotNull(message = "El estado destino del lead es obligatorio.")
        EstadoLead estado,

        @Size(max = 255)
        String motivo
) {
}
