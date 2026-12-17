package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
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
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.automatizacion.AutomatizacionDtos.*;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.*;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.*;
import pe.yarinal.crm.dto.inventario.InventarioDtos.*;
import pe.yarinal.crm.dto.lead.request.LeadPublicoRequest;
import pe.yarinal.crm.dto.lead.response.LeadPublicoResponse;
import pe.yarinal.crm.dto.pipeline.request.CerrarOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.request.OportunidadRequest;
import pe.yarinal.crm.dto.pipeline.response.MotivoCierreResponse;
import pe.yarinal.crm.dto.pipeline.response.OportunidadResponse;
import pe.yarinal.crm.dto.pipeline.response.PipelineResponse;
import pe.yarinal.crm.dto.reporte.ReporteDtos.*;
import pe.yarinal.crm.dto.venta.VentaDtos.*;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.repository.admin.ImpuestoRepository;
import pe.yarinal.crm.service.automatizacion.AutomatizacionScheduler;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class AutomatizacionReportesIntegrationIT {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("yarinal_crm")
            .withUsername("yarinal_test")
            .withPassword("yarinal_test_pass");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ImpuestoRepository impuestoRepository;

    @Autowired
    private AutomatizacionScheduler automatizacionScheduler;

    @Test
    void automatizacionSinEjecucionesDuplicadasYKpisM12ContrastadosContraSqlDeControlEnMysql84() {
        HttpHeaders headersAdmin = autenticar("admin", "YarinalDemo2026!");
        HttpHeaders headersVendedor = autenticar("vendedor", "YarinalDemo2026!");

        // 1. Preparar datos transaccionales reales que disparen las 4 reglas M5 y alimenten todos los KPIs M12
        // 1.a Lead nuevo publico
        ResponseEntity<LeadPublicoResponse> respLead = restTemplate.postForEntity(
                "/api/v1/public/leads",
                new LeadPublicoRequest(
                        "Valeria", "Salazar", "valeria.salazar@it9.pe", "+51 987110099",
                        "Corporacion IT9 SAC", "Directora TI", "google", "cpc", "fase9_it", null, null, null
                ),
                LeadPublicoResponse.class
        );
        assertThat(respLead.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // 1.b Oportunidad ABIERTA inactiva > 7 dias, mas una GANADA y una PERDIDA para Win Rate y Motivos de Perdida
        PipelineResponse pipeline = restTemplate.exchange(
                "/api/v1/pipelines", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<PipelineResponse>>() {}
        ).getBody().getFirst();
        Long etapaProspeccionId = pipeline.etapas().getFirst().id();

        OportunidadResponse opInactiva = restTemplate.exchange(
                "/api/v1/oportunidades", HttpMethod.POST,
                new HttpEntity<>(new OportunidadRequest(
                        "Oportunidad Inactiva 10d IT9", pipeline.id(), etapaProspeccionId,
                        null, null, null, new BigDecimal("20000.00"), "PEN", null, null, null, null, "Para regla 7d"
                ), headersAdmin),
                OportunidadResponse.class
        ).getBody();
        jdbcTemplate.update(
                "UPDATE oportunidad SET ultima_actividad_en = TIMESTAMPADD(DAY, -10, CURRENT_TIMESTAMP(6)), fecha_creacion = TIMESTAMPADD(DAY, -12, CURRENT_TIMESTAMP(6)) WHERE id = ?",
                opInactiva.id()
        );

        List<MotivoCierreResponse> motivosGanada = restTemplate.exchange(
                "/api/v1/pipelines/motivos-cierre?tipo=GANADA", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<MotivoCierreResponse>>() {}
        ).getBody();
        List<MotivoCierreResponse> motivosPerdida = restTemplate.exchange(
                "/api/v1/pipelines/motivos-cierre?tipo=PERDIDA", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<MotivoCierreResponse>>() {}
        ).getBody();

        OportunidadResponse opGanada = restTemplate.exchange(
                "/api/v1/oportunidades", HttpMethod.POST,
                new HttpEntity<>(new OportunidadRequest(
                        "Oportunidad Ganada IT9", pipeline.id(), etapaProspeccionId,
                        null, null, null, new BigDecimal("30000.00"), "PEN", null, null, null, null, null
                ), headersAdmin),
                OportunidadResponse.class
        ).getBody();
        restTemplate.exchange(
                "/api/v1/oportunidades/" + opGanada.id() + "/cerrar", HttpMethod.POST,
                new HttpEntity<>(new CerrarOportunidadRequest(EstadoOportunidad.GANADA, motivosGanada.getFirst().id(), "Contrato firmado"), headersAdmin),
                OportunidadResponse.class
        );

        OportunidadResponse opPerdida = restTemplate.exchange(
                "/api/v1/oportunidades", HttpMethod.POST,
                new HttpEntity<>(new OportunidadRequest(
                        "Oportunidad Perdida IT9", pipeline.id(), etapaProspeccionId,
                        null, null, null, new BigDecimal("12000.00"), "PEN", null, null, null, null, null
                ), headersAdmin),
                OportunidadResponse.class
        ).getBody();
        restTemplate.exchange(
                "/api/v1/oportunidades/" + opPerdida.id() + "/cerrar", HttpMethod.POST,
                new HttpEntity<>(new CerrarOportunidadRequest(EstadoOportunidad.PERDIDA, motivosPerdida.getFirst().id(), "Fuera de presupuesto"), headersAdmin),
                OportunidadResponse.class
        );

        // 1.c Producto con regla de stock bajo + Pedido confirmado + Entrega + Factura vencida + Pago mixto parcial
        Long categoriaId = restTemplate.exchange(
                "/api/v1/catalogo/categorias", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<CategoriaResponse>>() {}
        ).getBody().getFirst().id();
        Long impuestoId = impuestoRepository.findAll().getFirst().getId();
        UbicacionResponse ubicacion = restTemplate.exchange(
                "/api/v1/inventario/ubicaciones", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<UbicacionResponse>>() {}
        ).getBody().stream().filter(u -> u.codigo().equals("A1-STOCK")).findFirst().orElseThrow();

        ContactoResponse contacto = restTemplate.exchange(
                "/api/v1/crm/contactos?page=0&size=5", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<PageResponse<ContactoResponse>>() {}
        ).getBody().content().getFirst();
        Long empresaId = contacto.empresas().isEmpty() ? null : contacto.empresas().getFirst().empresaId();

        ProductoResponse prod = restTemplate.exchange(
                "/api/v1/catalogo/productos", HttpMethod.POST,
                new HttpEntity<>(new ProductoRequest(
                        "Router Core IT9", "M5-M12", categoriaId, "UND", TipoProducto.ALMACENABLE,
                        false, impuestoId, new BigDecimal("400.00"), false, false, true,
                        List.of(new VarianteRequest("IT9-RTR-CORE", null, "Router Core", Map.of(), new BigDecimal("400.00"), BigDecimal.ZERO, true, true)),
                        List.of()
                ), headersAdmin),
                ProductoResponse.class
        ).getBody();
        Long varianteId = prod.variantes().getFirst().id();

        // Ingresar 8 uds a costo 200.0000 y configurar stock minimo = 10 -> dispara STOCK_BAJO tras vender 3 uds (quedan 5 <= 10)
        restTemplate.exchange(
                "/api/v1/inventario/movimientos", HttpMethod.POST,
                new HttpEntity<>(new MovimientoStockRequest(
                        TipoMovimientoStock.ENTRADA, varianteId, null, ubicacion.id(), null,
                        new BigDecimal("8.0000"), new BigDecimal("200.0000"), "Ingreso inicial IT9", "AJUSTE", 1L
                ), headersAdmin),
                MovimientoStockResponse.class
        );
        restTemplate.exchange(
                "/api/v1/inventario/reabastecimiento", HttpMethod.POST,
                new HttpEntity<>(new ReglaReabastecimientoRequest(
                        varianteId, ubicacion.almacenId(), new BigDecimal("10.0000"), new BigDecimal("40.0000"), new BigDecimal("20.0000"), true
                ), headersAdmin),
                AlertaReabastecimientoResponse.class
        );

        PedidoResponse pedido = restTemplate.exchange(
                "/api/v1/ventas/pedidos", HttpMethod.POST,
                new HttpEntity<>(new PedidoRequest(
                        contacto.id(), empresaId, ubicacion.almacenId(), null, "PEN", BigDecimal.ZERO, "Pedido IT9",
                        List.of(new LineaVentaInput(varianteId, new BigDecimal("3.0000"), new BigDecimal("400.00"), BigDecimal.ZERO))
                ), headersAdmin),
                PedidoResponse.class
        ).getBody();
        restTemplate.exchange("/api/v1/ventas/pedidos/" + pedido.id() + "/confirmar", HttpMethod.POST, new HttpEntity<>(headersAdmin), PedidoResponse.class);
        restTemplate.exchange(
                "/api/v1/ventas/pedidos/" + pedido.id() + "/entregar", HttpMethod.POST,
                new HttpEntity<>(new EntregaVentaRequest(
                        "Entrega IT9", List.of(new EntregaLineaInput(pedido.lineas().getFirst().id(), new BigDecimal("3.0000")))
                ), headersAdmin),
                EntregaVentaResponse.class
        );

        LocalDate hoyUtc = LocalDate.now(ZoneOffset.UTC);
        FacturaResponse facVencida = restTemplate.exchange(
                "/api/v1/facturacion/facturas", HttpMethod.POST,
                new HttpEntity<>(new EmitirFacturaRequest(
                        pedido.id(), hoyUtc.minusDays(50), hoyUtc.minusDays(20), "Comprobante vencido IT9", List.of()
                ), headersAdmin),
                FacturaResponse.class
        ).getBody();
        // Pago parcial mixto: 300 TARJETA + 200 EFECTIVO sobre 1416.00 -> saldo pendiente 916.00 vencido
        restTemplate.exchange(
                "/api/v1/facturacion/facturas/" + facVencida.id() + "/pagos", HttpMethod.POST,
                new HttpEntity<>(new RegistrarPagoRequest(
                        new BigDecimal("500.00"), "Abono parcial mixto IT9",
                        List.of(
                                new PagoDetalleInput(MetodoPago.TARJETA, new BigDecimal("300.00"), "POS-IT9"),
                                new PagoDetalleInput(MetodoPago.EFECTIVO, new BigDecimal("200.00"), null)
                        )
                ), headersAdmin),
                PagoResponse.class
        );

        // =========================================================================
        // 2. PARTE A (M5): Verificar ejecucion de reglas y CERO DUPLICADOS al re-disparar
        // =========================================================================
        ResumenCicloAutomatizacionResponse ciclo1 = restTemplate.exchange(
                "/api/v1/automatizacion/ejecutar-ciclo", HttpMethod.POST, new HttpEntity<>(headersAdmin),
                ResumenCicloAutomatizacionResponse.class
        ).getBody();
        assertThat(ciclo1.reglasEvaluadas()).isGreaterThanOrEqualTo(4);
        assertThat(ciclo1.nuevasEjecuciones()).isGreaterThanOrEqualTo(4);
        assertThat(ciclo1.tareasGeneradas()).isGreaterThanOrEqualTo(4);
        assertThat(ciclo1.correosRegistrados()).isGreaterThanOrEqualTo(4);

        Long conteoEjecuciones1 = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM regla_ejecucion", Long.class);
        Long conteoCorreos1 = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM envio_correo_log", Long.class);
        Long conteoTareas1 = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tarea", Long.class);

        // Re-disparar por endpoint REST y por @Scheduled bean directamente -> CERO duplicados
        ResumenCicloAutomatizacionResponse ciclo2 = restTemplate.exchange(
                "/api/v1/automatizacion/ejecutar-ciclo", HttpMethod.POST, new HttpEntity<>(headersAdmin),
                ResumenCicloAutomatizacionResponse.class
        ).getBody();
        assertThat(ciclo2.nuevasEjecuciones()).isZero();
        assertThat(ciclo2.tareasGeneradas()).isZero();
        assertThat(ciclo2.correosRegistrados()).isZero();
        assertThat(ciclo2.ejecucionesOmitidasPorIdempotencia()).isEqualTo(ciclo1.nuevasEjecuciones());

        automatizacionScheduler.ejecutarRevisionPeriodicaIdempotente();

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM regla_ejecucion", Long.class)).isEqualTo(conteoEjecuciones1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM envio_correo_log", Long.class)).isEqualTo(conteoCorreos1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tarea", Long.class)).isEqualTo(conteoTareas1);

        // =========================================================================
        // 3. PARTE B (M12): Contrastar CADA KPI con su consulta SQL de control independiente
        // =========================================================================
        LocalDate desde = hoyUtc.minusDays(180);
        LocalDate hasta = hoyUtc.plusDays(1);
        Timestamp desdeTs = Timestamp.from(desde.atStartOfDay().toInstant(ZoneOffset.UTC));
        Timestamp hastaTs = Timestamp.from(hasta.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));

        // 3.a Comercial
        DashboardComercialResponse repCom = restTemplate.exchange(
                "/api/v1/reportes/comercial?desde=" + desde + "&hasta=" + hasta,
                HttpMethod.GET, new HttpEntity<>(headersAdmin), DashboardComercialResponse.class
        ).getBody();

        Long sqlTotalLeads = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lead_prospecto WHERE archivado = 0 AND fusionado_en_id IS NULL AND fecha_creacion >= ? AND fecha_creacion < ?",
                Long.class, desdeTs, hastaTs
        );
        BigDecimal sqlVentasTotal = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(total), 0.00) FROM pedido WHERE estado NOT IN ('BORRADOR', 'CANCELADO') AND fecha_creacion >= ? AND fecha_creacion < ?",
                BigDecimal.class, desdeTs, hastaTs
        );
        BigDecimal sqlForecast = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(ROUND(monto * probabilidad / 100.0, 2)), 0.00) FROM oportunidad WHERE archivado = 0 AND estado = 'ABIERTA'",
                BigDecimal.class
        );
        BigDecimal sqlWinRate = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(ROUND(100.0 * SUM(CASE WHEN estado = 'GANADA' THEN 1 ELSE 0 END)
                       / NULLIF(SUM(CASE WHEN estado IN ('GANADA', 'PERDIDA') THEN 1 ELSE 0 END), 0), 2), 0.00)
                  FROM oportunidad
                 WHERE archivado = 0 AND fecha_creacion >= ? AND fecha_creacion < ?
                """,
                BigDecimal.class, desdeTs, hastaTs
        );

        assertThat(repCom.kpis().totalLeads()).isEqualTo(sqlTotalLeads);
        assertThat(repCom.kpis().ventasConfirmadasTotal()).isEqualByComparingTo(sqlVentasTotal);
        assertThat(repCom.kpis().forecastPonderadoTotal()).isEqualByComparingTo(sqlForecast);
        assertThat(repCom.kpis().winRatePct()).isEqualByComparingTo(sqlWinRate);

        BigDecimal sumaVentasPorFuente = repCom.ventasPorFuente().stream()
                .map(VentaFuenteItem::montoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(sumaVentasPorFuente).isEqualByComparingTo(sqlVentasTotal);
        assertThat(repCom.motivosPerdida()).isNotEmpty();

        // 3.b Inventario
        DashboardInventarioResponse repInv = restTemplate.exchange(
                "/api/v1/reportes/inventario?desde=" + desde + "&hasta=" + hasta,
                HttpMethod.GET, new HttpEntity<>(headersAdmin), DashboardInventarioResponse.class
        ).getBody();

        BigDecimal sqlValorizado = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(ROUND(e.cant_fisica * pv.costo_promedio, 2)), 0.00)
                  FROM existencia e
                  JOIN ubicacion u ON u.id = e.ubicacion_id
                  JOIN almacen a ON a.id = u.almacen_id
                  JOIN producto_variante pv ON pv.id = e.variante_id
                 WHERE a.activo = 1
                """,
                BigDecimal.class
        );
        BigDecimal sqlUnidadesFisicas = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(e.cant_fisica), 0.0000)
                  FROM existencia e
                  JOIN ubicacion u ON u.id = e.ubicacion_id
                  JOIN almacen a ON a.id = u.almacen_id
                 WHERE a.activo = 1
                """,
                BigDecimal.class
        );

        assertThat(repInv.kpis().stockValorizadoTotal()).isEqualByComparingTo(sqlValorizado);
        assertThat(repInv.kpis().totalUnidadesFisicas()).isEqualByComparingTo(sqlUnidadesFisicas);
        assertThat(repInv.kpis().totalSkusConStockBajo()).isEqualTo(repInv.alertasStockBajo().size());

        // 3.c Cobranza y Actividad
        DashboardCobranzaResponse repCob = restTemplate.exchange(
                "/api/v1/reportes/cobranza?desde=" + desde + "&hasta=" + hasta + "&fechaCorte=" + hoyUtc,
                HttpMethod.GET, new HttpEntity<>(headersAdmin), DashboardCobranzaResponse.class
        ).getBody();

        BigDecimal sqlTotalPorCobrar = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(saldo), 0.00) FROM factura WHERE estado IN ('EMITIDA', 'PAGADA_PARCIAL', 'VENCIDA') AND saldo > 0.00",
                BigDecimal.class
        );
        BigDecimal sqlTotalCobrado = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(monto_aplicado), 0.00) FROM pago WHERE revertido = 0 AND fecha_pago >= ? AND fecha_pago < ?",
                BigDecimal.class, desdeTs, hastaTs
        );

        assertThat(repCob.kpis().totalPorCobrar()).isEqualByComparingTo(sqlTotalPorCobrar);
        assertThat(repCob.kpis().totalCobradoPeriodo()).isEqualByComparingTo(sqlTotalCobrado);
        BigDecimal sumaTramos = repCob.kpis().tramo0a30()
                .add(repCob.kpis().tramo31a60())
                .add(repCob.kpis().tramo61a90())
                .add(repCob.kpis().tramoMas90());
        assertThat(sumaTramos).isEqualByComparingTo(sqlTotalPorCobrar);
        assertThat(repCob.cobrosPorMetodoPago()).extracting(CobroMetodoPagoItem::metodoPago)
                .contains("TARJETA", "EFECTIVO");

        // 3.d Exportacion CSV protegida por RBAC
        ResponseEntity<String> csvOk = restTemplate.exchange(
                "/api/v1/reportes/exportar-csv?tipo=COMERCIAL",
                HttpMethod.GET, new HttpEntity<>(headersAdmin), String.class
        );
        assertThat(csvOk.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(csvOk.getBody()).contains("VENTAS_CONFIRMADAS");

        ResponseEntity<String> csvForbidden = restTemplate.exchange(
                "/api/v1/reportes/exportar-csv?tipo=COMERCIAL",
                HttpMethod.GET, new HttpEntity<>(headersVendedor), String.class
        );
        assertThat(csvForbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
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
