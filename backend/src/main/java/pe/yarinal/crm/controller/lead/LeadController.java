package pe.yarinal.crm.controller.lead;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import pe.yarinal.crm.dto.crm.request.FusionRegistroRequest;
import pe.yarinal.crm.dto.crm.response.DuplicadoCandidatoResponse;
import pe.yarinal.crm.dto.lead.request.AsignacionLeadRequest;
import pe.yarinal.crm.dto.lead.request.CambioEstadoLeadRequest;
import pe.yarinal.crm.dto.lead.request.ConversionLeadRequest;
import pe.yarinal.crm.dto.lead.request.FiltroLeadRequest;
import pe.yarinal.crm.dto.lead.request.ImportacionCsvLeadRequest;
import pe.yarinal.crm.dto.lead.request.LeadRequest;
import pe.yarinal.crm.dto.lead.request.ReglaScoringLeadRequest;
import pe.yarinal.crm.dto.lead.response.ConversionLeadResponse;
import pe.yarinal.crm.dto.lead.response.EstadoHistorialResponse;
import pe.yarinal.crm.dto.lead.response.ImportacionCsvLeadResponse;
import pe.yarinal.crm.dto.lead.response.LeadResponse;
import pe.yarinal.crm.dto.lead.response.ReglaScoringLeadResponse;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.lead.LeadImportacionCsvService;
import pe.yarinal.crm.service.lead.LeadScoringService;
import pe.yarinal.crm.service.lead.LeadService;

