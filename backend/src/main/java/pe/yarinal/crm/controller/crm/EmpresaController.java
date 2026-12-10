package pe.yarinal.crm.controller.crm;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.config.OpenApiConfig;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.request.CambioCicloVidaRequest;
import pe.yarinal.crm.dto.crm.request.EmpresaRequest;
import pe.yarinal.crm.dto.crm.request.FusionRegistroRequest;
import pe.yarinal.crm.dto.crm.request.NotaTimelineRequest;
import pe.yarinal.crm.dto.crm.response.ActividadTimelineResponse;
import pe.yarinal.crm.dto.crm.response.DuplicadoCandidatoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaFicha360Response;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.crm.EmpresaService;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;

@RestController
@RequestMapping("/api/v1/crm/empresas")
@Tag(name = "CRM - Empresas", description = "Empresas, jerarquia matriz/sucursal, fusion y ficha 360")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class EmpresaController {

    private final EmpresaService empresaService;
    private final LineaTiempoCrmService lineaTiempoService;

    public EmpresaController(EmpresaService empresaService, LineaTiempoCrmService lineaTiempoService) {
        this.empresaService = empresaService;
        this.lineaTiempoService = lineaTiempoService;
    }

    @GetMapping
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar empresas paginadas con filtros de Nivel 1 y Nivel 2")
    public PageResponse<EmpresaResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CicloVidaCrm cicloVida,
            @RequestParam(required = false) TamanoEmpresa tamano,
            @RequestParam(required = false) Long propietarioId,
            @RequestParam(required = false) Long equipoId,
            @RequestParam(required = false) List<Long> etiquetaIds,
            @RequestParam(required = false) Boolean archivado,
            @RequestParam(required = false) Integer creadoUltimosDias,
            @RequestParam(required = false) Integer sinActividadDias,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        FiltroRequest filtro = new FiltroRequest(
                q, cicloVida, null, null, null, null, propietarioId, equipoId, etiquetaIds,
                null, tamano, archivado, creadoUltimosDias, sinActividadDias, null, page, size, sort
        );
        return empresaService.buscar(filtro);
    }

    @PostMapping("/buscar")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Filtrar empresas con el motor universal (Niveles 1, 2 y 3 con propiedades personalizadas)")
    public PageResponse<EmpresaResponse> buscarAvanzado(@Valid @RequestBody FiltroRequest filtro) {
        return empresaService.buscar(filtro);
    }

    @PostMapping(value = "/exportar-csv", produces = "text/csv")
    @PreAuthorize(Permisos.CRM_EXPORTAR)
    @Operation(summary = "Exportar en CSV el listado filtrado de empresas")
    public ResponseEntity<byte[]> exportarCsv(@Valid @RequestBody(required = false) FiltroRequest filtro) {
        String csv = empresaService.exportarCsv(filtro);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"empresas.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/duplicados")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Detectar posibles empresas duplicadas por RUC o razon social")
    public List<DuplicadoCandidatoResponse> detectarDuplicados(
            @RequestParam(required = false) String ruc,
            @RequestParam(required = false) String razonSocial,
            @RequestParam(required = false) Long excluirId
    ) {
        return empresaService.detectarDuplicados(ruc, razonSocial, excluirId);
    }

    @GetMapping("/{id}")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Obtener detalle de una empresa")
    public EmpresaResponse obtener(@PathVariable Long id) {
        return empresaService.obtenerPorId(id);
    }

    @GetMapping("/{id}/ficha-360")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Consultar ficha 360 de empresa (sucursales, contactos con rol, compras y linea de tiempo)")
    public EmpresaFicha360Response ficha360(@PathVariable Long id) {
        return empresaService.obtenerFicha360(id);
    }

    @PostMapping
    @PreAuthorize(Permisos.CRM_CREAR)
    @Operation(summary = "Crear empresa con validacion de RUC, jerarquia matriz y propiedades personalizadas")
    public ResponseEntity<EmpresaResponse> crear(
            @Valid @RequestBody EmpresaRequest request,
            HttpServletRequest servletRequest
    ) {
        EmpresaResponse creada = empresaService.crear(request, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.created(URI.create("/api/v1/crm/empresas/" + creada.id())).body(creada);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Actualizar empresa validando ausencia de ciclos en jerarquia matriz/sucursal")
    public EmpresaResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody EmpresaRequest request,
            HttpServletRequest servletRequest
    ) {
        return empresaService.actualizar(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PatchMapping("/{id}/ciclo-vida")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Cambiar etapa de ciclo de vida de la empresa")
    public EmpresaResponse cambiarCicloVida(
            @PathVariable Long id,
            @Valid @RequestBody CambioCicloVidaRequest request,
            HttpServletRequest servletRequest
    ) {
        return empresaService.cambiarCicloVida(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/archivar")
    @PreAuthorize(Permisos.CRM_ELIMINAR)
    @Operation(summary = "Archivar logicamente una empresa")
    public EmpresaResponse archivar(@PathVariable Long id, HttpServletRequest servletRequest) {
        return empresaService.cambiarArchivado(id, true, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/restaurar")
    @PreAuthorize(Permisos.CRM_ELIMINAR)
    @Operation(summary = "Restaurar una empresa archivada")
    public EmpresaResponse restaurar(@PathVariable Long id, HttpServletRequest servletRequest) {
        return empresaService.cambiarArchivado(id, false, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/fusionar")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Fusionar atomicamente una empresa duplicada dentro de la empresa maestra")
    public EmpresaResponse fusionar(
            @PathVariable Long id,
            @Valid @RequestBody FusionRegistroRequest request,
            HttpServletRequest servletRequest
    ) {
        return empresaService.fusionar(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @GetMapping("/{id}/linea-tiempo")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar eventos paginados de la linea de tiempo de la empresa")
    public PageResponse<ActividadTimelineResponse> listarLineaTiempo(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return lineaTiempoService.listarPorEmpresa(id, page, size);
    }

    @PostMapping("/{id}/notas")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Registrar una nota manual en la linea de tiempo de la empresa")
    public ResponseEntity<ActividadTimelineResponse> agregarNota(
            @PathVariable Long id,
            @Valid @RequestBody NotaTimelineRequest request
    ) {
        ActividadTimelineResponse nota = lineaTiempoService.agregarNotaEmpresa(id, request);
        return ResponseEntity
                .created(URI.create("/api/v1/crm/empresas/" + id + "/linea-tiempo/" + nota.id()))
                .body(nota);
    }
}
