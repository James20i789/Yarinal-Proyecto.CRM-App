package pe.yarinal.crm.dto.admin.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;

public record SerieDocumentoRequest(
        @NotNull(message = "El tipo de documento es obligatorio.")
        TipoDocumentoSerie tipoDocumento,

        @NotBlank(message = "El codigo de serie es obligatorio.")
        @Size(max = 10)
        @Pattern(regexp = "^[A-Z0-9]+$", message = "La serie solo admite letras mayusculas y digitos.")
        String serie,

        @Min(value = 4, message = "La longitud del correlativo debe ser entre 4 y 10.")
        @Max(value = 10, message = "La longitud del correlativo debe ser entre 4 y 10.")
        int longitudCorrelativo,

        boolean activo
) {
}
