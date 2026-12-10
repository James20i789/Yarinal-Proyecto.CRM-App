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
import pe.yarinal.crm.dto.admin.request.ActualizarMiembrosEquipoRequest;
import pe.yarinal.crm.dto.admin.request.EquipoRequest;
import pe.yarinal.crm.dto.admin.response.EquipoResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.admin.EquipoService;

@RestController
@RequestMapping("/api/v1/admin/equipos")
@Tag(name = "Administracion - Equipos", description = "Equipos comerciales, lideres y orden de turno round-robin")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class EquipoController {

    private final EquipoService equipoService;

    public EquipoController(EquipoService equipoService) {
        this.equipoService = equipoService;
    }

    @GetMapping
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Listar equipos paginados")
    public PageResponse<EquipoResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        return equipoService.listar(q, activo, page, size, sort);
    }

    @GetMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Obtener equipo con sus miembros")
    public EquipoResponse obtener(@PathVariable Long id) {
        return equipoService.obtenerPorId(id);
    }

    @PostMapping
    @PreAuthorize(Permisos.ADMIN_CREAR)
    @Operation(summary = "Crear equipo")
    public ResponseEntity<EquipoResponse> crear(
            @Valid @RequestBody EquipoRequest request,
            HttpServletRequest servletRequest
    ) {
        EquipoResponse creado = equipoService.crear(request, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.created(URI.create("/api/v1/admin/equipos/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Actualizar nombre, descripcion y estado de un equipo")
    public EquipoResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody EquipoRequest request,
            HttpServletRequest servletRequest
    ) {
        return equipoService.actualizar(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PutMapping("/{id}/miembros")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Reemplazar miembros del equipo con liderazgo y orden de turno")
    public EquipoResponse actualizarMiembros(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarMiembrosEquipoRequest request,
            HttpServletRequest servletRequest
    ) {
        return equipoService.actualizarMiembros(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }
}
