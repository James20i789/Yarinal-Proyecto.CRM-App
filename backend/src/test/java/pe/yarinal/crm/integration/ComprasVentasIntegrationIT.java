package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.*;
import pe.yarinal.crm.dto.compra.CompraDtos.*;
import pe.yarinal.crm.dto.inventario.InventarioDtos.*;
import pe.yarinal.crm.dto.venta.VentaDtos.*;
import pe.yarinal.crm.entity.enums.EstadoCotizacion;
import pe.yarinal.crm.entity.enums.EstadoOrdenCompra;
import pe.yarinal.crm.entity.enums.EstadoPedido;
import pe.yarinal.crm.entity.enums.TipoProducto;
import pe.yarinal.crm.repository.admin.ImpuestoRepository;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class ComprasVentasIntegrationIT {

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
    void flujoCompletoCompraRecepcionCotizacionPedidoReservaEntregaRollbackYNumeracionConcurrente() throws Exception {
        HttpHeaders headersAdmin = autenticar("admin", "YarinalDemo2026!");

        // 1. Obtener catalogos base (categoria, impuesto, proveedor, almacen, ubicacion)
        Long categoriaId = restTemplate.exchange(
                "/api/v1/catalogo/categorias", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<CategoriaResponse>>() {}
        ).getBody().getFirst().id();
        Long impuestoId = impuestoRepository.findAll().getFirst().getId();
        Long proveedorId = restTemplate.exchange(
                "/api/v1/compras/proveedores", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<ProveedorResponse>>() {}
        ).getBody().getFirst().id();
        UbicacionResponse ubicacion = restTemplate.exchange(
                "/api/v1/inventario/ubicaciones", HttpMethod.GET, new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<List<UbicacionResponse>>() {}
        ).getBody().stream().filter(u -> u.codigo().equals("A1-STOCK")).findFirst().orElseThrow();

        // 2. Crear producto dedicado para trazabilidad limpia
        ProductoResponse prod = restTemplate.exchange(
                "/api/v1/catalogo/productos", HttpMethod.POST,
                new HttpEntity<>(new ProductoRequest(
                        "Switch Industrial 24P IT", "PoE+", categoriaId, "UND", TipoProducto.ALMACENABLE,
                        false, impuestoId, new BigDecimal("500.00"), false, false, true,
                        List.of(new VarianteRequest("IT-SW-24P", null, "Switch 24P", Map.of(), new BigDecimal("500.00"), BigDecimal.ZERO, true, true)),
                        List.of()
                ), headersAdmin),
                ProductoResponse.class
        ).getBody();
        Long varianteId = prod.variantes().getFirst().id();

        // 3. M8: Crear OC -> Confirmar -> Recibir 10 uds a costo 250.0000
        OrdenCompraResponse oc = restTemplate.exchange(
                "/api/v1/compras/ordenes", HttpMethod.POST,
                new HttpEntity<>(new OrdenCompraRequest(
                        proveedorId, ubicacion.almacenId(), "PEN", LocalDate.now().plusDays(5), "OC IT",
                        List.of(new OrdenCompraLineaInput(varianteId, new BigDecimal("10.0000"), new BigDecimal("250.0000")))
                ), headersAdmin),
                OrdenCompraResponse.class
        ).getBody();
        assertThat(oc.codigoDocumento()).startsWith("OC01-");

        restTemplate.exchange("/api/v1/compras/ordenes/" + oc.id() + "/confirmar", HttpMethod.POST, new HttpEntity<>(headersAdmin), OrdenCompraResponse.class);

        ResponseEntity<RecepcionCompraResponse> respRec = restTemplate.exchange(
                "/api/v1/compras/ordenes/" + oc.id() + "/recibir", HttpMethod.POST,
                new HttpEntity<>(new RecepcionCompraRequest(
                        ubicacion.id(), "Recepcion completa",
                        List.of(new RecepcionLineaInput(oc.lineas().getFirst().id(), new BigDecimal("10.0000"), null))
                ), headersAdmin),
                RecepcionCompraResponse.class
        );
        assertThat(respRec.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(respRec.getBody().estadoOrdenActualizado()).isEqualTo(EstadoOrdenCompra.RECIBIDA);

        // 4. M9: Crear Cotizacion (6 uds x 500 = 3000, desc 10% = 2700, IGV 18% = 486, Total = 3186) -> Enviar -> Aceptar -> Convertir a Pedido
        CotizacionResponse cot = restTemplate.exchange(
                "/api/v1/ventas/cotizaciones", HttpMethod.POST,
                new HttpEntity<>(new CotizacionRequest(
                        null, null, null, null, "PEN", LocalDate.now().plusDays(10),
                        new BigDecimal("10.00"), "Cotizacion IT",
                        List.of(new LineaVentaInput(varianteId, new BigDecimal("6.0000"), null, BigDecimal.ZERO))
                ), headersAdmin),
                CotizacionResponse.class
        ).getBody();
        assertThat(cot.subtotal()).isEqualByComparingTo("2700.00");
        assertThat(cot.impuestoTotal()).isEqualByComparingTo("486.00");
        assertThat(cot.total()).isEqualByComparingTo("3186.00");

        restTemplate.exchange("/api/v1/ventas/cotizaciones/" + cot.id() + "/estado?estado=" + EstadoCotizacion.ENVIADA, HttpMethod.PATCH, new HttpEntity<>(headersAdmin), CotizacionResponse.class);
        restTemplate.exchange("/api/v1/ventas/cotizaciones/" + cot.id() + "/estado?estado=" + EstadoCotizacion.ACEPTADA, HttpMethod.PATCH, new HttpEntity<>(headersAdmin), CotizacionResponse.class);

        PedidoResponse pedido = restTemplate.exchange(
                "/api/v1/ventas/cotizaciones/" + cot.id() + "/convertir-pedido", HttpMethod.POST,
                new HttpEntity<>(new ConvertirCotizacionRequest(ubicacion.almacenId(), "Pedido desde cotizacion"), headersAdmin),
                PedidoResponse.class
        ).getBody();
        assertThat(pedido.codigoDocumento()).startsWith("PED01-");
        assertThat(pedido.total()).isEqualByComparingTo("3186.00");

        // 5. Confirmar Pedido -> reserva 6 uds (quedan 4 disponibles de 10 fisicas)
        ResponseEntity<PedidoResponse> respConf = restTemplate.exchange(
                "/api/v1/ventas/pedidos/" + pedido.id() + "/confirmar", HttpMethod.POST,
                new HttpEntity<>(headersAdmin), PedidoResponse.class
        );
        assertThat(respConf.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respConf.getBody().estado()).isEqualTo(EstadoPedido.CONFIRMADO);

        // 6. Rollback ante stock insuficiente: pedir 5 cuando solo hay 4 disponibles -> 409 Conflict
        PedidoResponse pedExceso = restTemplate.exchange(
                "/api/v1/ventas/pedidos", HttpMethod.POST,
                new HttpEntity<>(new PedidoRequest(
                        null, null, ubicacion.almacenId(), null, "PEN", BigDecimal.ZERO, "Exceso stock",
                        List.of(new LineaVentaInput(varianteId, new BigDecimal("5.0000"), null, BigDecimal.ZERO))
                ), headersAdmin),
                PedidoResponse.class
        ).getBody();
        ResponseEntity<ProblemDetail> respFalloStock = restTemplate.exchange(
                "/api/v1/ventas/pedidos/" + pedExceso.id() + "/confirmar", HttpMethod.POST,
                new HttpEntity<>(headersAdmin), ProblemDetail.class
        );
        assertThat(respFalloStock.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // 7. Entregar las 6 uds del pedido confirmado -> descuenta fisico y reservado (quedan 4 fisicas, 0 reservadas)
        ResponseEntity<EntregaVentaResponse> respEnt = restTemplate.exchange(
                "/api/v1/ventas/pedidos/" + pedido.id() + "/entregar", HttpMethod.POST,
                new HttpEntity<>(new EntregaVentaRequest(
                        "Despacho total",
                        List.of(new EntregaLineaInput(pedido.lineas().getFirst().id(), new BigDecimal("6.0000")))
                ), headersAdmin),
                EntregaVentaResponse.class
        );
        assertThat(respEnt.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(respEnt.getBody().estadoPedidoActualizado()).isEqualTo(EstadoPedido.ENTREGADO);

        ConciliacionKardexResponse conc = restTemplate.exchange(
                "/api/v1/inventario/conciliacion/" + varianteId, HttpMethod.GET,
                new HttpEntity<>(headersAdmin), ConciliacionKardexResponse.class
        ).getBody();
        assertThat(conc.conciliado()).isTrue();
        assertThat(conc.existenciaFisicaTotal()).isEqualByComparingTo("4.0000");

        // 8. Numeracion correlativa sin huecos ni duplicados bajo concurrencia (6 hilos simultaneos)
        int hilos = 6;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch listos = new CountDownLatch(hilos);
        CountDownLatch disparo = new CountDownLatch(1);
        List<Future<String>> futuros = new ArrayList<>();

        for (int i = 0; i < hilos; i++) {
            Callable<String> task = () -> {
                listos.countDown();
                disparo.await();
                ResponseEntity<PedidoResponse> r = restTemplate.exchange(
                        "/api/v1/ventas/pedidos", HttpMethod.POST,
                        new HttpEntity<>(new PedidoRequest(
                                null, null, ubicacion.almacenId(), null, "PEN", BigDecimal.ZERO, "Concurrente",
                                List.of(new LineaVentaInput(varianteId, BigDecimal.ONE, null, BigDecimal.ZERO))
                        ), headersAdmin),
                        PedidoResponse.class
                );
                assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                return r.getBody().codigoDocumento();
            };
            futuros.add(pool.submit(task));
        }
        listos.await();
        disparo.countDown();

        Set<String> codigosUnicos = new HashSet<>();
        for (Future<String> f : futuros) {
            codigosUnicos.add(f.get());
        }
        pool.shutdown();
        assertThat(codigosUnicos).hasSize(hilos);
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
