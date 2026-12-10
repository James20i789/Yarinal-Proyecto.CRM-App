package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.request.ConsentimientoRequest;
import pe.yarinal.crm.dto.crm.request.ContactoEmpresaItemRequest;
import pe.yarinal.crm.dto.crm.request.ContactoRequest;
import pe.yarinal.crm.dto.crm.request.DireccionItemRequest;
import pe.yarinal.crm.dto.crm.request.EmailContactoItemRequest;
import pe.yarinal.crm.dto.crm.request.EmpresaRequest;
import pe.yarinal.crm.dto.crm.request.FusionRegistroRequest;
import pe.yarinal.crm.dto.crm.request.NotaTimelineRequest;
import pe.yarinal.crm.dto.crm.request.SegmentoRequest;
import pe.yarinal.crm.dto.crm.request.TelefonoContactoItemRequest;
import pe.yarinal.crm.dto.crm.request.VistaGuardadaRequest;
import pe.yarinal.crm.dto.crm.response.ContactoFicha360Response;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaFicha360Response;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.crm.response.SegmentoResponse;
import pe.yarinal.crm.dto.crm.response.VistaGuardadaResponse;
import pe.yarinal.crm.dto.filtro.CondicionFiltroDto;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.dto.filtro.GrupoCondicionDto;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.OperadorFiltro;
import pe.yarinal.crm.entity.enums.OperadorLogicoFiltro;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class CrmCoreIntegrationIT {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("yarinal_crm")
            .withUsername("yarinal_test")
            .withPassword("yarinal_test_pass");

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void debeEjecutarCrudCompletoDuplicadosFusionFiltrosTresNivelesSegmentosAnonimizacionYFicha360() {
        String tokenAdmin = iniciarSesion("admin", "YarinalDemo2026!");

        // 1. Crear empresa matriz y sucursal
        ResponseEntity<EmpresaResponse> empMatrizResp = restTemplate.exchange(
                "/api/v1/crm/empresas",
                HttpMethod.POST,
                conBearer(tokenAdmin, new EmpresaRequest(
                        "Corporacion Textil Peruana S.A.C.",
                        "TextilPeru",
                        "20609988771",
                        "Textil",
                        TamanoEmpresa.GRANDE,
                        "https://textilperu.pe",
                        "+51 1 5550101",
                        "ventas@textilperu.pe",
                        null,
                        null,
                        CicloVidaCrm.CLIENTE,
                        "Cuenta corporativa",
                        List.of(new DireccionItemRequest("FISCAL", "Av. Argentina 2400", "Lima", "Lima", "Peru", "15001", true)),
                        Set.of(),
                        Map.of("credito_aprobado", "true")
                )),
                EmpresaResponse.class
        );
        assertThat(empMatrizResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long matrizId = empMatrizResp.getBody().id();

        ResponseEntity<EmpresaResponse> empSucResp = restTemplate.exchange(
                "/api/v1/crm/empresas",
                HttpMethod.POST,
                conBearer(tokenAdmin, new EmpresaRequest(
                        "Corporacion Textil Peruana Sucursal Arequipa S.A.C.",
                        "TextilPeru Sur",
                        "20609988772",
                        "Textil",
                        TamanoEmpresa.MEDIANA,
                        null,
                        null,
                        null,
                        matrizId,
                        null,
                        CicloVidaCrm.OPORTUNIDAD,
                        null,
                        List.of(),
                        Set.of(),
                        Map.of("credito_aprobado", "false")
                )),
                EmpresaResponse.class
        );
        assertThat(empSucResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // 2. Crear contacto vinculado con propiedades personalizadas
        ContactoRequest altaContacto = new ContactoRequest(
                "Roberto",
                "Alvarado Poma",
                TipoDocumentoIdentidad.DNI,
                "70112233",
                "Director de Compras",
                LocalDate.of(1986, 4, 15),
                CanalPreferido.EMAIL,
                CicloVidaCrm.SQL,
                null,
                "Interesado en linea industrial",
                List.of(new EmailContactoItemRequest("roberto.alvarado@textilperu.pe", true)),
                List.of(new TelefonoContactoItemRequest("+51 991-223-344", "Movil", true)),
                List.of(new DireccionItemRequest("OFICINA", "Av. Argentina 2400", "Lima", "Lima", "Peru", null, true)),
                List.of(new ContactoEmpresaItemRequest(matrizId, "Director de Compras", true)),
                Set.of(),
                Map.of("presupuesto_anual", "35000", "origen_referencia", "FERIA")
        );

        ResponseEntity<ContactoResponse> cto1Resp = restTemplate.exchange(
                "/api/v1/crm/contactos",
                HttpMethod.POST,
                conBearer(tokenAdmin, altaContacto),
                ContactoResponse.class
        );
        assertThat(cto1Resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long cto1Id = cto1Resp.getBody().id();

        // 3. Intento de duplicado con mismo telefono normalizado devuelve 409
        ContactoRequest intentoDuplicado = new ContactoRequest(
                "RobertoDuplicado",
                "Alvarado",
                null,
                null,
                null,
                null,
                CanalPreferido.WHATSAPP,
                CicloVidaCrm.LEAD,
                null,
                null,
                List.of(new EmailContactoItemRequest("otro.correo@textilperu.pe", true)),
                List.of(new TelefonoContactoItemRequest("+51991223344", "Movil", true)),
                List.of(),
                List.of(),
                Set.of(),
                Map.of()
        );
        ResponseEntity<ProblemDetail> conflictoDup = restTemplate.exchange(
                "/api/v1/crm/contactos",
                HttpMethod.POST,
                conBearer(tokenAdmin, intentoDuplicado),
                ProblemDetail.class
        );
        assertThat(conflictoDup.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // 4. Crear segundo contacto sin colision y fusionarlo en cto1
        ResponseEntity<ContactoResponse> cto2Resp = restTemplate.exchange(
                "/api/v1/crm/contactos",
                HttpMethod.POST,
                conBearer(tokenAdmin, new ContactoRequest(
                        "R. Alvarado",
                        "Poma",
                        null,
                        null,
                        null,
                        null,
                        CanalPreferido.EMAIL,
                        CicloVidaCrm.LEAD,
                        null,
                        null,
                        List.of(new EmailContactoItemRequest("ralvarado.alterno@textilperu.pe", true)),
                        List.of(),
                        List.of(),
                        List.of(),
                        Set.of(),
                        Map.of()
                )),
                ContactoResponse.class
        );
        assertThat(cto2Resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long cto2Id = cto2Resp.getBody().id();

        ResponseEntity<ContactoResponse> fusionResp = restTemplate.exchange(
                "/api/v1/crm/contactos/" + cto1Id + "/fusionar",
                HttpMethod.POST,
                conBearer(tokenAdmin, new FusionRegistroRequest(cto2Id, "Unificacion de correos")),
                ContactoResponse.class
        );
        assertThat(fusionResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(fusionResp.getBody().emails()).hasSize(2);

        // 5. Consentimiento, nota en linea de tiempo y Ficha 360 sin ciclos JSON
        restTemplate.exchange(
                "/api/v1/crm/contactos/" + cto1Id + "/consentimientos",
                HttpMethod.POST,
                conBearer(tokenAdmin, new ConsentimientoRequest("COMERCIAL", true, "WEB", "Formulario #101")),
                Object.class
        );
        restTemplate.exchange(
                "/api/v1/crm/contactos/" + cto1Id + "/notas",
                HttpMethod.POST,
                conBearer(tokenAdmin, new NotaTimelineRequest("Llamada inicial exitosa", "Solicita catalogo")),
                Object.class
        );

        ResponseEntity<ContactoFicha360Response> fichaContacto = restTemplate.exchange(
                "/api/v1/crm/contactos/" + cto1Id + "/ficha-360",
                HttpMethod.GET,
                conBearer(tokenAdmin, null),
                ContactoFicha360Response.class
        );
        assertThat(fichaContacto.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(fichaContacto.getBody().consentimientosVigentes()).hasSize(1);
        assertThat(fichaContacto.getBody().lineaTiempoReciente()).isNotEmpty();

        ResponseEntity<EmpresaFicha360Response> fichaEmpresa = restTemplate.exchange(
                "/api/v1/crm/empresas/" + matrizId + "/ficha-360",
                HttpMethod.GET,
                conBearer(tokenAdmin, null),
                EmpresaFicha360Response.class
        );
        assertThat(fichaEmpresa.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(fichaEmpresa.getBody().sucursales()).hasSize(1);
        assertThat(fichaEmpresa.getBody().contactosVinculados()).hasSize(1);

        // 6. Motor de filtros universal Nivel 3 (grupo AND + propiedad personalizada NUMERO > 20000)
        FiltroRequest filtroNivel3 = new FiltroRequest(
                "Roberto",
                CicloVidaCrm.SQL,
                null, null, null, null, null, null, null, null, null, false, 7, null,
                new GrupoCondicionDto(
                        OperadorLogicoFiltro.AND,
                        List.of(
                                new CondicionFiltroDto("prop:presupuesto_anual", OperadorFiltro.MAYOR, "20000", null, null),
                                new CondicionFiltroDto("prop:origen_referencia", OperadorFiltro.IGUAL, "FERIA", null, null)
                        ),
                        List.of()
                ),
                0, 20, "apellidos,asc"
        );

        ResponseEntity<PageResponse<ContactoResponse>> busquedaN3 = restTemplate.exchange(
                "/api/v1/crm/contactos/buscar",
                HttpMethod.POST,
                conBearer(tokenAdmin, filtroNivel3),
                new ParameterizedTypeReference<>() {
                }
        );
        assertThat(busquedaN3.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(busquedaN3.getBody().totalElements()).isEqualTo(1);
        assertThat(busquedaN3.getBody().content().getFirst().id()).isEqualTo(cto1Id);

        // 7. Vista guardada y Segmento dinamico (lista inteligente)
        ResponseEntity<VistaGuardadaResponse> vistaResp = restTemplate.exchange(
                "/api/v1/crm/vistas-guardadas",
                HttpMethod.POST,
                conBearer(tokenAdmin, new VistaGuardadaRequest(
                        EntidadPersonalizable.CONTACTO, "SQL Alto Presupuesto", filtroNivel3, true
                )),
                VistaGuardadaResponse.class
        );
        assertThat(vistaResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<SegmentoResponse> segResp = restTemplate.exchange(
                "/api/v1/crm/segmentos",
                HttpMethod.POST,
                conBearer(tokenAdmin, new SegmentoRequest(
                        EntidadPersonalizable.CONTACTO,
                        "Feria Mayor a 20k",
                        "Contactos captados en feria con alto presupuesto",
                        filtroNivel3,
                        true
                )),
                SegmentoResponse.class
        );
        assertThat(segResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(segResp.getBody().totalMiembros()).isEqualTo(1);

        // 8. Exportacion CSV y Anonimizacion Ley N. 29733
        ResponseEntity<String> csvResp = restTemplate.exchange(
                "/api/v1/crm/contactos/exportar-csv",
                HttpMethod.POST,
                conBearer(tokenAdmin, filtroNivel3),
                String.class
        );
        assertThat(csvResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(csvResp.getBody()).contains("Roberto,Alvarado Poma");

        ResponseEntity<ContactoResponse> anonResp = restTemplate.exchange(
                "/api/v1/crm/contactos/" + cto1Id + "/anonimizar",
                HttpMethod.POST,
                conBearer(tokenAdmin, null),
                ContactoResponse.class
        );
        assertThat(anonResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(anonResp.getBody().anonimizado()).isTrue();

        // Al recalcular el segmento, el contacto anonimizado/archivado ya no forma parte del segmento activo
        ResponseEntity<SegmentoResponse> segRecalc = restTemplate.exchange(
                "/api/v1/crm/segmentos/" + segResp.getBody().id() + "/recalcular",
                HttpMethod.POST,
                conBearer(tokenAdmin, null),
                SegmentoResponse.class
        );
        assertThat(segRecalc.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(segRecalc.getBody().totalMiembros()).isZero();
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
