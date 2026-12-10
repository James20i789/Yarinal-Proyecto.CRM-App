package pe.yarinal.crm.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.config.OpenApiConfig;
import pe.yarinal.crm.dto.admin.response.AuditoriaResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.security.Permisos;
import pe.yarinal.crm.service.common.AuditoriaService;

@RestController
@RequestMapping("/api/v1/admin/auditoria")
@Tag(name = "Administracion - Auditoria", description = "Bitacora inmutable de eventos de seguridad y cambios criticos")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @GetMapping
    @PreAuthorize(Permisos.AUDITORIA_LEER)
    @Operation(summary = "Consultar bitacora de auditoria con filtros por entidad, accion, usuario y rango UTC")
    public PageResponse<AuditoriaResponse> buscar(
            @RequestParam(required = false) String entidad,
            @RequestParam(required = false) Long entidadId,
            @RequestParam(required = false) String accion,
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant hasta,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new SolicitudInvalidaException("El parametro 'desde' no puede ser posterior a 'hasta'.");
        }
        return auditoriaService.buscar(entidad, entidadId, accion, usuarioId, desde, hasta, q, page, size, sort);
    }
}
