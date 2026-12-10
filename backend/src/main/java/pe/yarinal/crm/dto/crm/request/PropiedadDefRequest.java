package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.TipoDatoPropiedad;

public record PropiedadDefRequest(
        @NotNull(message = "El tipo de entidad es obligatorio (CONTACTO o EMPRESA).")
        EntidadPersonalizable entidadTipo,

        @NotBlank(message = "El codigo tecnico de la propiedad es obligatorio.")
        @Size(min = 2, max = 40)
        @Pattern(
                regexp = "^[a-z][a-z0-9_]*$",
                message = "El codigo debe usar snake_case en minuscula iniciando con letra."
        )
        String codigo,

        @NotBlank(message = "La etiqueta visible es obligatoria.")
        @Size(max = 80)
        String etiqueta,

        @NotNull(message = "El tipo de dato es obligatorio.")
        TipoDatoPropiedad tipoDato,

        boolean obligatorio,

        boolean filtrable,

        @Size(max = 50)
        List<@NotBlank @Size(max = 100) String> opcionesJson,

        boolean activo
) {
}
