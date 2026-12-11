package pe.yarinal.crm.dto.lead.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.FuenteLead;

public record LeadRequest(
        @NotBlank(message = "Los nombres del lead son obligatorios.")
        @Size(max = 100)
        String nombres,

        @NotBlank(message = "Los apellidos del lead son obligatorios.")
        @Size(max = 100)
        String apellidos,

        @Email(message = "Formato de correo electronico invalido.")
        @Size(max = 150)
        String email,

        @Size(max = 30)
        String telefono,

        @Size(max = 200)
        String empresaNombre,

        @Size(min = 8, max = 20, message = "El RUC de la empresa debe tener entre 8 y 20 caracteres.")
        String empresaRuc,

        @Size(max = 100)
        String cargo,

        FuenteLead fuente,

        @Size(max = 100)
        String utmSource,

        @Size(max = 100)
        String utmMedium,

        @Size(max = 120)
        String utmCampaign,

        Long propietarioId,

        Long equipoId,

        boolean asignarRoundRobin,

        @Size(max = 2000)
        String notas
) {
}
