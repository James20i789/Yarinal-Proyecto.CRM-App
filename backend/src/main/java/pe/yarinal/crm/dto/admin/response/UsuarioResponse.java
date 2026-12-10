package pe.yarinal.crm.dto.admin.response;

import java.time.Instant;
import java.util.List;

public record UsuarioResponse(
        Long id,
        String username,
        String email,
        String nombreCompleto,
        String telefono,
        boolean activo,
        int intentosFallidos,
        Instant bloqueadoHasta,
        Instant ultimoAcceso,
        List<String> roles,
        Instant fechaCreacion
) {
}
