package pe.yarinal.crm.dto.admin.response;

import java.util.List;

public record RolResponse(
        Long id,
        String codigo,
        String nombre,
        String descripcion,
        boolean esSistema,
        List<String> permisos
) {
}
