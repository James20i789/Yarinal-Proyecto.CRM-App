package pe.yarinal.crm.dto.pipeline.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record OportunidadRequest(
        @NotBlank(message = "El nombre de la oportunidad es obligatorio.")
        @Size(max = 200)
        String nombre,
        @NotNull(message = "El pipeline es obligatorio.")
        Long pipelineId,
        @NotNull(message = "La etapa es obligatoria.")
        Long etapaId,
        Long contactoId,
        Long empresaId,
        Long leadOrigenId,
        @NotNull(message = "El monto es obligatorio.")
        @DecimalMin(value = "0.00", message = "El monto no puede ser negativo.")
        BigDecimal monto,
        @Size(min = 3, max = 3)
        String moneda,
        @DecimalMin(value = "0.00")
        @DecimalMax(value = "100.00")
        BigDecimal probabilidad,
        LocalDate fechaCierreEsp,
        Long propietarioId,
        Long equipoId,
        @Size(max = 2000)
        String notas
) {
}
