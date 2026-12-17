package pe.yarinal.crm.controller.automatizacion;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.automatizacion.AutomatizacionDtos.*;
import pe.yarinal.crm.service.automatizacion.AutomatizacionService;

@RestController
@RequestMapping("/api/v1/automatizacion")
@Tag(name = "M5 · Motor de Automatizacion Idempotente y Plantillas")
public class AutomatizacionController {

    private final AutomatizacionService automatizacionService;

    public AutomatizacionController(AutomatizacionService automatizacionService) {
        this.automatizacionService = automatizacionService;
    }

    @GetMapping("/plantillas")
    @PreAuthorize("hasAuthority('AUTOMATIZACION:LEER')")
    public List<PlantillaCorreoResponse> listarPlantillas() {
        return automatizacionService.listarPlantillas();
    }

    @PostMapping("/plantillas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('AUTOMATIZACION:CREAR')")
    public PlantillaCorreoResponse crearPlantilla(@Valid @RequestBody PlantillaCorreoRequest req) {
        return automatizacionService.crearPlantilla(req);
    }

    @PutMapping("/plantillas/{id}")
    @PreAuthorize("hasAuthority('AUTOMATIZACION:EDITAR')")
    public PlantillaCorreoResponse actualizarPlantilla(
            @PathVariable Long id,
            @Valid @RequestBody PlantillaCorreoRequest req
    ) {
        return automatizacionService.actualizarPlantilla(id, req);
    }

    @GetMapping("/reglas")
    @PreAuthorize("hasAuthority('AUTOMATIZACION:LEER')")
    public List<ReglaAutomatizacionResponse> listarReglas() {
        return automatizacionService.listarReglas();
    }

    @PostMapping("/reglas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('AUTOMATIZACION:CREAR')")
    public ReglaAutomatizacionResponse crearRegla(@Valid @RequestBody ReglaAutomatizacionRequest req) {
        return automatizacionService.crearRegla(req);
    }

    @PutMapping("/reglas/{id}")
    @PreAuthorize("hasAuthority('AUTOMATIZACION:EDITAR')")
    public ReglaAutomatizacionResponse actualizarRegla(
            @PathVariable Long id,
            @Valid @RequestBody ReglaAutomatizacionRequest req
    ) {
        return automatizacionService.actualizarRegla(id, req);
    }

    @PatchMapping("/reglas/{id}/estado")
    @PreAuthorize("hasAuthority('AUTOMATIZACION:EDITAR')")
    public ReglaAutomatizacionResponse cambiarEstadoRegla(
            @PathVariable Long id,
            @RequestParam boolean activo
    ) {
        return automatizacionService.cambiarEstadoRegla(id, activo);
    }

    @DeleteMapping("/reglas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('AUTOMATIZACION:ELIMINAR')")
    public void eliminarRegla(@PathVariable Long id) {
        automatizacionService.eliminarRegla(id);
    }

    @PostMapping("/ejecutar-ciclo")
    @PreAuthorize("hasAuthority('AUTOMATIZACION:EDITAR')")
    public ResumenCicloAutomatizacionResponse ejecutarCicloManual() {
        return automatizacionService.ejecutarCicloProgramado();
    }

    @GetMapping("/ejecuciones")
    @PreAuthorize("hasAuthority('AUTOMATIZACION:LEER')")
    public List<ReglaEjecucionResponse> listarEjecuciones(@RequestParam(required = false) Long reglaId) {
        return automatizacionService.listarEjecuciones(reglaId);
    }

    @GetMapping("/correos-log")
    @PreAuthorize("hasAuthority('AUTOMATIZACION:LEER')")
    public List<EnvioCorreoLogResponse> listarCorreosLog() {
        return automatizacionService.listarCorreosRegistrados();
    }
}
