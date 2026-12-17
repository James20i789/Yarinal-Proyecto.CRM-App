package pe.yarinal.crm.controller.postventa;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.postventa.PostventaDtos.*;
import pe.yarinal.crm.entity.enums.EstadoTicket;
import pe.yarinal.crm.service.postventa.PostventaService;

@RestController
@RequestMapping("/api/v1/tickets")
@Tag(name = "M11 · Postventa y Tickets con SLA")
public class PostventaController {

    private final PostventaService postventaService;

    public PostventaController(PostventaService postventaService) {
        this.postventaService = postventaService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('POSTVENTA:LEER')")
    public List<TicketResponse> listarTickets(@RequestParam(required = false) EstadoTicket estado) {
        return postventaService.listarTickets(estado);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('POSTVENTA:LEER')")
    public TicketResponse obtenerTicket(@PathVariable Long id) {
        return postventaService.obtenerTicket(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('POSTVENTA:CREAR')")
    public TicketResponse crearTicket(@Valid @RequestBody TicketRequest req) {
        return postventaService.crearTicket(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('POSTVENTA:EDITAR')")
    public TicketResponse actualizarTicket(@PathVariable Long id, @Valid @RequestBody TicketRequest req) {
        return postventaService.actualizarTicket(id, req);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAuthority('POSTVENTA:EDITAR')")
    public TicketResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstadoTicketRequest req) {
        return postventaService.cambiarEstado(id, req);
    }
}
