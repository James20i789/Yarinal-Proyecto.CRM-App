package pe.yarinal.crm.dto.filtro;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import pe.yarinal.crm.entity.enums.OperadorFiltro;

public record CondicionFiltroDto(
        @NotBlank(message = "El campo de la condicion es obligatorio.")
        @Size(max = 60)
        String campo,

        @NotNull(message = "El operador de comparacion es obligatorio.")
        OperadorFiltro operador,

        @Size(max = 500)
        String valor,

        @Size(max = 500)
        String valorHasta,

        @Size(max = 50)
        List<@Size(max = 200) String> valores
) {
}
