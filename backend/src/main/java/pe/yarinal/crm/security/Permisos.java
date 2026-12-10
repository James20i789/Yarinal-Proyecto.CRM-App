package pe.yarinal.crm.security;

/**
 * Expresiones SpEL centralizadas para {@code @PreAuthorize}. Cada autoridad corresponde
 * al codigo {@code MODULO:ACCION} sembrado en la tabla {@code permiso} (Flyway V2).
 */
public final class Permisos {

    public static final String ADMIN_LEER = "hasAuthority('ADMIN:LEER')";
    public static final String ADMIN_CREAR = "hasAuthority('ADMIN:CREAR')";
    public static final String ADMIN_EDITAR = "hasAuthority('ADMIN:EDITAR')";
    public static final String AUDITORIA_LEER = "hasAuthority('AUDITORIA:LEER')";

    private Permisos() {
    }
}
