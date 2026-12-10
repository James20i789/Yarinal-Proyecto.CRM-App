package pe.yarinal.crm.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.config.OpenApiConfig;
import pe.yarinal.crm.dto.admin.request.CambioPasswordAdminRequest;
import pe.yarinal.crm.dto.admin.request.UsuarioActualizarRequest;
import pe.yarinal.crm.dto.admin.request.UsuarioCrearRequest;
import pe.yarinal.crm.dto.admin.response.UsuarioResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.admin.UsuarioService;

@RestController
@RequestMapping("/api/v1/admin/usuarios")
@Tag(name = "Administracion - Usuarios", description = "Alta, edicion, roles, desbloqueo y restablecimiento de clave")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Listar usuarios paginados con filtros por texto, estado y rol")
    public PageResponse<UsuarioResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String rol,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        return usuarioService.listar(q, activo, rol, page, size, sort);
    }

    @GetMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Obtener detalle de un usuario")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return usuarioService.obtenerPorId(id);
    }

    @PostMapping
    @PreAuthorize(Permisos.ADMIN_CREAR)
    @Operation(summary = "Crear usuario con roles asignados")
    public ResponseEntity<UsuarioResponse> crear(
            @Valid @RequestBody UsuarioCrearRequest request,
            HttpServletRequest servletRequest
    ) {
        UsuarioResponse creado = usuarioService.crear(request, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.created(URI.create("/api/v1/admin/usuarios/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Actualizar datos, estado y roles de un usuario (revoca sesiones si cambian roles o estado)")
    public UsuarioResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioActualizarRequest request,
            HttpServletRequest servletRequest
    ) {
        return usuarioService.actualizar(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PutMapping("/{id}/password")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Restablecer la contrasena de un usuario y revocar sus sesiones activas")
    public ResponseEntity<Void> cambiarPassword(
            @PathVariable Long id,
            @Valid @RequestBody CambioPasswordAdminRequest request,
            HttpServletRequest servletRequest
    ) {
        usuarioService.cambiarPassword(id, request, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/desbloquear")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Desbloquear una cuenta bloqueada por intentos fallidos")
    public UsuarioResponse desbloquear(@PathVariable Long id, HttpServletRequest servletRequest) {
        return usuarioService.desbloquear(id, SecurityUtils.extraerIpHash(servletRequest));
    }
}
