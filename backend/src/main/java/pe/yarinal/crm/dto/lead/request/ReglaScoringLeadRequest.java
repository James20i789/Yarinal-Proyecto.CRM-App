package pe.yarinal.crm.dto.lead.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.CriterioScoringLead;

public record ReglaScoringLeadRequest(
        @NotBlank(message = "El codigo de regla es obligatorio.")
        @Size(min = 2, max = 40)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$", message = "El codigo debe usar MAYUSCULAS con guion bajo.")
        String codigo,

        @NotBlank(message = "El nombre descriptivo de la regla es obligatorio.")
        @Size(max = 100)
        String nombre,

        @NotNull(message = "El criterio de evaluacion es obligatorio.")
        CriterioScoringLead criterio,

        @Size(max = 100)
        String valorCriterio,

        @Min(-100) @Max(100)
        int puntos,

        boolean activo
) {
}
