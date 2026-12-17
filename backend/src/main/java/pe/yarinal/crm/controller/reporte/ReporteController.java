package pe.yarinal.crm.controller.reporte;

import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.reporte.ReporteDtos.*;
import pe.yarinal.crm.service.reporte.ReporteService;

@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "M12 · Reportes SQL y Dashboards Ejecutivos")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/comercial")
    @PreAuthorize("hasAuthority('REPORTE:LEER')")
    public DashboardComercialResponse reporteComercial(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return reporteService.obtenerDashboardComercial(desde, hasta);
    }

    @GetMapping("/inventario")
    @PreAuthorize("hasAuthority('REPORTE:LEER')")
    public DashboardInventarioResponse reporteInventario(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return reporteService.obtenerDashboardInventario(desde, hasta);
    }

    @GetMapping("/cobranza")
    @PreAuthorize("hasAuthority('REPORTE:LEER')")
    public DashboardCobranzaResponse reporteCobranza(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte
    ) {
        return reporteService.obtenerDashboardCobranza(desde, hasta, fechaCorte);
    }

    @GetMapping(value = "/exportar-csv", produces = "text/csv")
    @PreAuthorize("hasAuthority('REPORTE:EXPORTAR')")
    public ResponseEntity<byte[]> exportarCsv(
            @RequestParam(defaultValue = "COMERCIAL") TipoReporteCsv tipo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte
    ) {
        String csv = reporteService.exportarCsv(tipo, desde, hasta, fechaCorte);
        String nombreArchivo = "reporte-" + tipo.name().toLowerCase() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombreArchivo + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
