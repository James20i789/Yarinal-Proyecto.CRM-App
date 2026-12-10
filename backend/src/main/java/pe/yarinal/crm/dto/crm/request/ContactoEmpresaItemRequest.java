package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ContactoEmpresaItemRequest(
        @NotNull(message = "El identificador de empresa es obligatorio.")
        Long empresaId,

        @NotBlank(message = "El rol del contacto en la empresa es obligatorio.")
        @Size(max = 60)
        String rol,

        boolean principal
) {
}
