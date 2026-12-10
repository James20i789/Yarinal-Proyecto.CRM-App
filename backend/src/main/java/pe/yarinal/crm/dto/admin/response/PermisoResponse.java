package pe.yarinal.crm.dto.admin.response;

import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.ModuloPermiso;

public record PermisoResponse(
        Long id,
        String codigo,
        ModuloPermiso modulo,
        AccionPermiso accion,
        String descripcion
) {
}
