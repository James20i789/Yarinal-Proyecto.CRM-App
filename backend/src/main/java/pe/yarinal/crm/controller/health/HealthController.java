package pe.yarinal.crm.controller.health;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.dto.health.HealthResponse;
import pe.yarinal.crm.service.health.HealthService;

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Infraestructura", description = "Verificacion operativa del servicio y conexion real a base de datos")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    @Operation(
            summary = "Verificar estado del sistema y base de datos",
            description = "Ejecuta una consulta real contra MySQL 8.4 y devuelve el estado operativo del servicio."
    )
    @ApiResponse(responseCode = "200", description = "Servicio y base de datos operativos")
    @ApiResponse(responseCode = "503", description = "Base de datos no disponible")
    public ResponseEntity<HealthResponse> consultarSalud() {
        HealthResponse respuesta = healthService.verificarEstado();
        HttpStatus status = "UP".equals(respuesta.estado())
                ? HttpStatus.OK
                : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(respuesta);
    }
}
