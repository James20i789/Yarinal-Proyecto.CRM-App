package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.lead.request.CambioEstadoLeadRequest;
import pe.yarinal.crm.dto.lead.request.ConversionLeadRequest;
import pe.yarinal.crm.dto.lead.request.ImportacionCsvLeadRequest;
import pe.yarinal.crm.dto.lead.request.LeadPublicoRequest;
import pe.yarinal.crm.dto.lead.request.LeadRequest;
import pe.yarinal.crm.dto.lead.response.ConversionLeadResponse;
import pe.yarinal.crm.dto.lead.response.EstadoHistorialResponse;
import pe.yarinal.crm.dto.lead.response.ImportacionCsvLeadResponse;
import pe.yarinal.crm.dto.lead.response.LeadPublicoResponse;
import pe.yarinal.crm.dto.lead.response.LeadResponse;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.service.lead.RateLimiterPublicoService;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
@TestPropertySource(properties = {
        "app.public-leads.max-requests-per-minute=3",
        "app.public-leads.window-seconds=60"
})
class LeadsCaptacionIntegrationIT {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("yarinal_crm")
            .withUsername("yarinal_test")
            .withPassword("yarinal_test_pass");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private RateLimiterPublicoService rateLimiter;

    @Autowired
    private EmpresaRepository empresaRepository;

    @BeforeEach
    void limpiarRateLimiter() {
        rateLimiter.limpiar();
    }

