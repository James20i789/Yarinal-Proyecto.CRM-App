package pe.yarinal.crm.dto.pipeline.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PipelineRequest(
        @NotBlank(message = "El nombre del pipeline es obligatorio.")
        @Size(max = 120)
        String nombre,
        @Size(max = 500)
        String descripcion,
        boolean porDefecto,
        boolean activo,
        @Valid
        List<EtapaPipelineRequest> etapas
) {
}
