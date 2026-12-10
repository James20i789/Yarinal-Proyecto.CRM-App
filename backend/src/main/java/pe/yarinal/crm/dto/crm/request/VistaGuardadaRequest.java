package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

public record VistaGuardadaRequest(
        @NotNull(message = "La entidad objetivo de la vista es obligatoria.")
        EntidadPersonalizable entidad,

        @NotBlank(message = "El nombre de la vista guardada es obligatorio.")
        @Size(max = 80)
        String nombre,

        @NotNull(message = "La definicion del filtro es obligatoria.")
        @Valid
        FiltroRequest filtro,

        boolean compartida
) {
}