    @Test
    void formularioPublicoDebeAplicarHoneypotYLimiteDeTasa429() {
        HttpHeaders ipHeaders = new HttpHeaders();
        ipHeaders.set("X-Forwarded-For", "203.0.113.10");

        // 1. Honeypot relleno -> rechazado con 400
        LeadPublicoRequest spam = new LeadPublicoRequest(
                "Bot", "Spam", "bot@spam.net", null, null, null,
                "bot", null, null, null, null, "http://spam-trap.example"
        );
        ResponseEntity<ProblemDetail> respSpam = restTemplate.exchange(
                "/api/v1/public/leads", HttpMethod.POST, new HttpEntity<>(spam, ipHeaders), ProblemDetail.class
        );
        assertThat(respSpam.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // 2. 2 envios validos adicionales alcanzan el limite de 3 solicitudes por ventana
        for (int i = 1; i <= 2; i++) {
            LeadPublicoRequest valido = new LeadPublicoRequest(
                    "Prospecto" + i, "Web", "prospecto" + i + "@webdemo.pe", "+51 90011100" + i,
                    "Empresa Web " + i, "Gerente", "google", "cpc", "campana_it", null, null, null
            );
            ResponseEntity<LeadPublicoResponse> ok = restTemplate.exchange(
                    "/api/v1/public/leads", HttpMethod.POST, new HttpEntity<>(valido, ipHeaders), LeadPublicoResponse.class
            );
            assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(ok.getBody().referenciaId()).isPositive();
        }

        // 3. Cuarta solicitud desde misma IP -> 429 Too Many Requests
        LeadPublicoRequest excedido = new LeadPublicoRequest(
                "Cuarto", "Web", "cuarto@webdemo.pe", null, null, null,
                null, null, null, null, null, null
        );
        ResponseEntity<ProblemDetail> resp429 = restTemplate.exchange(
                "/api/v1/public/leads", HttpMethod.POST, new HttpEntity<>(excedido, ipHeaders), ProblemDetail.class
        );
        assertThat(resp429.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void importacionCsvDebeReportarErroresDuplicadosYCrearValidos() {
        String tokenAdmin = iniciarSesion("admin", "YarinalDemo2026!");

        // Incluye: 1 valido, 1 duplicado intra-CSV, 1 duplicado contra contacto demo Mariana, 1 error email invalido
        String csv = """
                nombres,apellidos,email,telefono,empresa,utm_source
                Luciana,Campos Perez,luciana.campos@csvdemo.pe,+51955112233,Industrias CSV SAC,linkedin
                LucianaDup,Campos,luciana.campos@csvdemo.pe,,Otra,linkedin
                MarianaDup,Soto,mariana.villanueva@agroandina.pe,,AgroAndina,web
                Invalido,SinCorreo,correo-malo,,,web
                """;

        ImportacionCsvLeadRequest req = new ImportacionCsvLeadRequest(
                csv, ",", Map.of(), FuenteLead.IMPORTACION, null, false, true
        );

        ResponseEntity<ImportacionCsvLeadResponse> preview = restTemplate.exchange(
                "/api/v1/leads/importar/vista-previa",
                HttpMethod.POST,
                conBearer(tokenAdmin, req),
                ImportacionCsvLeadResponse.class
        );
        assertThat(preview.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(preview.getBody().soloVistaPrevia()).isTrue();
        assertThat(preview.getBody().totalFilas()).isEqualTo(4);
        assertThat(preview.getBody().validasOCreadas()).isEqualTo(1);
        assertThat(preview.getBody().duplicados()).isEqualTo(2);
        assertThat(preview.getBody().errores()).isEqualTo(1);

        ResponseEntity<ImportacionCsvLeadResponse> importado = restTemplate.exchange(
                "/api/v1/leads/importar",
                HttpMethod.POST,
                conBearer(tokenAdmin, req),
                ImportacionCsvLeadResponse.class
        );
        assertThat(importado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(importado.getBody().soloVistaPrevia()).isFalse();
        assertThat(importado.getBody().validasOCreadas()).isEqualTo(1);
        assertThat(importado.getBody().duplicados()).isEqualTo(2);
        assertThat(importado.getBody().errores()).isEqualTo(1);
    }

    @Test
    void conversionAtomicaDebeHacerRollbackAnteFalloYConvertirExitosamenteCuandoEsValida() {
        String tokenAdmin = iniciarSesion("admin", "YarinalDemo2026!");

        // 1. Crear lead cuyo email colisiona con el contacto demo existente (mariana.villanueva@agroandina.pe)
        ResponseEntity<LeadResponse> leadColisionResp = restTemplate.exchange(
                "/api/v1/leads",
                HttpMethod.POST,
                conBearer(tokenAdmin, new LeadRequest(
                        "Mariana", "Duplicada", "mariana.villanueva@agroandina.pe", null,
                        "Empresa Rollback SAC", "20608887771", "Jefa", FuenteLead.EVENTO,
                        "feria", "offline", "expo2026", null, null, false, null
                )),
                LeadResponse.class
        );
        assertThat(leadColisionResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long leadRollbackId = leadColisionResp.getBody().id();

        // Transicion invalida NUEVO -> CONVERTIDO rechazada con 409
        ResponseEntity<ProblemDetail> transInvalida = restTemplate.exchange(
                "/api/v1/leads/" + leadRollbackId + "/estado",
                HttpMethod.PATCH,
                conBearer(tokenAdmin, new CambioEstadoLeadRequest(EstadoLead.CONVERTIDO, null)),
                ProblemDetail.class
        );
        assertThat(transInvalida.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Calificar lead antes de intentar conversion
        ResponseEntity<LeadResponse> calificado = restTemplate.exchange(
                "/api/v1/leads/" + leadRollbackId + "/estado",
                HttpMethod.PATCH,
                conBearer(tokenAdmin, new CambioEstadoLeadRequest(EstadoLead.CALIFICADO, "Presupuesto confirmado")),
                LeadResponse.class
        );
        assertThat(calificado.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Intentar convertir creando empresa nueva (RUC 20608887771) + contacto (colisionara con Mariana -> 409)
        ResponseEntity<ProblemDetail> falloConversion = restTemplate.exchange(
                "/api/v1/leads/" + leadRollbackId + "/convertir",
                HttpMethod.POST,
                conBearer(tokenAdmin, new ConversionLeadRequest(
                        true, null, "Empresa Rollback SAC", "20608887771", "Tecnologia",
                        "Gerente", null, CicloVidaCrm.OPORTUNIDAD, "Prueba rollback"
                )),
                ProblemDetail.class
        );
        assertThat(falloConversion.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // VERIFICAR ROLLBACK REAL EN MYSQL 8.4: la empresa NO debe haberse persistido y el lead sigue CALIFICADO
        assertThat(empresaRepository.existsByRucIgnoreCase("20608887771")).isFalse();
        ResponseEntity<LeadResponse> trasRollback = restTemplate.exchange(
                "/api/v1/leads/" + leadRollbackId, HttpMethod.GET, conBearer(tokenAdmin, null), LeadResponse.class
        );
        assertThat(trasRollback.getBody().estado()).isEqualTo(EstadoLead.CALIFICADO);

        // 2. Conversion atomica exitosa con datos limpios
        ResponseEntity<LeadResponse> leadLimpioResp = restTemplate.exchange(
                "/api/v1/leads",
                HttpMethod.POST,
                conBearer(tokenAdmin, new LeadRequest(
                        "Gabriel", "Paredes Luna", "gabriel.paredes@solucionesandinas.pe", "+51 944 556 677",
                        "Soluciones Andinas TI S.A.C.", "20607778889", "CTO", FuenteLead.REFERIDO,
                        "partner", "referral", "alianza2026", null, null, false, "Lead caliente"
                )),
                LeadResponse.class
        );
        assertThat(leadLimpioResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long leadOkId = leadLimpioResp.getBody().id();
        assertThat(leadLimpioResp.getBody().score()).isGreaterThanOrEqualTo(50);

        restTemplate.exchange(
                "/api/v1/leads/" + leadOkId + "/estado",
                HttpMethod.PATCH,
                conBearer(tokenAdmin, new CambioEstadoLeadRequest(EstadoLead.CALIFICADO, "Listo para oferta")),
                LeadResponse.class
        );

        ResponseEntity<ConversionLeadResponse> convOk = restTemplate.exchange(
                "/api/v1/leads/" + leadOkId + "/convertir",
                HttpMethod.POST,
                conBearer(tokenAdmin, new ConversionLeadRequest(
                        true, null, null, null, "Software", "CTO", null, CicloVidaCrm.OPORTUNIDAD, "Conversion OK"
                )),
                ConversionLeadResponse.class
        );
        assertThat(convOk.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(convOk.getBody().lead().estado()).isEqualTo(EstadoLead.CONVERTIDO);
        assertThat(convOk.getBody().contactoCreado()).isTrue();
        assertThat(convOk.getBody().empresaCreada()).isTrue();
        assertThat(convOk.getBody().contactoId()).isPositive();
        assertThat(convOk.getBody().empresaId()).isPositive();

        // Historial de estados debe tener NUEVO -> CALIFICADO -> CONVERTIDO
        ResponseEntity<List<EstadoHistorialResponse>> historial = restTemplate.exchange(
                "/api/v1/leads/" + leadOkId + "/historial-estados",
                HttpMethod.GET,
                conBearer(tokenAdmin, null),
                new ParameterizedTypeReference<>() {
                }
        );
        assertThat(historial.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(historial.getBody()).hasSize(3);
    }

    private String iniciarSesion(String username, String password) {
        ResponseEntity<TokenResponse> resp = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest(username, password),
                TokenResponse.class
        );
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        return resp.getBody().accessToken();
    }

    private <T> HttpEntity<T> conBearer(String token, T body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(body, headers);
    }
}
