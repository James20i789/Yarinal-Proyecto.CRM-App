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
import pe.yarinal.crm.dto.crm.request.EtiquetaRequest;
import pe.yarinal.crm.dto.crm.request.PropiedadDefRequest;
import pe.yarinal.crm.dto.crm.response.EtiquetaResponse;
import pe.yarinal.crm.dto.crm.response.PropiedadDefResponse;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.crm.CatalogoCrmService;

@RestController
@RequestMapping("/api/v1/crm")
@Tag(name = "CRM - Etiquetas y Propiedades", description = "Etiquetas y propiedades personalizadas definidas por el admin")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class CatalogoCrmController {

    private final CatalogoCrmService catalogoCrmService;

    public CatalogoCrmController(CatalogoCrmService catalogoCrmService) {
        this.catalogoCrmService = catalogoCrmService;
    }

    @GetMapping("/etiquetas")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar etiquetas disponibles para contactos y empresas")
    public List<EtiquetaResponse> listarEtiquetas() {
        return catalogoCrmService.listarEtiquetas();
    }

    @PostMapping("/etiquetas")
    @PreAuthorize(Permisos.CRM_CREAR)
    @Operation(summary = "Crear etiqueta")
    public ResponseEntity<EtiquetaResponse> crearEtiqueta(
            @Valid @RequestBody EtiquetaRequest request,
            HttpServletRequest servletRequest
    ) {
        EtiquetaResponse creada = catalogoCrmService.crearEtiqueta(
                request, SecurityUtils.extraerIpHash(servletRequest)
        );
        return ResponseEntity.created(URI.create("/api/v1/crm/etiquetas/" + creada.id())).body(creada);
    }

    @PutMapping("/etiquetas/{id}")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Actualizar etiqueta")
    public EtiquetaResponse actualizarEtiqueta(
            @PathVariable Long id,
            @Valid @RequestBody EtiquetaRequest request,
            HttpServletRequest servletRequest
    ) {
        return catalogoCrmService.actualizarEtiqueta(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @DeleteMapping("/etiquetas/{id}")
    @PreAuthorize(Permisos.CRM_ELIMINAR)
    @Operation(summary = "Eliminar etiqueta")
    public ResponseEntity<Void> eliminarEtiqueta(@PathVariable Long id, HttpServletRequest servletRequest) {
        catalogoCrmService.eliminarEtiqueta(id, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/propiedades")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar definiciones de propiedades personalizadas por entidad (CONTACTO o EMPRESA)")
    public List<PropiedadDefResponse> listarPropiedades(
            @RequestParam(defaultValue = "CONTACTO") EntidadPersonalizable entidadTipo,
            @RequestParam(defaultValue = "true") boolean soloActivas
    ) {
        return catalogoCrmService.listarDefinicionesPropiedad(entidadTipo, soloActivas);
    }

    @PostMapping("/propiedades")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Definir nueva propiedad personalizada (solo administrador)")
    public ResponseEntity<PropiedadDefResponse> crearPropiedad(
            @Valid @RequestBody PropiedadDefRequest request,
            HttpServletRequest servletRequest
    ) {
        PropiedadDefResponse creada = catalogoCrmService.crearDefinicionPropiedad(
                request, SecurityUtils.extraerIpHash(servletRequest)
        );
        return ResponseEntity.created(URI.create("/api/v1/crm/propiedades/" + creada.id())).body(creada);
    }

    @PutMapping("/propiedades/{id}")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Actualizar definicion de propiedad personalizada (solo administrador)")
    public PropiedadDefResponse actualizarPropiedad(
            @PathVariable Long id,
            @Valid @RequestBody PropiedadDefRequest request,
            HttpServletRequest servletRequest
    ) {
        return catalogoCrmService.actualizarDefinicionPropiedad(
                id, request, SecurityUtils.extraerIpHash(servletRequest)
        );
    }
}
