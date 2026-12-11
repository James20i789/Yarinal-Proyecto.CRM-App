package pe.yarinal.crm.controller.pipeline;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.lead.response.EstadoHistorialResponse;
import pe.yarinal.crm.dto.pipeline.request.*;
import pe.yarinal.crm.dto.pipeline.response.*;
import pe.yarinal.crm.service.pipeline.OportunidadService;

@RestController
@RequestMapping("/api/v1/oportunidades")
@Tag(name = "M3 · Oportunidades y Kanban")
public class OportunidadController {

    private final OportunidadService oportunidadService;

    public OportunidadController(OportunidadService oportunidadService) {
        this.oportunidadService = oportunidadService;
    }

    @PostMapping("/buscar")
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    public PageResponse<OportunidadResponse> buscar(@RequestBody(required = false) FiltroOportunidadRequest filtro) {
        return oportunidadService.buscarOportunidades(filtro);
    }

    @GetMapping("/kanban")
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    public TableroKanbanResponse kanban(@RequestParam(required = false) Long pipelineId) {
        return oportunidadService.obtenerTableroKanban(pipelineId);
    }

    @GetMapping("/forecast")
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    public ForecastPipelineResponse forecast(@RequestParam(required = false) Long pipelineId) {
        return oportunidadService.obtenerForecast(pipelineId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    public OportunidadResponse obtener(@PathVariable Long id) {
        return oportunidadService.obtenerDetalle(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PIPELINE:CREAR')")
    public OportunidadResponse crear(@Valid @RequestBody OportunidadRequest req) {
        return oportunidadService.crearOportunidad(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PIPELINE:EDITAR')")
    public OportunidadResponse actualizar(@PathVariable Long id, @Valid @RequestBody OportunidadRequest req) {
        return oportunidadService.actualizarOportunidad(id, req);
    }

    @PatchMapping("/{id}/mover-etapa")
    @PreAuthorize("hasAuthority('PIPELINE:EDITAR')")
    public OportunidadResponse moverEtapa(@PathVariable Long id, @Valid @RequestBody MoverEtapaRequest req) {
        return oportunidadService.moverEtapa(id, req);
    }

    @PostMapping("/{id}/cerrar")
    @PreAuthorize("hasAuthority('PIPELINE:EDITAR')")
    public OportunidadResponse cerrar(@PathVariable Long id, @Valid @RequestBody CerrarOportunidadRequest req) {
        return oportunidadService.cerrarOportunidad(id, req);
    }

    @PostMapping("/{id}/reabrir")
    @PreAuthorize("hasAuthority('PIPELINE:ELIMINAR')")
    public OportunidadResponse reabrir(@PathVariable Long id, @Valid @RequestBody ReabrirOportunidadRequest req) {
        return oportunidadService.reabrirOportunidad(id, req);
    }

    @PostMapping("/{id}/archivar")
    @PreAuthorize("hasAuthority('PIPELINE:EDITAR')")
    public OportunidadResponse archivar(@PathVariable Long id) {
        return oportunidadService.archivar(id, true);
    }

    @PostMapping("/{id}/restaurar")
    @PreAuthorize("hasAuthority('PIPELINE:EDITAR')")
    public OportunidadResponse restaurar(@PathVariable Long id) {
        return oportunidadService.archivar(id, false);
    }

    @GetMapping("/{id}/historial-etapas")
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    public List<OportunidadEtapaHistorialResponse> historialEtapas(@PathVariable Long id) {
        return oportunidadService.listarHistorialEtapas(id);
    }

    @GetMapping("/{id}/historial-estados")
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    public List<EstadoHistorialResponse> historialEstados(@PathVariable Long id) {
        return oportunidadService.listarHistorialEstados(id);
    }

    @PostMapping("/exportar-csv")
    @PreAuthorize("hasAuthority('PIPELINE:EXPORTAR')")
    public ResponseEntity<byte[]> exportarCsv(@RequestBody(required = false) FiltroOportunidadRequest filtro) {
        byte[] csv = oportunidadService.exportarCsv(filtro);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"oportunidades-yarinal.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
