package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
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
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.yarinal.crm.dto.admin.request.UsuarioCrearRequest;
import pe.yarinal.crm.dto.admin.response.RolResponse;
import pe.yarinal.crm.dto.admin.response.UsuarioResponse;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.FiltroProductoRequest;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.ProductoResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.request.ContactoRequest;
import pe.yarinal.crm.dto.crm.request.EmailContactoItemRequest;
import pe.yarinal.crm.dto.crm.request.EmpresaRequest;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.EmitirFacturaRequest;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.FacturaResponse;
import pe.yarinal.crm.dto.filtro.CondicionFiltroDto;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.dto.filtro.GrupoCondicionDto;
import pe.yarinal.crm.dto.inventario.InventarioDtos.AlmacenResponse;
import pe.yarinal.crm.dto.lead.request.CambioEstadoLeadRequest;
import pe.yarinal.crm.dto.lead.request.LeadRequest;
import pe.yarinal.crm.dto.lead.response.LeadResponse;
import pe.yarinal.crm.dto.pipeline.request.FiltroOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.request.OportunidadRequest;
import pe.yarinal.crm.dto.pipeline.response.OportunidadResponse;
import pe.yarinal.crm.dto.pipeline.response.TableroKanbanResponse;
import pe.yarinal.crm.dto.postventa.PostventaDtos.TicketRequest;
import pe.yarinal.crm.dto.postventa.PostventaDtos.TicketResponse;
import pe.yarinal.crm.dto.reporte.ReporteDtos.DashboardCobranzaResponse;
import pe.yarinal.crm.dto.reporte.ReporteDtos.DashboardComercialResponse;
import pe.yarinal.crm.dto.tarea.request.CompletarTareaRequest;
import pe.yarinal.crm.dto.tarea.request.FiltroTareaRequest;
import pe.yarinal.crm.dto.tarea.request.TareaRequest;
import pe.yarinal.crm.dto.tarea.response.TareaResponse;
import pe.yarinal.crm.dto.venta.VentaDtos.CotizacionRequest;
import pe.yarinal.crm.dto.venta.VentaDtos.CotizacionResponse;
import pe.yarinal.crm.dto.venta.VentaDtos.LineaVentaInput;
import pe.yarinal.crm.dto.venta.VentaDtos.PedidoRequest;
import pe.yarinal.crm.dto.venta.VentaDtos.PedidoResponse;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;
import pe.yarinal.crm.entity.enums.OperadorFiltro;
import pe.yarinal.crm.entity.enums.OperadorLogicoFiltro;
import pe.yarinal.crm.entity.enums.PrioridadTarea;
import pe.yarinal.crm.entity.enums.PrioridadTicket;
import pe.yarinal.crm.entity.enums.TamanoEmpresa;
import pe.yarinal.crm.entity.enums.TipoTarea;

