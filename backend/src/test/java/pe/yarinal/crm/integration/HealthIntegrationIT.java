package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.yarinal.crm.dto.admin.response.ParametroSistemaResponse;
import pe.yarinal.crm.dto.health.HealthResponse;
import pe.yarinal.crm.service.admin.ParametroSistemaService;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class HealthIntegrationIT {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("yarinal_crm")
            .withUsername("yarinal_test")
            .withPassword("yarinal_test_pass");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ParametroSistemaService parametroSistemaService;

    @Test
    void debeEjecutarFlywayV1YDatosDemoYResponderHealthContraMysql84Real() {
        ResponseEntity<HealthResponse> health = restTemplate.getForEntity("/api/v1/health", HealthResponse.class);

        assertThat(health.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(health.getBody()).isNotNull();
        assertThat(health.getBody().estado()).isEqualTo("UP");
        assertThat(health.getBody().baseDatos().estado()).isEqualTo("UP");
        assertThat(health.getBody().baseDatos().motor()).contains("MySQL 8.4");

        ParametroSistemaResponse moneda = parametroSistemaService.obtenerPorClave("sistema.moneda_base");
        ParametroSistemaResponse modoDemo = parametroSistemaService.obtenerPorClave("demo.modo_activo");
        assertThat(moneda.valor()).isEqualTo("PEN");
        assertThat(modoDemo.valor()).isEqualTo("true");
    }

    @Test
    void debeExponerEspecificacionOpenApiYSwaggerUi() {
        ResponseEntity<String> openApi = restTemplate.getForEntity("/v3/api-docs", String.class);
        ResponseEntity<String> swaggerUi = restTemplate.getForEntity("/swagger-ui/index.html", String.class);

        assertThat(openApi.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(openApi.getBody()).contains("/api/v1/health");
        assertThat(swaggerUi.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
