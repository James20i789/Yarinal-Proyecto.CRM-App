package pe.yarinal.crm.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.config.OpenApiConfig;
import pe.yarinal.crm.dto.admin.request.ActualizarPermisosRolRequest;
import pe.yarinal.crm.dto.admin.response.PermisoResponse;
import pe.yarinal.crm.dto.admin.response.RolResponse;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.admin.RolPermisoService;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Administracion - Roles y permisos", description = "Matriz Rol x Permiso granular por modulo y accion")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class RolPermisoController {

    private final RolPermisoService rolPermisoService;

    public RolPermisoController(RolPermisoService rolPermisoService) {
        this.rolPermisoService = rolPermisoService;
    }

    @GetMapping("/roles")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Listar roles con sus permisos asignados")
    public List<RolResponse> listarRoles() {
        return rolPermisoService.listarRoles();
    }

    @GetMapping("/roles/{id}")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Obtener un rol con sus permisos")
    public RolResponse obtenerRol(@PathVariable Long id) {
        return rolPermisoService.obtenerRol(id);
    }

    @PutMapping("/roles/{id}/permisos")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Reemplazar el conjunto de permisos de un rol")
    public RolResponse actualizarPermisos(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarPermisosRolRequest request,
            HttpServletRequest servletRequest
    ) {
        return rolPermisoService.actualizarPermisos(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @GetMapping("/permisos")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Listar el catalogo completo de permisos ordenado por modulo y accion")
    public List<PermisoResponse> listarPermisos() {
        return rolPermisoService.listarPermisos();
    }
}
