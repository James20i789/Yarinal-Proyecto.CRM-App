package pe.yarinal.crm.dto.automatizacion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import pe.yarinal.crm.entity.enums.DisparadorAutomatizacion;
import pe.yarinal.crm.entity.enums.EstadoEnvioCorreo;
import pe.yarinal.crm.entity.enums.ResultadoEjecucionRegla;

public final class AutomatizacionDtos {

    private AutomatizacionDtos() {
    }

    public record PlantillaCorreoRequest(
            @NotBlank @Size(max = 50) String codigo,
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Size(max = 200) String asunto,
            @NotBlank @Size(max = 4000) String cuerpo,
            List<String> variables,
            boolean activo
    ) {
    }

    public record PlantillaCorreoResponse(
            Long id,
            String codigo,
            String nombre,
            String asunto,
            String cuerpo,
            List<String> variables,
            boolean activo,
            Instant fechaActualizacion
    ) {
    }

    public record ReglaAutomatizacionRequest(
            @NotBlank @Size(max = 50) String codigo,
            @NotBlank @Size(max = 150) String nombre,
            @Size(max = 500) String descripcion,
            @NotNull DisparadorAutomatizacion disparador,
            Map<String, Object> condiciones,
            @NotNull Map<String, Object> acciones,
            Long plantillaId,
            boolean activo
    ) {
    }

    public record ReglaAutomatizacionResponse(
            Long id,
            String codigo,
            String nombre,
            String descripcion,
            DisparadorAutomatizacion disparador,
            Map<String, Object> condiciones,
            Map<String, Object> acciones,
            Long plantillaId,
            String plantillaCodigo,
            boolean activo,
            Instant fechaActualizacion
    ) {
    }

    public record ReglaEjecucionResponse(
            Long id,
            Long reglaId,
            String reglaCodigo,
            String reglaNombre,
            String claveIdemp,
            String entidadTipo,
            Long entidadId,
            ResultadoEjecucionRegla resultado,
            String detalle,
            Instant fechaEjecucion
    ) {
    }

    public record EnvioCorreoLogResponse(
            Long id,
            Long reglaEjecucionId,
            Long plantillaId,
            String plantillaCodigo,
            String destinatario,
            String asuntoRenderizado,
            String cuerpoRenderizado,
            EstadoEnvioCorreo estadoEnvio,
            String detalleSmtp,
            Instant fechaRegistro
    ) {
    }

    public record ResumenCicloAutomatizacionResponse(
            int reglasEvaluadas,
            int nuevasEjecuciones,
            int ejecucionesOmitidasPorIdempotencia,
            int tareasGeneradas,
            int correosRegistrados,
            Instant ejecutadoEn
    ) {
    }
}
