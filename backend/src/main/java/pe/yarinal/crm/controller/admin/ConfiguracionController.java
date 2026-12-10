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
import pe.yarinal.crm.dto.admin.request.ConfiguracionEmpresaRequest;
import pe.yarinal.crm.dto.admin.request.ImpuestoRequest;
import pe.yarinal.crm.dto.admin.request.SerieDocumentoRequest;
import pe.yarinal.crm.dto.admin.response.ConfiguracionEmpresaResponse;
import pe.yarinal.crm.dto.admin.response.ImpuestoResponse;
import pe.yarinal.crm.dto.admin.response.ParametroSistemaResponse;
import pe.yarinal.crm.dto.admin.response.SerieDocumentoResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.admin.ConfiguracionAdminService;
import pe.yarinal.crm.service.admin.ParametroSistemaService;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Administracion - Configuracion", description = "Empresa, impuestos, series documentales y parametros")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class ConfiguracionController {

    private final ConfiguracionAdminService configuracionService;
    private final ParametroSistemaService parametroSistemaService;

    public ConfiguracionController(
            ConfiguracionAdminService configuracionService,
            ParametroSistemaService parametroSistemaService
    ) {
        this.configuracionService = configuracionService;
        this.parametroSistemaService = parametroSistemaService;
    }

    @GetMapping("/configuracion-empresa")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Consultar la configuracion unica de la empresa")
    public ConfiguracionEmpresaResponse obtenerConfiguracion() {
        return configuracionService.obtenerConfiguracion();
    }

    @PutMapping("/configuracion-empresa")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Actualizar datos fiscales, moneda, zona horaria e impuesto por defecto")
    public ConfiguracionEmpresaResponse actualizarConfiguracion(
            @Valid @RequestBody ConfiguracionEmpresaRequest request,
            HttpServletRequest servletRequest
    ) {
        return configuracionService.actualizarConfiguracion(request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @GetMapping("/impuestos")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Listar impuestos configurables")
    public PageResponse<ImpuestoResponse> listarImpuestos(
            @RequestParam(required = false) Boolean activo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        return configuracionService.listarImpuestos(activo, page, size, sort);
    }

    @PostMapping("/impuestos")
    @PreAuthorize(Permisos.ADMIN_CREAR)
    @Operation(summary = "Crear impuesto")
    public ResponseEntity<ImpuestoResponse> crearImpuesto(
            @Valid @RequestBody ImpuestoRequest request,
            HttpServletRequest servletRequest
    ) {
        ImpuestoResponse creado = configuracionService.crearImpuesto(request, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.created(URI.create("/api/v1/admin/impuestos/" + creado.id())).body(creado);
    }

    @PutMapping("/impuestos/{id}")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Actualizar impuesto")
    public ImpuestoResponse actualizarImpuesto(
            @PathVariable Long id,
            @Valid @RequestBody ImpuestoRequest request,
            HttpServletRequest servletRequest
    ) {
        return configuracionService.actualizarImpuesto(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @GetMapping("/series")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Listar series documentales y su proximo correlativo")
    public PageResponse<SerieDocumentoResponse> listarSeries(
            @RequestParam(required = false) TipoDocumentoSerie tipoDocumento,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        return configuracionService.listarSeries(tipoDocumento, activo, page, size, sort);
    }

    @PostMapping("/series")
    @PreAuthorize(Permisos.ADMIN_CREAR)
    @Operation(summary = "Crear serie documental")
    public ResponseEntity<SerieDocumentoResponse> crearSerie(
            @Valid @RequestBody SerieDocumentoRequest request,
            HttpServletRequest servletRequest
    ) {
        SerieDocumentoResponse creada = configuracionService.crearSerie(request, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.created(URI.create("/api/v1/admin/series/" + creada.id())).body(creada);
    }

    @PutMapping("/series/{id}")
    @PreAuthorize(Permisos.ADMIN_EDITAR)
    @Operation(summary = "Actualizar serie documental")
    public SerieDocumentoResponse actualizarSerie(
            @PathVariable Long id,
            @Valid @RequestBody SerieDocumentoRequest request,
            HttpServletRequest servletRequest
    ) {
        return configuracionService.actualizarSerie(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @GetMapping("/parametros")
    @PreAuthorize(Permisos.ADMIN_LEER)
    @Operation(summary = "Listar parametros del sistema")
    public PageResponse<ParametroSistemaResponse> listarParametros(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String sort
    ) {
        return parametroSistemaService.listar(page, size, sort);
    }
}
