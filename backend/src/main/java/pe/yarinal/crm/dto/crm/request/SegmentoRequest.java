package pe.yarinal.crm.dto.crm.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

public record SegmentoRequest(
        @NotNull(message = "La entidad objetivo del segmento es obligatoria.")
        EntidadPersonalizable entidad,

        @NotBlank(message = "El nombre del segmento dinamico es obligatorio.")
        @Size(max = 80)
        String nombre,

        @Size(max = 255)
        String descripcion,

        @NotNull(message = "La definicion del filtro del segmento es obligatoria.")
        @Valid
        FiltroRequest filtro,

        boolean activo
) {
}
