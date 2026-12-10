package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
import pe.yarinal.crm.dto.admin.request.ConfiguracionEmpresaRequest;
import pe.yarinal.crm.dto.admin.request.UsuarioCrearRequest;
import pe.yarinal.crm.dto.admin.response.AuditoriaResponse;
import pe.yarinal.crm.dto.admin.response.ConfiguracionEmpresaResponse;
import pe.yarinal.crm.dto.admin.response.UsuarioResponse;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.request.RefreshTokenRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.auth.response.UsuarioActualResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class SeguridadAdministracionIntegrationIT {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("yarinal_crm")
            .withUsername("yarinal_test")
            .withPassword("yarinal_test_pass");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private NumeracionDocumentoService numeracionDocumentoService;

    @Test
    void debeValidarAutenticacionAutorizacionPorCadaRolYRotacionDeRefreshToken() {
        TokenResponse sesionAdmin = iniciarSesion("admin", "YarinalDemo2026!");
        TokenResponse sesionGerente = iniciarSesion("gerente", "YarinalDemo2026!");

        for (String userOperativo : List.of("vendedor", "almacenero", "compras", "soporte", "lectura")) {
            TokenResponse sesion = iniciarSesion(userOperativo, "YarinalDemo2026!");
            ResponseEntity<UsuarioActualResponse> me = restTemplate.exchange(
                    "/api/v1/auth/me",
                    HttpMethod.GET,
                    conBearer(sesion.accessToken(), null),
                    UsuarioActualResponse.class
            );
            assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(me.getBody()).isNotNull();
            assertThat(me.getBody().username()).isEqualTo(userOperativo);

            ResponseEntity<ProblemDetail> denegadoAdmin = restTemplate.exchange(
                    "/api/v1/admin/usuarios",
                    HttpMethod.GET,
                    conBearer(sesion.accessToken(), null),
                    ProblemDetail.class
            );
            assertThat(denegadoAdmin.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }

        // GERENTE_VENTAS puede leer configuracion y auditoria pero no modificar
        ResponseEntity<ConfiguracionEmpresaResponse> cfgLectura = restTemplate.exchange(
                "/api/v1/admin/configuracion-empresa",
                HttpMethod.GET,
                conBearer(sesionGerente.accessToken(), null),
                ConfiguracionEmpresaResponse.class
        );
        assertThat(cfgLectura.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cfgLectura.getBody()).isNotNull();

        ConfiguracionEmpresaRequest cambioCfg = new ConfiguracionEmpresaRequest(
                "Yarinal CRM App",
                "Yarinal Comercial S.A.C.",
                "20601234567",
                "Av. Javier Prado Este 1234, Lima",
                "+51 1 7001234",
                "contacto@yarinal.pe",
                "USD",
                "America/Lima",
                cfgLectura.getBody().impuestoDefecto().id(),
                null
        );
        ResponseEntity<ProblemDetail> gerenteNoEdita = restTemplate.exchange(
                "/api/v1/admin/configuracion-empresa",
                HttpMethod.PUT,
                conBearer(sesionGerente.accessToken(), cambioCfg),
                ProblemDetail.class
        );
        assertThat(gerenteNoEdita.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // ADMIN actualiza configuracion y queda registrado en auditoria
        ResponseEntity<ConfiguracionEmpresaResponse> cfgEditada = restTemplate.exchange(
                "/api/v1/admin/configuracion-empresa",
                HttpMethod.PUT,
                conBearer(sesionAdmin.accessToken(), cambioCfg),
                ConfiguracionEmpresaResponse.class
        );
        assertThat(cfgEditada.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cfgEditada.getBody()).isNotNull();
        assertThat(cfgEditada.getBody().moneda()).isEqualTo("USD");

        // Rotacion de refresh token y revocacion automatica ante reuso del token anterior
        String refreshOriginal = sesionGerente.refreshToken();
        ResponseEntity<TokenResponse> rotado = restTemplate.postForEntity(
                "/api/v1/auth/refresh",
                new RefreshTokenRequest(refreshOriginal),
                TokenResponse.class
        );
        assertThat(rotado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rotado.getBody()).isNotNull();
        String refreshNuevo = rotado.getBody().refreshToken();
        assertThat(refreshNuevo).isNotEqualTo(refreshOriginal);

        ResponseEntity<ProblemDetail> intentoReuso = restTemplate.postForEntity(
                "/api/v1/auth/refresh",
                new RefreshTokenRequest(refreshOriginal),
                ProblemDetail.class
        );
        assertThat(intentoReuso.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<ProblemDetail> sesionHijaRevocada = restTemplate.postForEntity(
                "/api/v1/auth/refresh",
                new RefreshTokenRequest(refreshNuevo),
                ProblemDetail.class
        );
        assertThat(sesionHijaRevocada.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void debeBloquearCuentaTrasCincoIntentosFallidosYPermitirDesbloqueoPorAdmin() {
        TokenResponse sesionAdmin = iniciarSesion("admin", "YarinalDemo2026!");

        ResponseEntity<UsuarioResponse> alta = restTemplate.exchange(
                "/api/v1/admin/usuarios",
                HttpMethod.POST,
                conBearer(sesionAdmin.accessToken(), new UsuarioCrearRequest(
                        "prueba.bloqueo",
                        "bloqueo@yarinal.pe",
                        "ClaveValida2026!",
                        "Usuario Prueba Bloqueo",
                        null,
                        true,
                        Set.of("VENDEDOR")
                )),
                UsuarioResponse.class
        );
        assertThat(alta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(alta.getBody()).isNotNull();
        Long usuarioId = alta.getBody().id();

        for (int intento = 1; intento <= 4; intento++) {
            ResponseEntity<ProblemDetail> fallo = restTemplate.postForEntity(
                    "/api/v1/auth/login",
                    new LoginRequest("prueba.bloqueo", "ClaveIncorrecta!"),
                    ProblemDetail.class
            );
            assertThat(fallo.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }

        ResponseEntity<ProblemDetail> quintoFallo = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest("prueba.bloqueo", "ClaveIncorrecta!"),
                ProblemDetail.class
        );
        assertThat(quintoFallo.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(quintoFallo.getBody()).isNotNull();
        assertThat(quintoFallo.getBody().getProperties()).containsKey("bloqueadoHasta");

        // Incluso con la contrasena correcta permanece bloqueado hasta intervencion o expiracion
        ResponseEntity<ProblemDetail> aunBloqueado = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest("prueba.bloqueo", "ClaveValida2026!"),
                ProblemDetail.class
        );
        assertThat(aunBloqueado.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<UsuarioResponse> desbloqueado = restTemplate.exchange(
                "/api/v1/admin/usuarios/" + usuarioId + "/desbloquear",
                HttpMethod.POST,
                conBearer(sesionAdmin.accessToken(), null),
                UsuarioResponse.class
        );
        assertThat(desbloqueado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(desbloqueado.getBody()).isNotNull();
        assertThat(desbloqueado.getBody().intentosFallidos()).isZero();

        TokenResponse loginRestablecido = iniciarSesion("prueba.bloqueo", "ClaveValida2026!");
        assertThat(loginRestablecido.accessToken()).isNotBlank();

        ResponseEntity<PageResponse<AuditoriaResponse>> bitacora = restTemplate.exchange(
                "/api/v1/admin/auditoria?accion=CUENTA_BLOQUEADA",
                HttpMethod.GET,
                conBearer(sesionAdmin.accessToken(), null),
                new ParameterizedTypeReference<>() {
                }
        );
        assertThat(bitacora.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(bitacora.getBody()).isNotNull();
        assertThat(bitacora.getBody().totalElements()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void numeracionTransaccionalConcurrenteNoDebeGenerarHuecosNiDuplicados() throws Exception {
        int hilos = 12;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch salida = new CountDownLatch(1);
        List<Callable<Integer>> tareas = new ArrayList<>();

        for (int i = 0; i < hilos; i++) {
            tareas.add(() -> {
                salida.await();
                return numeracionDocumentoService.siguienteNumero(TipoDocumentoSerie.COT, "COT01").correlativo();
            });
        }

        List<Future<Integer>> futuros = new ArrayList<>();
        for (Callable<Integer> tarea : tareas) {
            futuros.add(pool.submit(tarea));
        }
        salida.countDown();

        Set<Integer> correlativos = new TreeSet<>();
        for (Future<Integer> futuro : futuros) {
            correlativos.add(futuro.get());
        }
        pool.shutdown();

        assertThat(correlativos).hasSize(hilos);
        int primero = correlativos.iterator().next();
        int ultimo = ((TreeSet<Integer>) correlativos).last();
        assertThat(ultimo - primero + 1).isEqualTo(hilos);
    }

    private TokenResponse iniciarSesion(String username, String password) {
        ResponseEntity<TokenResponse> respuesta = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest(username, password),
                TokenResponse.class
        );
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody()).isNotNull();
        return respuesta.getBody();
    }

    private <T> HttpEntity<T> conBearer(String token, T body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(body, headers);
    }
}
