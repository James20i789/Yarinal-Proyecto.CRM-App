package pe.yarinal.crm.security;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32) String secret,
        @Min(1) @Max(120) long accessTtlMinutes,
        @Min(1) @Max(30) long refreshTtlDays,
        @Min(3) @Max(10) int maxIntentosFallidos,
        @Min(1) @Max(120) long bloqueoMinutos,
        boolean cookieSecure
) {
}
