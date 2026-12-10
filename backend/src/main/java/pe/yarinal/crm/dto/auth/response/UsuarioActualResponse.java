package pe.yarinal.crm.dto.auth.response;

import java.util.Set;

public record UsuarioActualResponse(
        Long id,
        String username,
        String email,
        String nombreCompleto,
        Set<String> roles,
        Set<String> permisos
) {
}
