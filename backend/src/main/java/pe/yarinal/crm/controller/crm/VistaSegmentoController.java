package pe.yarinal.crm.controller.crm;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.config.OpenApiConfig;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.request.SegmentoRequest;
import pe.yarinal.crm.dto.crm.request.VistaGuardadaRequest;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.crm.response.SegmentoResponse;
import pe.yarinal.crm.dto.crm.response.VistaGuardadaResponse;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.crm.VistaSegmentoService;

@RestController
@RequestMapping("/api/v1/crm")
@Tag(name = "CRM - Vistas Guardadas y Segmentos", description = "Vistas guardadas por usuario y listas inteligentes dinamicas")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class VistaSegmentoController {

    private final VistaSegmentoService vistaSegmentoService;

    public VistaSegmentoController(VistaSegmentoService vistaSegmentoService) {
        this.vistaSegmentoService = vistaSegmentoService;
    }

    @GetMapping("/vistas-guardadas")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar vistas guardadas propias y compartidas para una entidad")
    public List<VistaGuardadaResponse> listarVistas(
            @RequestParam(defaultValue = "CONTACTO") EntidadPersonalizable entidad
    ) {
        return vistaSegmentoService.listarVistas(entidad);
    }

    @PostMapping("/vistas-guardadas")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Guardar vista de filtro (privada o compartida)")
    public ResponseEntity<VistaGuardadaResponse> crearVista(
            @Valid @RequestBody VistaGuardadaRequest request,
            HttpServletRequest servletRequest
    ) {
        VistaGuardadaResponse creada = vistaSegmentoService.crearVista(
                request, SecurityUtils.extraerIpHash(servletRequest)
        );
        return ResponseEntity
                .created(URI.create("/api/v1/crm/vistas-guardadas/" + creada.id()))
                .body(creada);
    }

    @PutMapping("/vistas-guardadas/{id}")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Actualizar vista guardada (solo autor o ADMIN)")
    public VistaGuardadaResponse actualizarVista(
            @PathVariable Long id,
            @Valid @RequestBody VistaGuardadaRequest request,
            HttpServletRequest servletRequest
    ) {
        return vistaSegmentoService.actualizarVista(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @DeleteMapping("/vistas-guardadas/{id}")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Eliminar vista guardada (solo autor o ADMIN)")
    public ResponseEntity<Void> eliminarVista(@PathVariable Long id, HttpServletRequest servletRequest) {
        vistaSegmentoService.eliminarVista(id, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/segmentos")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar segmentos dinamicos (listas inteligentes)")
    public List<SegmentoResponse> listarSegmentos(
            @RequestParam(required = false) EntidadPersonalizable entidad
    ) {
        return vistaSegmentoService.listarSegmentos(entidad);
    }

    @PostMapping("/segmentos")
    @PreAuthorize(Permisos.CRM_CREAR)
    @Operation(summary = "Crear segmento dinamico y calcular miembros iniciales")
    public ResponseEntity<SegmentoResponse> crearSegmento(
            @Valid @RequestBody SegmentoRequest request,
            HttpServletRequest servletRequest
    ) {
        SegmentoResponse creado = vistaSegmentoService.crearSegmento(
                request, SecurityUtils.extraerIpHash(servletRequest)
        );
        return ResponseEntity.created(URI.create("/api/v1/crm/segmentos/" + creado.id())).body(creado);
    }

    @PutMapping("/segmentos/{id}")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Actualizar filtro de segmento dinamico y recalcular")
    public SegmentoResponse actualizarSegmento(
            @PathVariable Long id,
            @Valid @RequestBody SegmentoRequest request,
            HttpServletRequest servletRequest
    ) {
        return vistaSegmentoService.actualizarSegmento(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/segmentos/{id}/recalcular")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Recalcular en base de datos el conteo de integrantes del segmento")
    public SegmentoResponse recalcularSegmento(@PathVariable Long id) {
        return vistaSegmentoService.recalcularSegmento(id);
    }

    @GetMapping("/segmentos/{id}/contactos")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar contactos integrantes de un segmento dinamico de tipo CONTACTO")
    public PageResponse<ContactoResponse> listarContactosDeSegmento(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        return vistaSegmentoService.listarContactosDeSegmento(id, page, size, sort);
    }

    @GetMapping("/segmentos/{id}/empresas")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar empresas integrantes de un segmento dinamico de tipo EMPRESA")
    public PageResponse<EmpresaResponse> listarEmpresasDeSegmento(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        return vistaSegmentoService.listarEmpresasDeSegmento(id, page, size, sort);
    }

    @DeleteMapping("/segmentos/{id}")
    @PreAuthorize(Permisos.CRM_ELIMINAR)
    @Operation(summary = "Eliminar segmento dinamico")
    public ResponseEntity<Void> eliminarSegmento(@PathVariable Long id, HttpServletRequest servletRequest) {
        vistaSegmentoService.eliminarSegmento(id, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.noContent().build();
    }
}
