package pe.yarinal.crm.service.health;

import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.dto.health.DatabaseHealthDto;
import pe.yarinal.crm.dto.health.HealthResponse;
import pe.yarinal.crm.repository.health.DatabaseProbeRepository;

@Service
public class HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);

    private final DatabaseProbeRepository databaseProbeRepository;
    private final AppProperties appProperties;
    private final Environment environment;

    public HealthService(
            DatabaseProbeRepository databaseProbeRepository,
            AppProperties appProperties,
            Environment environment
    ) {
        this.databaseProbeRepository = databaseProbeRepository;
        this.appProperties = appProperties;
        this.environment = environment;
    }

    @Transactional(readOnly = true)
    public HealthResponse verificarEstado() {
        long inicioNanos = System.nanoTime();
        String perfilActivo = resolverPerfilActivo();
        try {
            String motor = databaseProbeRepository.verificarConexionReal();
            long latenciaMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioNanos);
            return new HealthResponse(
                    "UP",
                    appProperties.nombreComercial(),
                    appProperties.version(),
                    perfilActivo,
                    Instant.now(),
                    new DatabaseHealthDto("UP", motor, latenciaMs)
            );
        } catch (RuntimeException ex) {
            long latenciaMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicioNanos);
            log.error("Fallo en la verificacion de conexion a base de datos", ex);
            return new HealthResponse(
                    "DOWN",
                    appProperties.nombreComercial(),
                    appProperties.version(),
                    perfilActivo,
                    Instant.now(),
                    new DatabaseHealthDto("DOWN", "No disponible", latenciaMs)
            );
        }
    }

    private String resolverPerfilActivo() {
        String[] perfiles = environment.getActiveProfiles();
        if (perfiles.length > 0) {
            return String.join(",", perfiles);
        }
        String[] porDefecto = environment.getDefaultProfiles();
        return porDefecto.length > 0 ? String.join(",", porDefecto) : "dev";
    }
}
