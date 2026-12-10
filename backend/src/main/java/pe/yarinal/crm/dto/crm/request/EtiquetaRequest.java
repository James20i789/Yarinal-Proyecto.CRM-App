package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EtiquetaRequest(
        @NotBlank(message = "El nombre de la etiqueta es obligatorio.")
        @Size(max = 50)
        String nombre,

        @NotBlank(message = "El color hexadecimal es obligatorio.")
        @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "El color debe tener formato hexadecimal #RRGGBB.")
        String color
) {
}
