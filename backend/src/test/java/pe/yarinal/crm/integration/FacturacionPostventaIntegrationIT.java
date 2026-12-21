package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.*;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.response.ActividadTimelineResponse;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.*;
import pe.yarinal.crm.dto.inventario.InventarioDtos.*;
import pe.yarinal.crm.dto.postventa.PostventaDtos.*;
import pe.yarinal.crm.dto.venta.VentaDtos.*;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.repository.admin.ImpuestoRepository;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class FacturacionPostventaIntegrationIT {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("yarinal_crm")
            .withUsername("yarinal_test")
            .withPassword("yarinal_test_pass");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ImpuestoRepository impuestoRepository;

    @Test
    void flujoFacturacionPagosMixtosVueltoExactoAnulacionAtomicaAntiguedadSaldosYTicketsSla() throws Exception {
        HttpHeaders headersAdmin = autenticar("admin", "YarinalDemo2026!");

        // 1. Obtener catalogos base (categoria, impuesto, ubicacion A1-STOCK y contacto demo)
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

        // 2. Crear producto dedicado IT-FAC-SRV (S/ 250.00 + IGV 18% = S/ 295.00 por unidad) e ingresar 20 uds en A1-STOCK
        ProductoResponse prod = restTemplate.exchange(
                "/api/v1/catalogo/productos", HttpMethod.POST,
                new HttpEntity<>(new ProductoRequest(
                        "Firewall Empresarial IT M10", "UTM", categoriaId, "UND", TipoProducto.ALMACENABLE,
                        false, impuestoId, new BigDecimal("250.00"), false, false, true,
                        List.of(new VarianteRequest("IT-FAC-UTM", null, "Firewall UTM", Map.of(), new BigDecimal("250.00"), BigDecimal.ZERO, true, true)),
                        List.of()
                ), headersAdmin),
                ProductoResponse.class
        ).getBody();
        Long varianteId = prod.variantes().getFirst().id();

        restTemplate.exchange(
                "/api/v1/inventario/movimientos", HttpMethod.POST,
                new HttpEntity<>(new MovimientoStockRequest(
                        TipoMovimientoStock.ENTRADA, varianteId, null, ubicacion.id(), null,
                        new BigDecimal("20.0000"), new BigDecimal("140.0000"), "Stock inicial IT Fase 8.A", "AJUSTE_INICIAL", 1L
                ), headersAdmin),
                MovimientoStockResponse.class
        );

        // 3. Crear Pedido por 4 uds (total = 1180.00), confirmar (reserva 4 uds) y entregar las 4 uds (stock fisico baja 20 -> 16)
        PedidoResponse pedido1 = restTemplate.exchange(
                "/api/v1/ventas/pedidos", HttpMethod.POST,
                new HttpEntity<>(new PedidoRequest(
                        contacto.id(), empresaId, ubicacion.almacenId(), null, "PEN", BigDecimal.ZERO, "Pedido IT Facturacion",
                        List.of(new LineaVentaInput(varianteId, new BigDecimal("4.0000"), new BigDecimal("250.00"), BigDecimal.ZERO))
                ), headersAdmin),
                PedidoResponse.class
        ).getBody();
        Long pedido1LineaId = pedido1.lineas().getFirst().id();

        restTemplate.exchange("/api/v1/ventas/pedidos/" + pedido1.id() + "/confirmar", HttpMethod.POST, new HttpEntity<>(headersAdmin), PedidoResponse.class);
        restTemplate.exchange(
                "/api/v1/ventas/pedidos/" + pedido1.id() + "/entregar", HttpMethod.POST,
                new HttpEntity<>(new EntregaVentaRequest(
                        "Despacho total", List.of(new EntregaLineaInput(pedido1LineaId, new BigDecimal("4.0000")))
                ), headersAdmin),
                EntregaVentaResponse.class
        );

        ConciliacionKardexResponse kardexTrasEntrega = restTemplate.exchange(
                "/api/v1/inventario/conciliacion/" + varianteId, HttpMethod.GET, new HttpEntity<>(headersAdmin),
                ConciliacionKardexResponse.class
        ).getBody();
        assertThat(kardexTrasEntrega.existenciaFisicaTotal()).isEqualByComparingTo("16.0000");
        assertThat(kardexTrasEntrega.conciliado()).isTrue();

        // 4. Emitir comprobante interno parcial por 2 uds (2 x 250 = 500 + IGV 90 = 590.00)
        ResponseEntity<FacturaResponse> respFac = restTemplate.exchange(
                "/api/v1/facturacion/facturas", HttpMethod.POST,
                new HttpEntity<>(new EmitirFacturaRequest(
                        pedido1.id(), LocalDate.now(), LocalDate.now().plusDays(15), "Facturacion parcial 2 uds",
                        List.of(new EmitirFacturaLineaInput(pedido1LineaId, new BigDecimal("2.0000")))
                ), headersAdmin),
                FacturaResponse.class
        );
        assertThat(respFac.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        FacturaResponse fac1 = respFac.getBody();
        assertThat(fac1.codigoDocumento()).startsWith("B001-");
        assertThat(fac1.total()).isEqualByComparingTo("590.00");
        assertThat(fac1.saldo()).isEqualByComparingTo("590.00");
        assertThat(fac1.estado()).isEqualTo(EstadoFactura.EMITIDA);

        // Verificar listados sin N+1 (@EntityGraph) sobre MySQL 8.4 real
        ResponseEntity<List<FacturaResponse>> listadoFacturas = restTemplate.exchange(
                "/api/v1/facturacion/facturas", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<>() {}
        );
        assertThat(listadoFacturas.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listadoFacturas.getBody()).anyMatch(f -> f.id().equals(fac1.id()) && !f.lineas().isEmpty());

        ResponseEntity<List<PedidoResponse>> listadoPedidos = restTemplate.exchange(
                "/api/v1/ventas/pedidos", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<>() {}
        );
        assertThat(listadoPedidos.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listadoPedidos.getBody()).anyMatch(p -> p.id().equals(pedido1.id()) && !p.lineas().isEmpty());

        // 5. Pago parcial TRANSFERENCIA S/ 150.00 -> PAGADA_PARCIAL (saldo 440.00) + Nota de Credito S/ 40.00 -> saldo 400.00
        PagoResponse pagoParcial = restTemplate.exchange(
                "/api/v1/facturacion/facturas/" + fac1.id() + "/pagos", HttpMethod.POST,
                new HttpEntity<>(new RegistrarPagoRequest(
                        null, "Adelanto transferencia",
                        List.of(new PagoDetalleInput(MetodoPago.TRANSFERENCIA, new BigDecimal("150.00"), "BCP-7712"))
                ), headersAdmin),
                PagoResponse.class
        ).getBody();
        assertThat(pagoParcial.estadoFacturaActualizado()).isEqualTo(EstadoFactura.PAGADA_PARCIAL);
        assertThat(pagoParcial.saldoRestanteFactura()).isEqualByComparingTo("440.00");

        NotaCreditoResponse nc = restTemplate.exchange(
                "/api/v1/facturacion/facturas/" + fac1.id() + "/notas-credito", HttpMethod.POST,
                new HttpEntity<>(new NotaCreditoRequest("Descuento comercial post-entrega", new BigDecimal("40.00")), headersAdmin),
                NotaCreditoResponse.class
        ).getBody();
        assertThat(nc.codigoDocumento()).startsWith("NC01-");
        assertThat(nc.saldoRestanteFactura()).isEqualByComparingTo("400.00");

        // 6. Pago mixto: BILLETERA_QR (220.00) + TARJETA (100.00) + EFECTIVO (115.50) = 435.50 recibido sobre saldo 400.00 -> vuelto exacto 35.50!
        PagoResponse pagoMixto = restTemplate.exchange(
                "/api/v1/facturacion/facturas/" + fac1.id() + "/pagos", HttpMethod.POST,
                new HttpEntity<>(new RegistrarPagoRequest(
                        null, "Liquidacion con pago mixto",
                        List.of(
                                new PagoDetalleInput(MetodoPago.BILLETERA_QR, new BigDecimal("220.00"), "YAPE-8810"),
                                new PagoDetalleInput(MetodoPago.TARJETA, new BigDecimal("100.00"), "VISA-3310"),
                                new PagoDetalleInput(MetodoPago.EFECTIVO, new BigDecimal("115.50"), null)
                        )
                ), headersAdmin),
                PagoResponse.class
        ).getBody();
        assertThat(pagoMixto.montoRecibido()).isEqualByComparingTo("435.50");
        assertThat(pagoMixto.montoAplicado()).isEqualByComparingTo("400.00");
        assertThat(pagoMixto.vuelto()).isEqualByComparingTo("35.50");
        assertThat(pagoMixto.saldoRestanteFactura()).isEqualByComparingTo("0.00");
        assertThat(pagoMixto.estadoFacturaActualizado()).isEqualTo(EstadoFactura.PAGADA);

        // 7. Anulacion atomica de fac1 con revertirStock=true -> factura ANULADA, pagos revertidos y stock sube de 16.0000 a 18.0000
        FacturaResponse facAnulada = restTemplate.exchange(
                "/api/v1/facturacion/facturas/" + fac1.id() + "/anular", HttpMethod.POST,
                new HttpEntity<>(new AnularFacturaRequest("Devolucion integral de equipos facturados", true, ubicacion.id()), headersAdmin),
                FacturaResponse.class
        ).getBody();
        assertThat(facAnulada.estado()).isEqualTo(EstadoFactura.ANULADA);
        assertThat(facAnulada.saldo()).isEqualByComparingTo("0.00");

        List<PagoResponse> pagosTrasAnulacion = restTemplate.exchange(
                "/api/v1/facturacion/facturas/" + fac1.id() + "/pagos", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<PagoResponse>>() {}
        ).getBody();
        assertThat(pagosTrasAnulacion).hasSize(2).allMatch(PagoResponse::revertido);

        ConciliacionKardexResponse kardexTrasAnulacion = restTemplate.exchange(
                "/api/v1/inventario/conciliacion/" + varianteId, HttpMethod.GET, new HttpEntity<>(headersAdmin),
                ConciliacionKardexResponse.class
        ).getBody();
        assertThat(kardexTrasAnulacion.existenciaFisicaTotal()).isEqualByComparingTo("18.0000");
        assertThat(kardexTrasAnulacion.conciliado()).isTrue();

        // 8. Cuentas por cobrar con antiguedad (0-30, 31-60, 61-90, +90 dias)
        PedidoResponse pedidoAging = restTemplate.exchange(
                "/api/v1/ventas/pedidos", HttpMethod.POST,
                new HttpEntity<>(new PedidoRequest(
                        contacto.id(), empresaId, ubicacion.almacenId(), null, "PEN", BigDecimal.ZERO, "Pedido Aging IT",
                        List.of(new LineaVentaInput(varianteId, new BigDecimal("10.0000"), new BigDecimal("250.00"), BigDecimal.ZERO))
                ), headersAdmin),
                PedidoResponse.class
        ).getBody();
        Long lineaAgingId = pedidoAging.lineas().getFirst().id();
        restTemplate.exchange("/api/v1/ventas/pedidos/" + pedidoAging.id() + "/confirmar", HttpMethod.POST, new HttpEntity<>(headersAdmin), PedidoResponse.class);

        LocalDate corte = LocalDate.of(2026, 10, 15);
        // 1 ud = 295.00 en 0-30 (15 dias), 2 uds = 590.00 en 31-60 (45 dias), 3 uds = 885.00 en 61-90 (75 dias), 4 uds = 1180.00 en +90 (120 dias)
        emitirFacturaTramo(headersAdmin, pedidoAging.id(), lineaAgingId, "1.0000", corte.minusDays(45), corte.minusDays(15));
        emitirFacturaTramo(headersAdmin, pedidoAging.id(), lineaAgingId, "2.0000", corte.minusDays(75), corte.minusDays(45));
        emitirFacturaTramo(headersAdmin, pedidoAging.id(), lineaAgingId, "3.0000", corte.minusDays(105), corte.minusDays(75));
        emitirFacturaTramo(headersAdmin, pedidoAging.id(), lineaAgingId, "4.0000", corte.minusDays(150), corte.minusDays(120));

        restTemplate.exchange(
                "/api/v1/facturacion/cuentas-por-cobrar/marcar-vencidas?fechaCorte=" + corte,
                HttpMethod.POST, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<Map<String, Object>>() {}
        );

        AntiguedadSaldosResponse aging = restTemplate.exchange(
                "/api/v1/facturacion/cuentas-por-cobrar/antiguedad?fechaCorte=" + corte,
                HttpMethod.GET, new HttpEntity<>(headersAdmin),
                AntiguedadSaldosResponse.class
        ).getBody();
        assertThat(aging.tramo0a30()).isEqualByComparingTo("295.00");
        assertThat(aging.tramo31a60()).isEqualByComparingTo("590.00");
        assertThat(aging.tramo61a90()).isEqualByComparingTo("885.00");
        assertThat(aging.tramoMas90()).isEqualByComparingTo("1180.00");
        assertThat(aging.totalPorCobrar()).isEqualByComparingTo("2950.00");

        // 9. M11 Postventa: Ticket con SLA, pausa en ESPERANDO_CLIENTE y registro automatico en linea de tiempo
        ResponseEntity<TicketResponse> respTkt = restTemplate.exchange(
                "/api/v1/tickets", HttpMethod.POST,
                new HttpEntity<>(new TicketRequest(
                        "Falla en fuente redundante Firewall UTM",
                        "Fuente PSU-2 reporta alarma termica",
                        "GARANTIA",
                        PrioridadTicket.ALTA,
                        contacto.id(),
                        empresaId,
                        pedido1.id(),
                        null
                ), headersAdmin),
                TicketResponse.class
        );
        assertThat(respTkt.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        TicketResponse tkt = respTkt.getBody();
        assertThat(tkt.codigoDocumento()).startsWith("TKT01-");
        assertThat(tkt.estado()).isEqualTo(EstadoTicket.ABIERTO);
        Instant limiteResolucionInicial = tkt.limiteResolucion();

        // ABIERTO -> EN_PROCESO -> ESPERANDO_CLIENTE (pausa real >= 1s) -> EN_PROCESO -> RESUELTO -> CERRADO
        TicketResponse tktProceso = cambiarEstadoTicket(headersAdmin, tkt.id(), EstadoTicket.EN_PROCESO, "Diagnostico iniciado");
        assertThat(tktProceso.primeraRespuestaEn()).isNotNull();

        TicketResponse tktPausado = cambiarEstadoTicket(headersAdmin, tkt.id(), EstadoTicket.ESPERANDO_CLIENTE, "Solicitando foto de serial PSU-2");
        assertThat(tktPausado.slaPausado()).isTrue();

        Thread.sleep(1150L);

        TicketResponse tktReanudado = cambiarEstadoTicket(headersAdmin, tkt.id(), EstadoTicket.EN_PROCESO, "Cliente envio evidencia");
        assertThat(tktReanudado.slaPausado()).isFalse();
        assertThat(tktReanudado.slaPausaSegundos()).isGreaterThanOrEqualTo(1L);
        assertThat(tktReanudado.limiteResolucion()).isEqualTo(limiteResolucionInicial.plusSeconds(tktReanudado.slaPausaSegundos()));

        TicketResponse tktResuelto = cambiarEstadoTicket(headersAdmin, tkt.id(), EstadoTicket.RESUELTO, "Reemplazo de modulo PSU-2 completado");
        assertThat(tktResuelto.resueltoEn()).isNotNull();

        TicketResponse tktCerrado = cambiarEstadoTicket(headersAdmin, tkt.id(), EstadoTicket.CERRADO, "Conformidad firmada por cliente");
        assertThat(tktCerrado.estado()).isEqualTo(EstadoTicket.CERRADO);
        assertThat(tktCerrado.cerradoEn()).isNotNull();

        // Verificar que la creacion y transiciones del ticket quedaron registradas en la linea de tiempo del contacto
        PageResponse<ActividadTimelineResponse> timeline = restTemplate.exchange(
                "/api/v1/crm/contactos/" + contacto.id() + "/linea-tiempo?page=0&size=20",
                HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<PageResponse<ActividadTimelineResponse>>() {}
        ).getBody();
        assertThat(timeline.content())
                .anyMatch(a -> a.entidadTipo() == EntidadActividad.TICKET && a.resumen().contains(tkt.codigoDocumento()));
    }

    private void emitirFacturaTramo(
            HttpHeaders headers,
            Long pedidoId,
            Long pedidoLineaId,
            String cantidad,
            LocalDate emision,
            LocalDate vencimiento
    ) {
        ResponseEntity<FacturaResponse> resp = restTemplate.exchange(
                "/api/v1/facturacion/facturas", HttpMethod.POST,
                new HttpEntity<>(new EmitirFacturaRequest(
                        pedidoId, emision, vencimiento, "Tramo aging",
                        List.of(new EmitirFacturaLineaInput(pedidoLineaId, new BigDecimal(cantidad)))
                ), headers),
                FacturaResponse.class
        );
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    private TicketResponse cambiarEstadoTicket(HttpHeaders headers, Long ticketId, EstadoTicket destino, String comentario) {
        ResponseEntity<TicketResponse> resp = restTemplate.exchange(
                "/api/v1/tickets/" + ticketId + "/estado", HttpMethod.PATCH,
                new HttpEntity<>(new CambioEstadoTicketRequest(destino, comentario), headers),
                TicketResponse.class
        );
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        return resp.getBody();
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
