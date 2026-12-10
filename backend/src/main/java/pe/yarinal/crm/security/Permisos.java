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

    public static final String CRM_LEER = "hasAuthority('CRM:LEER')";
    public static final String CRM_CREAR = "hasAuthority('CRM:CREAR')";
    public static final String CRM_EDITAR = "hasAuthority('CRM:EDITAR')";
    public static final String CRM_ELIMINAR = "hasAuthority('CRM:ELIMINAR')";
    public static final String CRM_EXPORTAR = "hasAuthority('CRM:EXPORTAR')";

    private Permisos() {
    }
}
