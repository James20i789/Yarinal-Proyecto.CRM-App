package pe.yarinal.crm.service.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.dto.health.HealthResponse;
import pe.yarinal.crm.repository.health.DatabaseProbeRepository;

@ExtendWith(MockitoExtension.class)
class HealthServiceTest {

    @Mock
    private DatabaseProbeRepository databaseProbeRepository;

    private HealthService healthService;

    @BeforeEach
    void setUp() {
        AppProperties appProperties = new AppProperties(
                "Yarinal CRM App",
                "0.1.0",
                "PEN",
                "America/Lima",
                "http://localhost:4200"
        );
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");
        healthService = new HealthService(databaseProbeRepository, appProperties, environment);
    }

    @Test
    void debeReportarUpConMotorMysqlCuandoConsultaRealEsExitosa() {
        when(databaseProbeRepository.verificarConexionReal()).thenReturn("MySQL 8.4.3");

        HealthResponse respuesta = healthService.verificarEstado();

        assertThat(respuesta.estado()).isEqualTo("UP");
        assertThat(respuesta.nombreComercial()).isEqualTo("Yarinal CRM App");
        assertThat(respuesta.perfilActivo()).isEqualTo("dev");
        assertThat(respuesta.baseDatos().estado()).isEqualTo("UP");
        assertThat(respuesta.baseDatos().motor()).isEqualTo("MySQL 8.4.3");
    }

    @Test
    void debeReportarDownCuandoFallaLaConexionJdbc() {
        when(databaseProbeRepository.verificarConexionReal())
                .thenThrow(new IllegalStateException("Conexion rechazada"));

        HealthResponse respuesta = healthService.verificarEstado();

        assertThat(respuesta.estado()).isEqualTo("DOWN");
        assertThat(respuesta.baseDatos().estado()).isEqualTo("DOWN");
        assertThat(respuesta.baseDatos().motor()).isEqualTo("No disponible");
    }
}
