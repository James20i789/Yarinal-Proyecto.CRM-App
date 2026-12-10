package pe.yarinal.crm.config;

import java.time.Instant;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import pe.yarinal.crm.security.SecurityUtils;

@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "proveedorFechaUtc", auditorAwareRef = "auditorActualProvider")
public class AuditingConfig {

    @Bean
    public DateTimeProvider proveedorFechaUtc() {
        return () -> Optional.of(Instant.now());
    }

    @Bean
    public AuditorAware<Long> auditorActualProvider() {
        return SecurityUtils::obtenerUsuarioIdActual;
    }
}
