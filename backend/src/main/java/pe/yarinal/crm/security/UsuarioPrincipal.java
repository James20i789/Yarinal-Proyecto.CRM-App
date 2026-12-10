package pe.yarinal.crm.security;

import java.util.Set;

public record UsuarioPrincipal(
        Long id,
        String username,
        Set<String> roles,
        Set<String> permisos
) {

    public boolean tieneRol(String codigoRol) {
        return roles != null && roles.contains(codigoRol);
    }

    public boolean tienePermiso(String codigoPermiso) {
        return permisos != null && permisos.contains(codigoPermiso);
    }
}
