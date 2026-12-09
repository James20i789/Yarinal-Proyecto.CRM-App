package pe.yarinal.crm.config;

import jakarta.validation.constraints.NotBlank;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank String nombreComercial,
        @NotBlank String version,
        @NotBlank String monedaDefecto,
        @NotBlank String zonaHorariaDefecto,
        @NotBlank String corsOrigins
) {

    public List<String> origenesPermitidos() {
        return Arrays.stream(corsOrigins.split(","))
                .map(String::trim)
                .filter(origen -> !origen.isEmpty())
                .toList();
    }
}
