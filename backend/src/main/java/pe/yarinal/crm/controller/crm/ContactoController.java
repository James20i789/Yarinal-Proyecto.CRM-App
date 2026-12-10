package pe.yarinal.crm.controller.crm;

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
import pe.yarinal.crm.dto.crm.request.ConsentimientoRequest;
import pe.yarinal.crm.dto.crm.request.ContactoRequest;
import pe.yarinal.crm.dto.crm.request.FusionRegistroRequest;
import pe.yarinal.crm.dto.crm.request.NotaTimelineRequest;
import pe.yarinal.crm.dto.crm.response.ActividadTimelineResponse;
import pe.yarinal.crm.dto.crm.response.ConsentimientoResponse;
import pe.yarinal.crm.dto.crm.response.ContactoFicha360Response;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.DuplicadoCandidatoResponse;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.crm.ContactoService;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.crm.SegmentacionRfmService;

@RestController
@RequestMapping("/api/v1/crm/contactos")
@Tag(name = "CRM - Contactos", description = "Contactos, ciclo de vida, RFM, fusion, Ley N. 29733 y ficha 360")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class ContactoController {

    private final ContactoService contactoService;
    private final LineaTiempoCrmService lineaTiempoService;
    private final SegmentacionRfmService segmentacionRfmService;

    public ContactoController(
            ContactoService contactoService,
            LineaTiempoCrmService lineaTiempoService,
            SegmentacionRfmService segmentacionRfmService
    ) {
        this.contactoService = contactoService;
        this.lineaTiempoService = lineaTiempoService;
        this.segmentacionRfmService = segmentacionRfmService;
    }

    @GetMapping
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar contactos paginados con filtros de Nivel 1 y Nivel 2")
    public PageResponse<ContactoResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CicloVidaCrm cicloVida,
            @RequestParam(required = false) SegmentoRfm segmentoRfm,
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
                segmentoRfm, null, archivado, creadoUltimosDias, sinActividadDias, null, page, size, sort
        );
        return contactoService.buscar(filtro);
    }

    @PostMapping("/buscar")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Filtrar contactos con el motor universal (Niveles 1, 2 y 3 con propiedades personalizadas)")
    public PageResponse<ContactoResponse> buscarAvanzado(@Valid @RequestBody FiltroRequest filtro) {
        return contactoService.buscar(filtro);
    }

    @PostMapping(value = "/exportar-csv", produces = "text/csv")
    @PreAuthorize(Permisos.CRM_EXPORTAR)
    @Operation(summary = "Exportar en CSV el listado filtrado de contactos")
    public ResponseEntity<byte[]> exportarCsv(@Valid @RequestBody(required = false) FiltroRequest filtro) {
        String csv = contactoService.exportarCsv(filtro);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"contactos.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/duplicados")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Detectar posibles contactos duplicados por email, telefono normalizado o documento")
    public List<DuplicadoCandidatoResponse> detectarDuplicados(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) TipoDocumentoIdentidad tipoDoc,
            @RequestParam(required = false) String numDoc,
            @RequestParam(required = false) Long excluirId
    ) {
        return contactoService.detectarDuplicados(email, telefono, tipoDoc, numDoc, excluirId);
    }

    @PostMapping("/recalcular-rfm")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Recalcular la segmentacion RFM automatica de todos los contactos activos")
    public Map<String, Integer> recalcularRfm(HttpServletRequest servletRequest) {
        int actualizados = segmentacionRfmService.recalcularTodos(SecurityUtils.extraerIpHash(servletRequest));
        return Map.of("contactosActualizados", actualizados);
    }

    @GetMapping("/{id}")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Obtener detalle completo de un contacto")
    public ContactoResponse obtener(@PathVariable Long id) {
        return contactoService.obtenerPorId(id);
    }

    @GetMapping("/{id}/ficha-360")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Consultar ficha 360 del contacto (perfil, empresas, consentimientos, KPIs y linea de tiempo)")
    public ContactoFicha360Response ficha360(@PathVariable Long id) {
        return contactoService.obtenerFicha360(id);
    }

    @PostMapping
    @PreAuthorize(Permisos.CRM_CREAR)
    @Operation(summary = "Crear contacto validando duplicados y propiedades personalizadas")
    public ResponseEntity<ContactoResponse> crear(
            @Valid @RequestBody ContactoRequest request,
            HttpServletRequest servletRequest
    ) {
        ContactoResponse creado = contactoService.crear(request, SecurityUtils.extraerIpHash(servletRequest));
        return ResponseEntity.created(URI.create("/api/v1/crm/contactos/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Actualizar datos, canales, empresas vinculadas y propiedades personalizadas")
    public ContactoResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ContactoRequest request,
            HttpServletRequest servletRequest
    ) {
        return contactoService.actualizar(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PatchMapping("/{id}/ciclo-vida")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Cambiar etapa de ciclo de vida del contacto")
    public ContactoResponse cambiarCicloVida(
            @PathVariable Long id,
            @Valid @RequestBody CambioCicloVidaRequest request,
            HttpServletRequest servletRequest
    ) {
        return contactoService.cambiarCicloVida(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/archivar")
    @PreAuthorize(Permisos.CRM_ELIMINAR)
    @Operation(summary = "Archivar logicamente un contacto")
    public ContactoResponse archivar(@PathVariable Long id, HttpServletRequest servletRequest) {
        return contactoService.cambiarArchivado(id, true, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/restaurar")
    @PreAuthorize(Permisos.CRM_ELIMINAR)
    @Operation(summary = "Restaurar un contacto archivado")
    public ContactoResponse restaurar(@PathVariable Long id, HttpServletRequest servletRequest) {
        return contactoService.cambiarArchivado(id, false, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/anonimizar")
    @PreAuthorize(Permisos.CRM_ELIMINAR)
    @Operation(summary = "Anonimizar irreversiblemente un contacto preservando historial (Ley N. 29733)")
    public ContactoResponse anonimizar(@PathVariable Long id, HttpServletRequest servletRequest) {
        return contactoService.anonimizar(id, SecurityUtils.extraerIpHash(servletRequest));
    }

    @PostMapping("/{id}/fusionar")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Fusionar atomicamente un contacto duplicado dentro del contacto maestro")
    public ContactoResponse fusionar(
            @PathVariable Long id,
            @Valid @RequestBody FusionRegistroRequest request,
            HttpServletRequest servletRequest
    ) {
        return contactoService.fusionar(id, request, SecurityUtils.extraerIpHash(servletRequest));
    }

    @GetMapping("/{id}/consentimientos")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar historial de consentimientos de datos personales del contacto")
    public List<ConsentimientoResponse> listarConsentimientos(@PathVariable Long id) {
        return contactoService.listarConsentimientos(id);
    }

    @PostMapping("/{id}/consentimientos")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Registrar otorgamiento o revocacion de consentimiento (Ley N. 29733)")
    public ResponseEntity<ConsentimientoResponse> registrarConsentimiento(
            @PathVariable Long id,
            @Valid @RequestBody ConsentimientoRequest request,
            HttpServletRequest servletRequest
    ) {
        ConsentimientoResponse creado = contactoService.registrarConsentimiento(
                id, request, SecurityUtils.extraerIpHash(servletRequest)
        );
        return ResponseEntity
                .created(URI.create("/api/v1/crm/contactos/" + id + "/consentimientos/" + creado.id()))
                .body(creado);
    }

    @GetMapping("/{id}/linea-tiempo")
    @PreAuthorize(Permisos.CRM_LEER)
    @Operation(summary = "Listar eventos paginados de la linea de tiempo del contacto")
    public PageResponse<ActividadTimelineResponse> listarLineaTiempo(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return lineaTiempoService.listarPorContacto(id, page, size);
    }

    @PostMapping("/{id}/notas")
    @PreAuthorize(Permisos.CRM_EDITAR)
    @Operation(summary = "Registrar una nota manual en la linea de tiempo del contacto")
    public ResponseEntity<ActividadTimelineResponse> agregarNota(
            @PathVariable Long id,
            @Valid @RequestBody NotaTimelineRequest request
    ) {
        ActividadTimelineResponse nota = lineaTiempoService.agregarNotaContacto(id, request);
        return ResponseEntity
                .created(URI.create("/api/v1/crm/contactos/" + id + "/linea-tiempo/" + nota.id()))
                .body(nota);
    }
}
