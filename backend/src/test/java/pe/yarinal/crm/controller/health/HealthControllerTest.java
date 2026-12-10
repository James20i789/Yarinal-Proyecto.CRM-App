package pe.yarinal.crm.controller.health;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.config.CorsConfig;
import pe.yarinal.crm.dto.health.DatabaseHealthDto;
import pe.yarinal.crm.dto.health.HealthResponse;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.health.HealthService;

@WebMvcTest(controllers = HealthController.class)
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @Test
    void debeRetornar200CuandoBaseDeDatosEstaOperativa() throws Exception {
        HealthResponse respuesta = new HealthResponse(
                "UP",
                "Yarinal CRM App",
                "0.1.0",
                "dev",
                Instant.parse("2026-12-09T20:00:00Z"),
                new DatabaseHealthDto("UP", "MySQL 8.4.3", 4L)
        );
        when(healthService.verificarEstado()).thenReturn(respuesta);

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("UP"))
                .andExpect(jsonPath("$.nombreComercial").value("Yarinal CRM App"))
                .andExpect(jsonPath("$.baseDatos.estado").value("UP"))
                .andExpect(jsonPath("$.baseDatos.motor").value("MySQL 8.4.3"));
    }

    @Test
    void debeRetornar503CuandoBaseDeDatosNoResponde() throws Exception {
        HealthResponse respuesta = new HealthResponse(
                "DOWN",
                "Yarinal CRM App",
                "0.1.0",
                "dev",
                Instant.parse("2026-12-09T20:00:00Z"),
                new DatabaseHealthDto("DOWN", "No disponible", 12L)
        );
        when(healthService.verificarEstado()).thenReturn(respuesta);

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.estado").value("DOWN"))
                .andExpect(jsonPath("$.baseDatos.estado").value("DOWN"));
    }

    @Test
    void debeRetornarProblemDetail401EnRutasProtegidasSinToken() throws Exception {
        mockMvc.perform(get("/api/v1/contactos"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("No autenticado"));
    }
}
