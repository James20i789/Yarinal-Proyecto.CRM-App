package pe.yarinal.crm.controller.tarea;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.tarea.request.CambioEstadoTareaRequest;
import pe.yarinal.crm.dto.tarea.request.CompletarTareaRequest;
import pe.yarinal.crm.dto.tarea.request.FiltroTareaRequest;
import pe.yarinal.crm.dto.tarea.request.TareaRequest;
import pe.yarinal.crm.dto.tarea.response.MisTareasHoyResponse;
import pe.yarinal.crm.dto.tarea.response.TareaResponse;
import pe.yarinal.crm.service.tarea.TareaService;

@RestController
@RequestMapping("/api/v1/tareas")
@Tag(name = "M4 · Tareas y Agenda", description = "Gestion de tareas polimorficas, agenda operativa y Mis Tareas de Hoy")
public class TareaController {

    private final TareaService tareaService;

    public TareaController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    @PostMapping("/buscar")
    @PreAuthorize("hasAuthority('ACTIVIDAD:LEER')")
    @Operation(summary = "Buscar tareas con filtros y paginacion")
    public PageResponse<TareaResponse> buscar(@RequestBody(required = false) FiltroTareaRequest filtro) {
        return tareaService.buscarTareas(filtro);
    }

    @GetMapping("/mis-tareas-hoy")
    @PreAuthorize("hasAuthority('ACTIVIDAD:LEER')")
    @Operation(summary = "Obtener bandeja Mis Tareas de Hoy agrupada en vencidas, hoy y proximas")
    public MisTareasHoyResponse misTareasHoy(@RequestParam(required = false) Long responsableId) {
        return tareaService.obtenerMisTareasHoy(responsableId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ACTIVIDAD:LEER')")
    @Operation(summary = "Obtener detalle de una tarea")
    public TareaResponse obtener(@PathVariable Long id) {
        return tareaService.obtenerDetalle(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ACTIVIDAD:CREAR')")
    @Operation(summary = "Crear una tarea vinculada a contacto, empresa, lead u oportunidad")
    public TareaResponse crear(@Valid @RequestBody TareaRequest req) {
        return tareaService.crearTarea(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ACTIVIDAD:EDITAR')")
    @Operation(summary = "Actualizar una tarea")
    public TareaResponse actualizar(@PathVariable Long id, @Valid @RequestBody TareaRequest req) {
        return tareaService.actualizarTarea(id, req);
    }

    @PatchMapping("/{id}/completar")
    @PreAuthorize("hasAuthority('ACTIVIDAD:EDITAR')")
    @Operation(summary = "Completar una tarea y registrar actividad en la linea de tiempo")
    public TareaResponse completar(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CompletarTareaRequest req
    ) {
        return tareaService.completarTarea(id, req);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAuthority('ACTIVIDAD:EDITAR')")
    @Operation(summary = "Cambiar estado de una tarea")
    public TareaResponse cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambioEstadoTareaRequest req
    ) {
        return tareaService.cambiarEstado(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ACTIVIDAD:ELIMINAR')")
    @Operation(summary = "Archivar o eliminar una tarea")
    public void archivar(@PathVariable Long id) {
        tareaService.archivarTarea(id);
    }
}
