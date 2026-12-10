package pe.yarinal.crm.dto.crm.response;

import java.time.Instant;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

public record SegmentoResponse(
        Long id,
        EntidadPersonalizable entidad,
        String nombre,
        String descripcion,
        FiltroRequest filtro,
        int totalMiembros,
        Instant ultimoCalculo,
        boolean activo,
        Instant fechaActualizacion
) {
}
