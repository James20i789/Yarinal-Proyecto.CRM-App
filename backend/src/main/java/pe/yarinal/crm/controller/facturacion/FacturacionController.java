package pe.yarinal.crm.controller.facturacion;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.*;
import pe.yarinal.crm.service.facturacion.FacturacionService;

@RestController
@RequestMapping("/api/v1/facturacion")
@Tag(name = "M10 · Facturacion Interna, Pagos y Cuentas por Cobrar")
public class FacturacionController {

    private final FacturacionService facturacionService;

    public FacturacionController(FacturacionService facturacionService) {
        this.facturacionService = facturacionService;
    }

    @GetMapping("/facturas")
    @PreAuthorize("hasAuthority('FACTURACION:LEER')")
    public List<FacturaResponse> listarFacturas() {
        return facturacionService.listarFacturas();
    }

    @GetMapping("/facturas/{id}")
    @PreAuthorize("hasAuthority('FACTURACION:LEER')")
    public FacturaResponse obtenerFactura(@PathVariable Long id) {
        return facturacionService.obtenerFactura(id);
    }

    @PostMapping("/facturas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FACTURACION:CREAR')")
    public FacturaResponse emitirFactura(@Valid @RequestBody EmitirFacturaRequest req) {
        return facturacionService.emitirDesdePedido(req);
    }

    @GetMapping("/facturas/{id}/pagos")
    @PreAuthorize("hasAuthority('FACTURACION:LEER')")
    public List<PagoResponse> listarPagos(@PathVariable Long id) {
        return facturacionService.listarPagosFactura(id);
    }

    @PostMapping("/facturas/{id}/pagos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FACTURACION:CREAR')")
    public PagoResponse registrarPago(@PathVariable Long id, @Valid @RequestBody RegistrarPagoRequest req) {
        return facturacionService.registrarPago(id, req);
    }

    @GetMapping("/facturas/{id}/notas-credito")
    @PreAuthorize("hasAuthority('FACTURACION:LEER')")
    public List<NotaCreditoResponse> listarNotasCredito(@PathVariable Long id) {
        return facturacionService.listarNotasCreditoFactura(id);
    }

    @PostMapping("/facturas/{id}/notas-credito")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FACTURACION:CREAR')")
    public NotaCreditoResponse emitirNotaCredito(@PathVariable Long id, @Valid @RequestBody NotaCreditoRequest req) {
        return facturacionService.emitirNotaCredito(id, req);
    }

    @PostMapping("/facturas/{id}/anular")
    @PreAuthorize("hasAuthority('FACTURACION:ELIMINAR')")
    public FacturaResponse anularFactura(@PathVariable Long id, @Valid @RequestBody AnularFacturaRequest req) {
        return facturacionService.anularFactura(id, req);
    }

    @GetMapping("/cuentas-por-cobrar/antiguedad")
    @PreAuthorize("hasAuthority('FACTURACION:LEER')")
    public AntiguedadSaldosResponse obtenerAntiguedad(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte
    ) {
        return facturacionService.obtenerAntiguedadSaldos(fechaCorte);
    }

    @PostMapping("/cuentas-por-cobrar/marcar-vencidas")
    @PreAuthorize("hasAuthority('FACTURACION:CREAR')")
    public Map<String, Object> marcarVencidas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte
    ) {
        int actualizadas = facturacionService.actualizarFacturasVencidas(fechaCorte);
        return Map.of("facturasVencidasActualizadas", actualizadas);
    }
}
