package pe.yarinal.crm.controller.venta;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.venta.VentaDtos.*;
import pe.yarinal.crm.entity.enums.EstadoCotizacion;
import pe.yarinal.crm.service.venta.VentaService;

@RestController
@RequestMapping("/api/v1/ventas")
@Tag(name = "M9 · Cotizaciones, Pedidos, Reservas y Entregas")
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @GetMapping("/cotizaciones")
    @PreAuthorize("hasAuthority('VENTA:LEER')")
    public List<CotizacionResponse> listarCotizaciones() {
        return ventaService.listarCotizaciones();
    }

    @GetMapping("/cotizaciones/{id}")
    @PreAuthorize("hasAuthority('VENTA:LEER')")
    public CotizacionResponse obtenerCotizacion(@PathVariable Long id) {
        return ventaService.obtenerCotizacion(id);
    }

    @PostMapping("/cotizaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('VENTA:CREAR')")
    public CotizacionResponse crearCotizacion(@Valid @RequestBody CotizacionRequest req) {
        return ventaService.crearCotizacion(req);
    }

    @PostMapping("/cotizaciones/{id}/nueva-version")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('VENTA:CREAR')")
    public CotizacionResponse nuevaVersion(@PathVariable Long id, @Valid @RequestBody CotizacionRequest req) {
        return ventaService.crearNuevaVersionCotizacion(id, req);
    }

    @PatchMapping("/cotizaciones/{id}/estado")
    @PreAuthorize("hasAuthority('VENTA:EDITAR')")
    public CotizacionResponse cambiarEstadoCotizacion(
            @PathVariable Long id,
            @RequestParam EstadoCotizacion estado,
            @RequestParam(required = false) String motivo
    ) {
        return ventaService.cambiarEstadoCotizacion(id, estado, motivo);
    }

    @PostMapping("/cotizaciones/{id}/convertir-pedido")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('VENTA:CREAR')")
    public PedidoResponse convertirAPedido(
            @PathVariable Long id,
            @Valid @RequestBody ConvertirCotizacionRequest req
    ) {
        return ventaService.convertirCotizacionAPedido(id, req);
    }

    @GetMapping("/pedidos")
    @PreAuthorize("hasAuthority('VENTA:LEER')")
    public List<PedidoResponse> listarPedidos() {
        return ventaService.listarPedidos();
    }

    @GetMapping("/pedidos/{id}")
    @PreAuthorize("hasAuthority('VENTA:LEER')")
    public PedidoResponse obtenerPedido(@PathVariable Long id) {
        return ventaService.obtenerPedido(id);
    }

    @PostMapping("/pedidos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('VENTA:CREAR')")
    public PedidoResponse crearPedido(@Valid @RequestBody PedidoRequest req) {
        return ventaService.crearPedidoDirecto(req);
    }

    @PostMapping("/pedidos/{id}/confirmar")
    @PreAuthorize("hasAuthority('VENTA:EDITAR')")
    public PedidoResponse confirmarPedido(@PathVariable Long id) {
        return ventaService.confirmarPedido(id);
    }

    @PostMapping("/pedidos/{id}/entregar")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('VENTA:EDITAR')")
    public EntregaVentaResponse registrarEntrega(
            @PathVariable Long id,
            @Valid @RequestBody EntregaVentaRequest req
    ) {
        return ventaService.registrarEntrega(id, req);
    }

    @PostMapping("/pedidos/{id}/cancelar")
    @PreAuthorize("hasAuthority('VENTA:ELIMINAR')")
    public PedidoResponse cancelarPedido(
            @PathVariable Long id,
            @RequestParam(required = false) String motivo
    ) {
        return ventaService.cancelarPedido(id, motivo);
    }
}
