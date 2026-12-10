package pe.yarinal.crm.dto.filtro;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import pe.yarinal.crm.entity.enums.OperadorLogicoFiltro;

public record GrupoCondicionDto(
        @NotNull(message = "El operador logico del grupo (AND / OR) es obligatorio.")
        OperadorLogicoFiltro operadorLogico,

        @Size(max = 25, message = "Un grupo no puede exceder 25 condiciones directas.")
        List<@Valid CondicionFiltroDto> condiciones,

        @Size(max = 10, message = "Un grupo no puede exceder 10 subgrupos anidados.")
        List<@Valid GrupoCondicionDto> grupos
) {
}