@RestController
@RequestMapping("/api/v1/leads")
@Tag(name = "M1 - Captacion de Leads", description = "Bandeja de leads, importacion CSV, scoring, round-robin y conversion atomica")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class LeadController {

    private final LeadService leadService;
    private final LeadImportacionCsvService importacionCsvService;
    private final LeadScoringService scoringService;

    public LeadController(
            LeadService leadService,
            LeadImportacionCsvService importacionCsvService,
            LeadScoringService scoringService
    ) {
        this.leadService = leadService;
        this.importacionCsvService = importacionCsvService;
        this.scoringService = scoringService;
    }

    @GetMapping
    @PreAuthorize(Permisos.LEAD_LEER)
    @Operation(summary = "Listar leads paginados con filtros de Nivel 1 y Nivel 2")
    public PageResponse<LeadResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) EstadoLead estado,
            @RequestParam(required = false) FuenteLead fuente,
            @RequestParam(required = false) String utmSource,
            @RequestParam(required = false) String utmCampaign,
            @RequestParam(required = false) Integer scoreMin,
            @RequestParam(required = false) Integer scoreMax,
            @RequestParam(required = false) Long propietarioId,
            @RequestParam(required = false) Long equipoId,
            @RequestParam(required = false) Boolean archivado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        FiltroLeadRequest filtro = new FiltroLeadRequest(
                q, estado, fuente, utmSource, utmCampaign, scoreMin, scoreMax,
                propietarioId, equipoId, null, null, null, null, archivado, null, page, size, sort
        );
        return leadService.buscar(filtro);
    }

    @PostMapping("/buscar")
    @PreAuthorize(Permisos.LEAD_LEER)
    @Operation(summary = "Filtrar leads con el motor de filtros universal (Niveles 1, 2 y 3)")
    public PageResponse<LeadResponse> buscarAvanzado(@Valid @RequestBody FiltroLeadRequest filtro) {
        return leadService.buscar(filtro);
    }

    @PostMapping(value = "/exportar-csv", produces = "text/csv")
    @PreAuthorize(Permisos.LEAD_EXPORTAR)
    @Operation(summary = "Exportar en CSV la bandeja filtrada de leads")
    public ResponseEntity<byte[]> exportarCsv(@Valid @RequestBody(required = false) FiltroLeadRequest filtro) {
        String csv = leadService.exportarCsv(filtro);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"leads.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/duplicados")
    @PreAuthorize(Permisos.LEAD_LEER)
    @Operation(summary = "Detectar duplicados por email o telefono normalizado en leads y contactos")
    public List<DuplicadoCandidatoResponse> detectarDuplicados(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) Long excluirId
    ) {
        return leadService.detectarDuplicados(email, telefono, excluirId);
    }

    @PostMapping("/importar/vista-previa")
    @PreAuthorize(Permisos.LEAD_CREAR)
    @Operation(summary = "Analizar CSV con mapeo de columnas sin persistir (reporta errores y duplicados)")
    public ImportacionCsvLeadResponse vistaPreviaCsv(@Valid @RequestBody ImportacionCsvLeadRequest request) {
        return importacionCsvService.vistaPrevia(request);
    }

    @PostMapping("/importar")
    @PreAuthorize(Permisos.LEAD_CREAR)
    @Operation(summary = "Importar lote CSV de leads con reporte de creados, duplicados y filas con error")
    public ImportacionCsvLeadResponse ejecutarImportacionCsv(
            @Valid @RequestBody ImportacionCsvLeadRequest request,
            HttpServletRequest servletRequest
    ) {
        return importacionCsvService.ejecutarImportacion(request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @GetMapping("/reglas-scoring")
    @PreAuthorize(Permisos.LEAD_LEER)
    @Operation(summary = "Listar reglas configurables de lead scoring")
    public List<ReglaScoringLeadResponse> listarReglasScoring() {
        return scoringService.listarReglas();
    }

    @PostMapping("/reglas-scoring")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Crear regla configurable de lead scoring")
    public ResponseEntity<ReglaScoringLeadResponse> crearReglaScoring(
            @Valid @RequestBody ReglaScoringLeadRequest request,
            HttpServletRequest servletRequest
    ) {
        ReglaScoringLeadResponse creada = scoringService.crearRegla(
                request, SecurityUtils.extraerIpHash(servletRequest)
        );
        return ResponseEntity.created(URI.create("/api/v1/leads/reglas-scoring/" + creada.id())).body(creada);
    }

    @PutMapping("/reglas-scoring/{id}")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Actualizar regla configurable de lead scoring")
    public ReglaScoringLeadResponse actualizarReglaScoring(
            @PathVariable Long id,
            @Valid @RequestBody ReglaScoringLeadRequest request,
            HttpServletRequest servletRequest
    ) {
        return scoringService.actualizarRegla(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @DeleteMapping("/reglas-scoring/{id}")
    @PreAuthorize(Permisos.LEAD_ELIMINAR)
    @Operation(summary = "Eliminar regla de lead scoring")
    public ResponseEntity<Void> eliminarReglaScoring(@PathVariable Long id, HttpServletRequest servletRequest) {
        scoringService.eliminarRegla(id, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/recalcular-scoring")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Recalcular el puntaje de todos los leads activos segun reglas vigentes")
    public Map<String, Integer> recalcularScoring(HttpServletRequest servletRequest) {
        int actualizados = scoringService.recalcularTodos(SecurityUtils.extraerIpHash(servletRequest));
        return Map.of("leadsActualizados", actualizados);
    }

    @GetMapping("/{id}")
    @PreAuthorize(Permisos.LEAD_LEER)
    @Operation(summary = "Obtener detalle completo de un lead")
    public LeadResponse obtener(@PathVariable Long id) {
        return leadService.obtenerPorId(id);
    }

    @GetMapping("/{id}/historial-estados")
    @PreAuthorize(Permisos.LEAD_LEER)
    @Operation(summary = "Consultar historial cronologico de transiciones de estado del lead")
    public List<EstadoHistorialResponse> listarHistorialEstados(@PathVariable Long id) {
        return leadService.listarHistorialEstados(id);
    }

    @PostMapping
    @PreAuthorize(Permisos.LEAD_CREAR)
    @Operation(summary = "Registrar lead manualmente con validacion de duplicados, scoring y round-robin opcional")
    public ResponseEntity<LeadResponse> crear(
            @Valid @RequestBody LeadRequest request,
            HttpServletRequest servletRequest
    ) {
        LeadResponse creado = leadService.crear(request, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.created(URI.create("/api/v1/leads/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Actualizar datos y UTM de un lead")
    public LeadResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody LeadRequest request,
            HttpServletRequest servletRequest
    ) {
        return leadService.actualizar(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Transicionar estado del lead validando maquina de estados explicita")
    public LeadResponse cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambioEstadoLeadRequest request,
            HttpServletRequest servletRequest
    ) {
        return leadService.cambiarEstado(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PatchMapping("/{id}/asignar")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Asignar manualmente propietario o equipo a un lead")
    public LeadResponse asignarManual(
            @PathVariable Long id,
            @RequestBody AsignacionLeadRequest request,
            HttpServletRequest servletRequest
    ) {
        return leadService.asignarManual(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/asignar-round-robin")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Asignar automaticamente al siguiente miembro activo del equipo (round-robin)")
    public LeadResponse asignarRoundRobin(
            @PathVariable Long id,
            @RequestParam(required = false) Long equipoId,
            HttpServletRequest servletRequest
    ) {
        return leadService.asignarRoundRobin(id, equipoId, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/fusionar")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Fusionar un lead duplicado secundario dentro del lead maestro")
    public LeadResponse fusionar(
            @PathVariable Long id,
            @Valid @RequestBody FusionRegistroRequest request,
            HttpServletRequest servletRequest
    ) {
        return leadService.fusionar(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/convertir")
    @PreAuthorize(Permisos.LEAD_EDITAR)
    @Operation(summary = "Convertir atomicamente un lead CALIFICADO a Contacto + Empresa (con rollback ACID)")
    public ConversionLeadResponse convertir(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ConversionLeadRequest request,
            HttpServletRequest servletRequest
    ) {
        return leadService.convertir(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/archivar")
    @PreAuthorize(Permisos.LEAD_ELIMINAR)
    @Operation(summary = "Archivar logicamente un lead")
    public LeadResponse archivar(@PathVariable Long id, HttpServletRequest servletRequest) {
        return leadService.cambiarArchivado(id, true, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/restaurar")
    @PreAuthorize(Permisos.LEAD_ELIMINAR)
    @Operation(summary = "Restaurar un lead archivado")
    public LeadResponse restaurar(@PathVariable Long id, HttpServletRequest servletRequest) {
        return leadService.cambiarArchivado(id, false, SecurityUtils.extraerIpHash(servletRequest));
    }
}
