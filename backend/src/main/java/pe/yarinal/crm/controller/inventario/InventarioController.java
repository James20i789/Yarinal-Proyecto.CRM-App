package pe.yarinal.crm.controller.inventario;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.inventario.InventarioDtos.*;
import pe.yarinal.crm.service.inventario.InventarioService;

@RestController
@RequestMapping("/api/v1/inventario")
@Tag(name = "M7 · Inventario, Kardex y Conteo Fisico")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping("/almacenes")
    @PreAuthorize("hasAuthority('INVENTARIO:LEER')")
    public List<AlmacenResponse> listarAlmacenes() {
        return inventarioService.listarAlmacenes();
    }

    @PostMapping("/almacenes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('INVENTARIO:CREAR')")
    public AlmacenResponse crearAlmacen(@Valid @RequestBody AlmacenRequest req) {
        return inventarioService.crearAlmacen(req);
    }

    @GetMapping("/ubicaciones")
    @PreAuthorize("hasAuthority('INVENTARIO:LEER')")
    public List<UbicacionResponse> listarUbicaciones(@RequestParam(required = false) Long almacenId) {
        return inventarioService.listarUbicaciones(almacenId);
    }

    @PostMapping("/ubicaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('INVENTARIO:CREAR')")
    public UbicacionResponse crearUbicacion(@Valid @RequestBody UbicacionRequest req) {
        return inventarioService.crearUbicacion(req);
    }

    @GetMapping("/lotes")
    @PreAuthorize("hasAuthority('INVENTARIO:LEER')")
    public List<LoteSerieResponse> listarLotes(@RequestParam Long varianteId) {
        return inventarioService.listarLotes(varianteId);
    }

    @PostMapping("/lotes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('INVENTARIO:CREAR')")
    public LoteSerieResponse crearLote(@Valid @RequestBody LoteSerieRequest req) {
        return inventarioService.crearLote(req);
    }

    @GetMapping("/existencias")
    @PreAuthorize("hasAuthority('INVENTARIO:LEER')")
    public List<ExistenciaResponse> listarExistencias(
            @RequestParam(required = false) Long almacenId,
            @RequestParam(required = false) Long varianteId
    ) {
        return inventarioService.listarExistencias(almacenId, varianteId);
    }

    @PostMapping("/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('INVENTARIO:CREAR')")
    public MovimientoStockResponse registrarMovimiento(@Valid @RequestBody MovimientoStockRequest req) {
        return inventarioService.registrarMovimiento(req);
    }

    @GetMapping("/kardex")
    @PreAuthorize("hasAuthority('INVENTARIO:LEER')")
    public PageResponse<MovimientoStockResponse> consultarKardex(
            @RequestParam(required = false) Long varianteId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return inventarioService.consultarKardex(varianteId, page, size);
    }

    @GetMapping("/conciliacion/{varianteId}")
    @PreAuthorize("hasAuthority('INVENTARIO:LEER')")
    public ConciliacionKardexResponse conciliarKardex(@PathVariable Long varianteId) {
        return inventarioService.conciliarKardex(varianteId);
    }

    @GetMapping("/reabastecimiento")
    @PreAuthorize("hasAuthority('INVENTARIO:LEER')")
    public List<AlertaReabastecimientoResponse> listarReabastecimiento(
            @RequestParam(defaultValue = "false") boolean soloBajoStock
    ) {
        return inventarioService.listarAlertasReabastecimiento(soloBajoStock);
    }

    @PostMapping("/reabastecimiento")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('INVENTARIO:EDITAR')")
    public AlertaReabastecimientoResponse crearReglaReabastecimiento(
            @Valid @RequestBody ReglaReabastecimientoRequest req
    ) {
        return inventarioService.crearReglaReabastecimiento(req);
    }

    @GetMapping("/conteos")
    @PreAuthorize("hasAuthority('INVENTARIO:LEER')")
    public List<ConteoFisicoResponse> listarConteos() {
        return inventarioService.listarConteos();
    }

    @PostMapping("/conteos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('INVENTARIO:CREAR')")
    public ConteoFisicoResponse crearConteo(@Valid @RequestBody ConteoFisicoRequest req) {
        return inventarioService.crearConteo(req);
    }

    @PostMapping("/conteos/{id}/aprobar")
    @PreAuthorize("hasAuthority('INVENTARIO:APROBAR')")
    public ConteoFisicoResponse aprobarConteo(@PathVariable Long id) {
        return inventarioService.aprobarConteo(id);
    }
}
