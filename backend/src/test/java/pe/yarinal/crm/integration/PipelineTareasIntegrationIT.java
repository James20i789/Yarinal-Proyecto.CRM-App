package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.lead.response.EstadoHistorialResponse;
import pe.yarinal.crm.dto.pipeline.request.CerrarOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.request.MoverEtapaRequest;
import pe.yarinal.crm.dto.pipeline.request.OportunidadRequest;
import pe.yarinal.crm.dto.pipeline.request.ReabrirOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.response.EtapaPipelineResponse;
import pe.yarinal.crm.dto.pipeline.response.ForecastPipelineResponse;
import pe.yarinal.crm.dto.pipeline.response.MotivoCierreResponse;
import pe.yarinal.crm.dto.pipeline.response.OportunidadEtapaHistorialResponse;
import pe.yarinal.crm.dto.pipeline.response.OportunidadResponse;
import pe.yarinal.crm.dto.pipeline.response.PipelineResponse;
import pe.yarinal.crm.dto.pipeline.response.TableroKanbanResponse;
import pe.yarinal.crm.dto.tarea.request.CompletarTareaRequest;
import pe.yarinal.crm.dto.tarea.request.TareaRequest;
import pe.yarinal.crm.dto.tarea.response.MisTareasHoyResponse;
import pe.yarinal.crm.dto.tarea.response.TareaResponse;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;
import pe.yarinal.crm.entity.enums.EstadoTarea;
import pe.yarinal.crm.entity.enums.PrioridadTarea;
import pe.yarinal.crm.entity.enums.TipoTarea;
import pe.yarinal.crm.repository.crm.ActividadRepository;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class PipelineTareasIntegrationIT {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("yarinal_crm")
            .withUsername("yarinal_test")
            .withPassword("yarinal_test_pass");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ActividadRepository actividadRepository;

    @Test
    void flujoCompletoPipelineKanbanForecastCierreReaperturaYTareasSobreMysql84() {
        HttpHeaders headersGerente = autenticar("gerente", "YarinalDemo2026!");

        // 1. Verificar pipeline principal y sus 6 etapas sembradas por V5
        ResponseEntity<List<PipelineResponse>> respPipelines = restTemplate.exchange(
                "/api/v1/pipelines",
                HttpMethod.GET,
                new HttpEntity<>(headersGerente),
                new ParameterizedTypeReference<>() {}
        );
        assertThat(respPipelines.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respPipelines.getBody()).isNotEmpty();

        PipelineResponse principal = respPipelines.getBody().getFirst();
        assertThat(principal.nombre()).isEqualTo("Pipeline Comercial Principal");
        assertThat(principal.etapas()).hasSize(6);

        EtapaPipelineResponse prospeccion = principal.etapas().stream()
                .filter(e -> e.nombre().equals("Prospeccion")).findFirst().orElseThrow();
        EtapaPipelineResponse propuesta = principal.etapas().stream()
                .filter(e -> e.nombre().equals("Propuesta Enviada")).findFirst().orElseThrow();

        // 2. Crear oportunidad en Prospeccion sin fechaCierreEsp
        OportunidadRequest crearReq = new OportunidadRequest(
                "Implementacion ERP Industrial IT",
                principal.id(),
                prospeccion.id(),
                null,
                null,
                null,
                new BigDecimal("50000.00"),
                "PEN",
                null,
                null,
                null,
                null,
                "Oportunidad de integracion MySQL 8.4"
        );
        ResponseEntity<OportunidadResponse> respCrear = restTemplate.exchange(
                "/api/v1/oportunidades",
                HttpMethod.POST,
                new HttpEntity<>(crearReq, headersGerente),
                OportunidadResponse.class
        );
        assertThat(respCrear.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        OportunidadResponse creada = respCrear.getBody();
        assertThat(creada).isNotNull();
        assertThat(creada.probabilidad()).isEqualByComparingTo("10.00");
        assertThat(creada.montoPonderado()).isEqualByComparingTo("5000.00");

        // 3. Intentar mover a Propuesta Enviada sin fechaCierreEsp debe fallar con 400
        ResponseEntity<ProblemDetail> respFalloMover = restTemplate.exchange(
                "/api/v1/oportunidades/" + creada.id() + "/mover-etapa",
                HttpMethod.PATCH,
                new HttpEntity<>(new MoverEtapaRequest(propuesta.id(), "Intento sin fecha"), headersGerente),
                ProblemDetail.class
        );
        assertThat(respFalloMover.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // 4. Actualizar fechaCierreEsp y mover exitosamente a Propuesta Enviada (50%)
        OportunidadRequest actualizarReq = new OportunidadRequest(
                creada.nombre(),
                principal.id(),
                prospeccion.id(),
                null,
                null,
                null,
                new BigDecimal("50000.00"),
                "PEN",
                null,
                LocalDate.now().plusDays(20),
                null,
                null,
                "Con fecha de cierre definida"
        );
        restTemplate.exchange(
                "/api/v1/oportunidades/" + creada.id(),
                HttpMethod.PUT,
                new HttpEntity<>(actualizarReq, headersGerente),
                OportunidadResponse.class
        );

        ResponseEntity<OportunidadResponse> respMovida = restTemplate.exchange(
                "/api/v1/oportunidades/" + creada.id() + "/mover-etapa",
                HttpMethod.PATCH,
                new HttpEntity<>(new MoverEtapaRequest(propuesta.id(), "Propuesta enviada al cliente"), headersGerente),
                OportunidadResponse.class
        );
        assertThat(respMovida.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respMovida.getBody().probabilidad()).isEqualByComparingTo("50.00");
        assertThat(respMovida.getBody().montoPonderado()).isEqualByComparingTo("25000.00");

        // 5. Verificar historial de permanencia en etapas
        ResponseEntity<List<OportunidadEtapaHistorialResponse>> respHistEtapas = restTemplate.exchange(
                "/api/v1/oportunidades/" + creada.id() + "/historial-etapas",
                HttpMethod.GET,
                new HttpEntity<>(headersGerente),
                new ParameterizedTypeReference<>() {}
        );
        assertThat(respHistEtapas.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respHistEtapas.getBody()).hasSize(2);

        // 6. Verificar tablero Kanban y Forecast ponderado
        ResponseEntity<TableroKanbanResponse> respKanban = restTemplate.exchange(
                "/api/v1/oportunidades/kanban?pipelineId=" + principal.id(),
                HttpMethod.GET,
                new HttpEntity<>(headersGerente),
                TableroKanbanResponse.class
        );
        assertThat(respKanban.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respKanban.getBody().forecastPonderadoTotal()).isGreaterThanOrEqualTo(new BigDecimal("25000.00"));

        ResponseEntity<ForecastPipelineResponse> respForecast = restTemplate.exchange(
                "/api/v1/oportunidades/forecast?pipelineId=" + principal.id(),
                HttpMethod.GET,
                new HttpEntity<>(headersGerente),
                ForecastPipelineResponse.class
        );
        assertThat(respForecast.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respForecast.getBody().porEtapa()).isNotEmpty();

        // 7. Cerrar como GANADA con motivo del catalogo y luego reabrir con GERENTE_VENTAS
        ResponseEntity<List<MotivoCierreResponse>> respMotivos = restTemplate.exchange(
                "/api/v1/pipelines/motivos-cierre?tipo=GANADA",
                HttpMethod.GET,
                new HttpEntity<>(headersGerente),
                new ParameterizedTypeReference<>() {}
        );
        Long motivoGanadaId = respMotivos.getBody().getFirst().id();

        ResponseEntity<OportunidadResponse> respCerrada = restTemplate.exchange(
                "/api/v1/oportunidades/" + creada.id() + "/cerrar",
                HttpMethod.POST,
                new HttpEntity<>(new CerrarOportunidadRequest(EstadoOportunidad.GANADA, motivoGanadaId, "OC recibida"), headersGerente),
                OportunidadResponse.class
        );
        assertThat(respCerrada.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respCerrada.getBody().estado()).isEqualTo(EstadoOportunidad.GANADA);

        ResponseEntity<OportunidadResponse> respReabierta = restTemplate.exchange(
                "/api/v1/oportunidades/" + creada.id() + "/reabrir",
                HttpMethod.POST,
                new HttpEntity<>(new ReabrirOportunidadRequest(propuesta.id(), "Ampliacion de alcance"), headersGerente),
                OportunidadResponse.class
        );
        assertThat(respReabierta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respReabierta.getBody().estado()).isEqualTo(EstadoOportunidad.ABIERTA);

        ResponseEntity<List<EstadoHistorialResponse>> respHistEstados = restTemplate.exchange(
                "/api/v1/oportunidades/" + creada.id() + "/historial-estados",
                HttpMethod.GET,
                new HttpEntity<>(headersGerente),
                new ParameterizedTypeReference<>() {}
        );
        assertThat(respHistEstados.getBody()).hasSize(3);

        // 8. Crear tarea vinculada a la oportunidad, verificar Mis Tareas de Hoy y completarla
        long actividadesAntes = actividadRepository.count();
        TareaRequest tareaReq = new TareaRequest(
                "Seguimiento firma adenda ERP",
                "Confirmar fecha de inicio de despliegue",
                TipoTarea.LLAMADA,
                PrioridadTarea.URGENTE,
                Instant.now().plusSeconds(1800),
                null,
                EntidadActividad.OPORTUNIDAD,
                creada.id(),
                null,
                null,
                creada.id(),
                null
        );
        ResponseEntity<TareaResponse> respTarea = restTemplate.exchange(
                "/api/v1/tareas",
                HttpMethod.POST,
                new HttpEntity<>(tareaReq, headersGerente),
                TareaResponse.class
        );
        assertThat(respTarea.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<MisTareasHoyResponse> respHoy = restTemplate.exchange(
                "/api/v1/tareas/mis-tareas-hoy",
                HttpMethod.GET,
                new HttpEntity<>(headersGerente),
                MisTareasHoyResponse.class
        );
        assertThat(respHoy.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respHoy.getBody().totalHoy() + respHoy.getBody().totalProximas()).isGreaterThanOrEqualTo(1);

        ResponseEntity<TareaResponse> respComp = restTemplate.exchange(
                "/api/v1/tareas/" + respTarea.getBody().id() + "/completar",
                HttpMethod.PATCH,
                new HttpEntity<>(new CompletarTareaRequest("Adenda confirmada para el lunes"), headersGerente),
                TareaResponse.class
        );
        assertThat(respComp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respComp.getBody().estado()).isEqualTo(EstadoTarea.COMPLETADA);
        assertThat(actividadRepository.count()).isGreaterThan(actividadesAntes);
    }

    private HttpHeaders autenticar(String username, String password) {
        ResponseEntity<TokenResponse> login = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest(username, password),
                TokenResponse.class
        );
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(login.getBody().accessToken());
        return headers;
    }
}
