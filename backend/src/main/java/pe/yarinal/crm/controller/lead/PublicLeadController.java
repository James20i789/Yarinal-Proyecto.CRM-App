package pe.yarinal.crm.controller.lead;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.dto.lead.request.LeadPublicoRequest;
import pe.yarinal.crm.dto.lead.response.LeadPublicoResponse;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.lead.LeadService;

@RestController
@RequestMapping("/api/v1/public/leads")
@Tag(name = "Captacion Publica de Leads", description = "Endpoint publico embebible con honeypot, validacion estricta y limite de tasa")
public class PublicLeadController {

    private final LeadService leadService;

    public PublicLeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @PostMapping
    @Operation(summary = "Registrar lead desde formulario web publico embebible (con honeypot y rate limit)")
    public ResponseEntity<LeadPublicoResponse> captarLeadPublico(
            @Valid @RequestBody LeadPublicoRequest request,
            HttpServletRequest servletRequest
    ) {
        String ipCliente = extraerIpCliente(servletRequest);
        LeadPublicoResponse respuesta = leadService.crearDesdeFormularioPublico(
                request, ipCliente, SecurityUtils.extraerIpHash(servletRequest)
        );
        return ResponseEntity
                .created(URI.create("/api/v1/public/leads/" + respuesta.referenciaId()))
                .body(respuesta);
    }

    private String extraerIpCliente(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
