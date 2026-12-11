package pe.yarinal.crm.controller.pipeline;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.dto.pipeline.request.EtapaPipelineRequest;
import pe.yarinal.crm.dto.pipeline.request.MotivoCierreRequest;
import pe.yarinal.crm.dto.pipeline.request.PipelineRequest;
import pe.yarinal.crm.dto.pipeline.response.EtapaPipelineResponse;
import pe.yarinal.crm.dto.pipeline.response.MotivoCierreResponse;
import pe.yarinal.crm.dto.pipeline.response.PipelineResponse;
import pe.yarinal.crm.entity.enums.TipoMotivoCierre;
import pe.yarinal.crm.service.pipeline.PipelineService;

@RestController
@RequestMapping("/api/v1/pipelines")
@Tag(name = "M3 · Pipelines y Etapas", description = "Gestion de embudos comerciales, etapas y motivos de cierre")
public class PipelineController {

    private final PipelineService pipelineService;

    public PipelineController(PipelineService pipelineService) {
        this.pipelineService = pipelineService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    @Operation(summary = "Listar pipelines con sus etapas ordenadas")
    public List<PipelineResponse> listar() {
        return pipelineService.listarPipelines();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    @Operation(summary = "Obtener un pipeline por identificador")
    public PipelineResponse obtener(@PathVariable Long id) {
        return pipelineService.obtenerPipeline(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PIPELINE:CREAR')")
    @Operation(summary = "Crear un nuevo pipeline con etapas opcionales")
    public PipelineResponse crear(@Valid @RequestBody PipelineRequest req) {
        return pipelineService.crearPipeline(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PIPELINE:EDITAR')")
    @Operation(summary = "Actualizar nombre, descripcion o estado de un pipeline")
    public PipelineResponse actualizar(@PathVariable Long id, @Valid @RequestBody PipelineRequest req) {
        return pipelineService.actualizarPipeline(id, req);
    }

    @PostMapping("/{id}/etapas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PIPELINE:ELIMINAR')")
    @Operation(summary = "Agregar una etapa al pipeline")
    public EtapaPipelineResponse crearEtapa(@PathVariable Long id, @Valid @RequestBody EtapaPipelineRequest req) {
        return pipelineService.crearEtapa(id, req);
    }

    @PutMapping("/{id}/etapas/{etapaId}")
    @PreAuthorize("hasAuthority('PIPELINE:ELIMINAR')")
    @Operation(summary = "Actualizar una etapa existente del pipeline")
    public EtapaPipelineResponse actualizarEtapa(
            @PathVariable Long id,
            @PathVariable Long etapaId,
            @Valid @RequestBody EtapaPipelineRequest req
    ) {
        return pipelineService.actualizarEtapa(id, etapaId, req);
    }

    @GetMapping("/motivos-cierre")
    @PreAuthorize("hasAuthority('PIPELINE:LEER')")
    @Operation(summary = "Listar motivos de cierre disponibles")
    public List<MotivoCierreResponse> listarMotivos(@RequestParam(required = false) TipoMotivoCierre tipo) {
        return pipelineService.listarMotivosCierre(tipo);
    }

    @PostMapping("/motivos-cierre")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PIPELINE:ELIMINAR')")
    @Operation(summary = "Registrar un nuevo motivo de cierre")
    public MotivoCierreResponse crearMotivo(@Valid @RequestBody MotivoCierreRequest req) {
        return pipelineService.crearMotivoCierre(req);
    }
}