/**
 * Pruebas de integracion de seguridad sobre MySQL 8.4 real (Fases 5 y 6):
 * 1) Aislamiento horizontal entre usuarios (VENDEDOR A vs VENDEDOR B) en M1, M2, M3, M4 y M9.
 * 2) Pruebas negativas de SQL Injection, whitelist de sort/filtros y entradas malformadas.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
@Testcontainers(disabledWithoutDocker = true)
class AislamientoYSeguridadIntegrationIT {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("yarinal_crm_sec_it")
            .withUsername("yarinal_it")
            .withPassword("yarinal_it_pass_2026")
            .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_0900_ai_ci", "--default-time-zone=+00:00");

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void aislaEstrictamenteCarteraEntreVendedoresAislandoLecturaModificacionListadosYExportacion() {
        HttpHeaders admin = autenticar("admin", "YarinalDemo2026!");

        // Crear dos cuentas VENDEDOR independientes (A y B)
        UsuarioResponse vendA = restTemplate.exchange(
                "/api/v1/admin/usuarios", HttpMethod.POST,
                new HttpEntity<>(new UsuarioCrearRequest(
                        "vendedor_a_iso", "vend.a.iso@yarinal.pe", "ClaveSeguraA#2026",
                        "Vendedor A Aislamiento", "+51911000001", true, Set.of("VENDEDOR")
                ), admin),
                UsuarioResponse.class
        ).getBody();

        UsuarioResponse vendB = restTemplate.exchange(
                "/api/v1/admin/usuarios", HttpMethod.POST,
                new HttpEntity<>(new UsuarioCrearRequest(
                        "vendedor_b_iso", "vend.b.iso@yarinal.pe", "ClaveSeguraB#2026",
                        "Vendedor B Aislamiento", "+51911000002", true, Set.of("VENDEDOR")
                ), admin),
                UsuarioResponse.class
        ).getBody();

        HttpHeaders headersA = autenticar("vendedor_a_iso", "ClaveSeguraA#2026");
        HttpHeaders headersB = autenticar("vendedor_b_iso", "ClaveSeguraB#2026");

        // Vendedor A crea Lead, Empresa, Contacto, Oportunidad, Tarea, Cotizacion y Pedido propios
        LeadResponse leadA = restTemplate.exchange(
                "/api/v1/leads", HttpMethod.POST,
                new HttpEntity<>(new LeadRequest(
                        "LeadPrivadoA", "Confidencial", "lead.privado.a@iso.pe", "+51922000111",
                        "Empresa Secreta A", null, "Gerente", FuenteLead.WEB,
                        null, null, null, null, null, false, "Solo de A"
                ), headersA),
                LeadResponse.class
        ).getBody();

        EmpresaResponse empresaA = restTemplate.exchange(
                "/api/v1/crm/empresas", HttpMethod.POST,
                new HttpEntity<>(new EmpresaRequest(
                        "Industrias Privadas A S.A.C.", "PrivadaA", "20609998881", "Retail",
                        TamanoEmpresa.MEDIANA, null, "+5114440001", "contacto@privadaa.pe",
                        null, null, CicloVidaCrm.OPORTUNIDAD, "Solo A", List.of(), Set.of(), Map.of()
                ), headersA),
                EmpresaResponse.class
        ).getBody();

        ContactoResponse contactoA = restTemplate.exchange(
                "/api/v1/crm/contactos", HttpMethod.POST,
                new HttpEntity<>(new ContactoRequest(
                        "ClientePrivadoA", "Exclusivo", null, null, "Director", null, CanalPreferido.EMAIL,
                        CicloVidaCrm.OPORTUNIDAD, null, "Solo A",
                        List.of(new EmailContactoItemRequest("cliente.privado.a@iso.pe", true)),
                        List.of(), List.of(), List.of(), Set.of(), Map.of()
                ), headersA),
                ContactoResponse.class
        ).getBody();

        TableroKanbanResponse kanbanA = restTemplate.exchange(
                "/api/v1/oportunidades/kanban", HttpMethod.GET, new HttpEntity<>(headersA),
                TableroKanbanResponse.class
        ).getBody();
        Long etapa1Id = kanbanA.columnas().getFirst().etapa().id();

        OportunidadResponse oportA = restTemplate.exchange(
                "/api/v1/oportunidades", HttpMethod.POST,
                new HttpEntity<>(new OportunidadRequest(
                        "Oportunidad Confidencial A", kanbanA.pipelineId(), etapa1Id,
                        contactoA.id(), empresaA.id(), leadA.id(), new BigDecimal("25000.00"),
                        "PEN", null, LocalDate.now().plusDays(15), null, null, "Solo A"
                ), headersA),
                OportunidadResponse.class
        ).getBody();

        TareaResponse tareaA = restTemplate.exchange(
                "/api/v1/tareas", HttpMethod.POST,
                new HttpEntity<>(new TareaRequest(
                        "Llamada Privada Vendedor A", "Confidencial", TipoTarea.LLAMADA,
                        PrioridadTarea.ALTA, Instant.now().plus(2, ChronoUnit.HOURS), null,
                        null, null, contactoA.id(), empresaA.id(), oportA.id(), vendA.id()
                ), headersA),
                TareaResponse.class
        ).getBody();

        PageResponse<ProductoResponse> productos = restTemplate.exchange(
                "/api/v1/catalogo/productos/buscar", HttpMethod.POST,
                new HttpEntity<>(new FiltroProductoRequest(null, null, null, null, true, 0, 20, null), admin),
                new ParameterizedTypeReference<PageResponse<ProductoResponse>>() {}
        ).getBody();
        Long varianteId = productos.content().stream()
                .flatMap(p -> p.variantes().stream())
                .filter(v -> "POS-LEC-2D-USB".equals(v.sku()))
                .findFirst().orElseThrow().id();
        List<AlmacenResponse> almacenes = restTemplate.exchange(
                "/api/v1/inventario/almacenes", HttpMethod.GET, new HttpEntity<>(admin),
                new ParameterizedTypeReference<List<AlmacenResponse>>() {}
        ).getBody();
        Long almId = almacenes.stream().filter(a -> "ALM-PRI".equals(a.codigo())).findFirst().orElseThrow().id();

        CotizacionResponse cotA = restTemplate.exchange(
                "/api/v1/ventas/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(new CotizacionRequest(
                        contactoA.id(), empresaA.id(), oportA.id(), null, "PEN",
                        LocalDate.now().plusDays(10), BigDecimal.ZERO, "Cotizacion A",
                        List.of(new LineaVentaInput(varianteId, BigDecimal.ONE, null, BigDecimal.ZERO))
                ), headersA),
                CotizacionResponse.class
        ).getBody();

        PedidoResponse pedA = restTemplate.exchange(
                "/api/v1/ventas/pedidos", HttpMethod.POST,
                new HttpEntity<>(new PedidoRequest(
                        contactoA.id(), empresaA.id(), almId, null, "PEN", BigDecimal.ZERO, "Pedido A",
                        List.of(new LineaVentaInput(varianteId, BigDecimal.ONE, null, BigDecimal.ZERO))
                ), headersA),
                PedidoResponse.class
        ).getBody();

        // Confirmar pedido de A, emitir factura (admin) y crear ticket de A (SEC-01 y SEC-03)
        assertThat(restTemplate.exchange(
                "/api/v1/ventas/pedidos/" + pedA.id() + "/confirmar", HttpMethod.POST,
                new HttpEntity<>(headersA), PedidoResponse.class
        ).getStatusCode()).isEqualTo(HttpStatus.OK);

        FacturaResponse facA = restTemplate.exchange(
                "/api/v1/facturacion/facturas", HttpMethod.POST,
                new HttpEntity<>(new EmitirFacturaRequest(
                        pedA.id(), LocalDate.now(), LocalDate.now().plusDays(15), "Factura privada A", null
                ), admin),
                FacturaResponse.class
        ).getBody();

        TicketResponse ticketA = restTemplate.exchange(
                "/api/v1/tickets", HttpMethod.POST,
                new HttpEntity<>(new TicketRequest(
                        "Ticket privado cartera A", "Incidente confidencial", "SOPORTE",
                        PrioridadTicket.ALTA, contactoA.id(), empresaA.id(), pedA.id(), null
                ), headersA),
                TicketResponse.class
        ).getBody();

        // === PRUEBAS CRUZADAS DE ACCESO DIRECTO POR ID: VENDEDOR B -> RECURSOS DE VENDEDOR A ===
        assertThat(restTemplate.exchange("/api/v1/facturacion/facturas/" + facA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/facturacion/facturas/" + facA.id() + "/pagos", HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/tickets/" + ticketA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // === PRUEBAS DE ASOCIACION CRUZADA (SEC-02 y SEC-03): VENDEDOR B intentando vincular recursos de A ===
        assertThat(restTemplate.exchange("/api/v1/oportunidades", HttpMethod.POST,
                new HttpEntity<>(new OportunidadRequest(
                        "Op intrusa B", kanbanA.pipelineId(), etapa1Id,
                        contactoA.id(), null, null, new BigDecimal("500.00"),
                        "PEN", null, LocalDate.now().plusDays(5), null, null, null
                ), headersB), ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/tareas", HttpMethod.POST,
                new HttpEntity<>(new TareaRequest(
                        "Tarea intrusa B", null, TipoTarea.LLAMADA, PrioridadTarea.MEDIA,
                        Instant.now().plus(2, ChronoUnit.HOURS), null, null, null,
                        contactoA.id(), null, null, vendB.id()
                ), headersB), ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/ventas/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(new CotizacionRequest(
                        contactoA.id(), null, null, null, "PEN",
                        LocalDate.now().plusDays(10), BigDecimal.ZERO, "Intento B",
                        List.of(new LineaVentaInput(varianteId, BigDecimal.ONE, null, BigDecimal.ZERO))
                ), headersB), ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/tickets", HttpMethod.POST,
                new HttpEntity<>(new TicketRequest(
                        "Ticket intruso B", "No permitido", "SOPORTE",
                        PrioridadTicket.MEDIA, contactoA.id(), null, null, null
                ), headersB), ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        List<FacturaResponse> facsB = restTemplate.exchange(
                "/api/v1/facturacion/facturas", HttpMethod.GET, new HttpEntity<>(headersB),
                new ParameterizedTypeReference<List<FacturaResponse>>() {}
        ).getBody();
        assertThat(facsB).noneMatch(f -> f.id().equals(facA.id()));

        List<TicketResponse> tktsB = restTemplate.exchange(
                "/api/v1/tickets", HttpMethod.GET, new HttpEntity<>(headersB),
                new ParameterizedTypeReference<List<TicketResponse>>() {}
        ).getBody();
        assertThat(tktsB).noneMatch(t -> t.id().equals(ticketA.id()));

        // === PRUEBA SEC-08: REPORTES M12 FILTRADOS POR CARTERA PARA VENDEDOR ===
        DashboardComercialResponse repComB = restTemplate.exchange(
                "/api/v1/reportes/comercial", HttpMethod.GET, new HttpEntity<>(headersB),
                DashboardComercialResponse.class
        ).getBody();
        assertThat(repComB.kpis().totalLeads()).isZero();
        assertThat(repComB.kpis().ventasConfirmadasTotal()).isEqualByComparingTo("0.00");
        assertThat(repComB.ventasPorVendedor()).noneMatch(v -> vendA.id().equals(v.vendedorId()));

        DashboardCobranzaResponse repCobB = restTemplate.exchange(
                "/api/v1/reportes/cobranza", HttpMethod.GET, new HttpEntity<>(headersB),
                DashboardCobranzaResponse.class
        ).getBody();
        assertThat(repCobB.kpis().totalPorCobrar()).isEqualByComparingTo("0.00");
        assertThat(repCobB.actividadPorVendedor()).extracting(a -> a.usuarioId()).containsExactly(vendB.id());
        assertThat(restTemplate.exchange("/api/v1/leads/" + leadA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/leads/" + leadA.id() + "/estado", HttpMethod.PATCH,
                new HttpEntity<>(new CambioEstadoLeadRequest(EstadoLead.CONTACTADO, "Intento B"), headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/crm/empresas/" + empresaA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/crm/contactos/" + contactoA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/oportunidades/" + oportA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/tareas/" + tareaA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/tareas/" + tareaA.id() + "/completar", HttpMethod.PATCH,
                new HttpEntity<>(new CompletarTareaRequest("Intento B"), headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/tareas/mis-tareas-hoy?responsableId=" + vendA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/ventas/cotizaciones/" + cotA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/ventas/cotizaciones/" + cotA.id() + "/estado?estado=ENVIADA", HttpMethod.PATCH, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(restTemplate.exchange("/api/v1/ventas/pedidos/" + pedA.id(), HttpMethod.GET, new HttpEntity<>(headersB), ProblemDetail.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        // === PRUEBAS CRUZADAS EN LISTADOS, FILTROS FORJANDO propietarioId DE A Y EXPORTACION CSV ===
        PageResponse<OportunidadResponse> opsB = restTemplate.exchange(
                "/api/v1/oportunidades/buscar", HttpMethod.POST,
                new HttpEntity<>(new FiltroOportunidadRequest(
                        null, null, null, null, vendA.id(), null, null, null, null, null, null, null, false, 0, 50, null
                ), headersB),
                new ParameterizedTypeReference<PageResponse<OportunidadResponse>>() {}
        ).getBody();
        assertThat(opsB.content()).noneMatch(o -> o.id().equals(oportA.id()));

        TableroKanbanResponse kanbanB = restTemplate.exchange(
                "/api/v1/oportunidades/kanban", HttpMethod.GET, new HttpEntity<>(headersB),
                TableroKanbanResponse.class
        ).getBody();
        assertThat(kanbanB.columnas().stream().flatMap(c -> c.oportunidades().stream()))
                .noneMatch(o -> o.id().equals(oportA.id()));

        PageResponse<TareaResponse> tareasB = restTemplate.exchange(
                "/api/v1/tareas/buscar", HttpMethod.POST,
                new HttpEntity<>(new FiltroTareaRequest(
                        null, vendA.id(), null, null, null, null, null, null, null, null, false, false, 0, 50, null
                ), headersB),
                new ParameterizedTypeReference<PageResponse<TareaResponse>>() {}
        ).getBody();
        assertThat(tareasB.content()).noneMatch(t -> t.id().equals(tareaA.id()));

        List<CotizacionResponse> cotsB = restTemplate.exchange(
                "/api/v1/ventas/cotizaciones", HttpMethod.GET, new HttpEntity<>(headersB),
                new ParameterizedTypeReference<List<CotizacionResponse>>() {}
        ).getBody();
        assertThat(cotsB).noneMatch(c -> c.id().equals(cotA.id()));

        List<PedidoResponse> pedsB = restTemplate.exchange(
                "/api/v1/ventas/pedidos", HttpMethod.GET, new HttpEntity<>(headersB),
                new ParameterizedTypeReference<List<PedidoResponse>>() {}
        ).getBody();
        assertThat(pedsB).noneMatch(p -> p.id().equals(pedA.id()));

        // Vendedor B no puede exportar por CSV registros de A (o recibe 403 si rol no tiene EXPORTAR)
        ResponseEntity<String> csvOpsB = restTemplate.exchange(
                "/api/v1/oportunidades/exportar-csv", HttpMethod.POST,
                new HttpEntity<>(new FiltroOportunidadRequest(
                        null, null, null, null, vendA.id(), null, null, null, null, null, null, null, false, 0, 50, null
                ), headersB),
                String.class
        );
        if (csvOpsB.getStatusCode() == HttpStatus.OK) {
            assertThat(csvOpsB.getBody()).doesNotContain("Oportunidad Confidencial A");
        } else {
            assertThat(csvOpsB.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }

        // Confirmar que Vendedor B si esta autenticado y tiene su propia cartera vacia/propia
        assertThat(vendB.id()).isNotEqualTo(vendA.id());
    }

    @Test
    void rechazaSqlInjectionCamposFueraDeListaBlancaYEntradasMalformadasSinExponerSql() {
        HttpHeaders admin = autenticar("admin", "YarinalDemo2026!");

        // 1. SQL Injection en parametro q -> tratado como literal parametrizado (0 registros, sin error SQL)
        String sqli = "' OR '1'='1'; DROP TABLE usuario; --";
        ResponseEntity<PageResponse<ContactoResponse>> respQ = restTemplate.exchange(
                "/api/v1/crm/contactos?q={q}", HttpMethod.GET, new HttpEntity<>(admin),
                new ParameterizedTypeReference<PageResponse<ContactoResponse>>() {},
                sqli
        );
        assertThat(respQ.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respQ.getBody().content()).isEmpty();

        // 2. SQL Injection en sort -> rechazado por whitelist con 400 Bad Request sin revelar SQL
        ResponseEntity<String> respSort = restTemplate.exchange(
                "/api/v1/crm/contactos?sort={sort}", HttpMethod.GET, new HttpEntity<>(admin),
                String.class,
                "id; DROP TABLE contacto--,asc"
        );
        assertThat(respSort.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(respSort.getBody()).doesNotContainIgnoringCase("select ").doesNotContainIgnoringCase("Hibernate");

        // 3. Campo fuera de lista blanca en Motor de Filtros Nivel 3 -> 400 Bad Request
        GrupoCondicionDto grupoMalicioso = new GrupoCondicionDto(
                OperadorLogicoFiltro.AND,
                List.of(new CondicionFiltroDto("passwordHash", OperadorFiltro.IGUAL, "x", null, null)),
                List.of()
        );
        FiltroRequest filtroMalicioso = new FiltroRequest(
                null, null, null, null, null, null, null, null, null, null, null, false, null, null,
                grupoMalicioso, 0, 20, null
        );
        ResponseEntity<String> respFiltro = restTemplate.exchange(
                "/api/v1/crm/contactos/buscar", HttpMethod.POST, new HttpEntity<>(filtroMalicioso, admin),
                String.class
        );
        assertThat(respFiltro.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(respFiltro.getBody()).doesNotContainIgnoringCase("SQLGrammarException");

        // 4. Entrada sobredimensionada en login -> 400 Bad Request sin traza ni credenciales
        String usernameGigante = "a".repeat(500);
        ResponseEntity<String> respLargo = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest(usernameGigante, "b".repeat(500)),
                String.class
        );
        assertThat(respLargo.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(respLargo.getBody()).doesNotContain("Exception").doesNotContain("at pe.yarinal");

        // 5. Confirmar que la tabla usuario sigue integra tras los intentos de SQLi
        ResponseEntity<PageResponse<UsuarioResponse>> usuarios = restTemplate.exchange(
                "/api/v1/admin/usuarios", HttpMethod.GET, new HttpEntity<>(admin),
                new ParameterizedTypeReference<PageResponse<UsuarioResponse>>() {}
        );
        assertThat(usuarios.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(usuarios.getBody().totalElements()).isGreaterThanOrEqualTo(7);
    }

    private HttpHeaders autenticar(String username, String password) {
        ResponseEntity<TokenResponse> resp = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest(username, password),
                TokenResponse.class
        );
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(resp.getBody().accessToken());
        return headers;
    }
}
