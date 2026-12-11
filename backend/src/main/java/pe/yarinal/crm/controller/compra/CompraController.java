package pe.yarinal.crm.controller.compra;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.compra.CompraDtos.*;
import pe.yarinal.crm.dto.inventario.InventarioDtos.MovimientoStockResponse;
import pe.yarinal.crm.service.compra.CompraService;

@RestController
@RequestMapping("/api/v1/compras")
@Tag(name = "M8 · Compras, Proveedores y Recepciones")
public class CompraController {

    private final CompraService compraService;

    public CompraController(CompraService compraService) {
        this.compraService = compraService;
    }

    @GetMapping("/proveedores")
    @PreAuthorize("hasAuthority('COMPRA:LEER')")
    public List<ProveedorResponse> listarProveedores() {
        return compraService.listarProveedores();
    }

    @PostMapping("/proveedores")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('COMPRA:CREAR')")
    public ProveedorResponse crearProveedor(@Valid @RequestBody ProveedorRequest req) {
        return compraService.crearProveedor(req);
    }

    @PutMapping("/proveedores/{id}")
    @PreAuthorize("hasAuthority('COMPRA:EDITAR')")
    public ProveedorResponse actualizarProveedor(@PathVariable Long id, @Valid @RequestBody ProveedorRequest req) {
        return compraService.actualizarProveedor(id, req);
    }

    @GetMapping("/ordenes")
    @PreAuthorize("hasAuthority('COMPRA:LEER')")
    public List<OrdenCompraResponse> listarOrdenes() {
        return compraService.listarOrdenesCompra();
    }

    @GetMapping("/ordenes/{id}")
    @PreAuthorize("hasAuthority('COMPRA:LEER')")
    public OrdenCompraResponse obtenerOrden(@PathVariable Long id) {
        return compraService.obtenerOrdenCompra(id);
    }

    @PostMapping("/ordenes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('COMPRA:CREAR')")
    public OrdenCompraResponse crearOrden(@Valid @RequestBody OrdenCompraRequest req) {
        return compraService.crearOrdenCompra(req);
    }

    @PostMapping("/ordenes/{id}/confirmar")
    @PreAuthorize("hasAuthority('COMPRA:EDITAR')")
    public OrdenCompraResponse confirmarOrden(@PathVariable Long id) {
        return compraService.confirmarOrdenCompra(id);
    }

    @PostMapping("/ordenes/{id}/cancelar")
    @PreAuthorize("hasAuthority('COMPRA:ELIMINAR')")
    public OrdenCompraResponse cancelarOrden(@PathVariable Long id, @RequestParam(required = false) String motivo) {
        return compraService.cancelarOrdenCompra(id, motivo);
    }

    @PostMapping("/ordenes/{id}/recibir")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('COMPRA:EDITAR')")
    public RecepcionCompraResponse recibirMercaderia(
            @PathVariable Long id,
            @Valid @RequestBody RecepcionCompraRequest req
    ) {
        return compraService.recibirMercaderia(id, req);
    }

    @PostMapping("/ordenes/{id}/devolver")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('COMPRA:EDITAR')")
    public MovimientoStockResponse devolverProveedor(
            @PathVariable Long id,
            @Valid @RequestBody DevolucionProveedorRequest req
    ) {
        return compraService.registrarDevolucionProveedor(id, req);
    }
}
