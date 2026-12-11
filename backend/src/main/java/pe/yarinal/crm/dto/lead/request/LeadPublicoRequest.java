package pe.yarinal.crm.dto.lead.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO publico para formulario web embebible de captacion.
 * Incluye campo honeypot {@code sitioWebOculto} que debe llegar vacio.
 */
public record LeadPublicoRequest(
        @NotBlank(message = "Los nombres son obligatorios.")
        @Size(max = 100)
        String nombres,

        @NotBlank(message = "Los apellidos son obligatorios.")
        @Size(max = 100)
        String apellidos,

        @Email(message = "Formato de correo electronico invalido.")
        @Size(max = 150)
        String email,

        @Size(max = 30)
        String telefono,

        @Size(max = 200)
        String empresaNombre,

        @Size(max = 100)
        String cargo,

        @Size(max = 100)
        String utmSource,

        @Size(max = 100)
        String utmMedium,

        @Size(max = 120)
        String utmCampaign,

        @Size(max = 1000)
        String notas,

        Long equipoId,

        @Size(max = 200)
        String sitioWebOculto
) {
}
