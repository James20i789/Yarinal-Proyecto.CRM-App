package pe.yarinal.crm.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import pe.yarinal.crm.dto.inventario.InventarioDtos.*;
import pe.yarinal.crm.entity.enums.EstadoConteoFisico;
import pe.yarinal.crm.entity.enums.TipoMovimientoStock;
import pe.yarinal.crm.entity.enums.TipoProducto;
import pe.yarinal.crm.repository.admin.ImpuestoRepository;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
class CatalogoInventarioIntegrationIT {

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
    void flujoCompletoCatalogoKardexConciliacionConteoYConcurrenciaMultihiloMysql84() throws Exception {
        HttpHeaders headersAdmin = autenticar("admin", "YarinalDemo2026!");

        // 1. Obtener categoria, impuesto y ubicaciones sembradas por V6 + demo
        ResponseEntity<List<CategoriaResponse>> respCats = restTemplate.exchange(
                "/api/v1/catalogo/categorias",
                HttpMethod.GET,
                new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<>() {}
        );
        Long categoriaId = respCats.getBody().getFirst().id();
        Long impuestoId = impuestoRepository.findAll().getFirst().getId();

        ResponseEntity<List<UbicacionResponse>> respUbics = restTemplate.exchange(
                "/api/v1/inventario/ubicaciones",
                HttpMethod.GET,
                new HttpEntity<>(headersAdmin),
                new ParameterizedTypeReference<>() {}
        );
        UbicacionResponse ubicOrigen = respUbics.getBody().stream()
                .filter(u -> u.codigo().equals("A1-STOCK")).findFirst().orElseThrow();
        UbicacionResponse ubicDestino = respUbics.getBody().stream()
                .filter(u -> u.codigo().equals("N1-STOCK")).findFirst().orElseThrow();

        // 2. Crear producto almacenable con variante SKU unico
        ProductoRequest prodReq = new ProductoRequest(
                "Terminal Portatil Inventario IT",
                "Colector de datos industrial",
                categoriaId,
                "UND",
                TipoProducto.ALMACENABLE,
                false,
                impuestoId,
                new BigDecimal("1000.00"),
                false,
                false,
                true,
                List.of(new VarianteRequest(
                        "IT-TERM-001", "7759990001112", "Terminal 4G · 64GB",
                        Map.of("red", "4G"), new BigDecimal("1000.00"), BigDecimal.ZERO, true, true
                )),
                List.of()
        );
        ResponseEntity<ProductoResponse> respProd = restTemplate.exchange(
                "/api/v1/catalogo/productos",
                HttpMethod.POST,
                new HttpEntity<>(prodReq, headersAdmin),
                ProductoResponse.class
        );
        assertThat(respProd.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long varianteId = respProd.getBody().variantes().getFirst().id();

        // 3. Dos entradas con costos distintos para verificar costo promedio ponderado exacto
        restTemplate.exchange(
                "/api/v1/inventario/movimientos",
                HttpMethod.POST,
                new HttpEntity<>(new MovimientoStockRequest(
                        TipoMovimientoStock.ENTRADA, varianteId, null, ubicOrigen.id(), null,
                        new BigDecimal("10.0000"), new BigDecimal("100.0000"), "Compra lote 1", "OC", 1L
                ), headersAdmin),
                MovimientoStockResponse.class
        );
        restTemplate.exchange(
                "/api/v1/inventario/movimientos",
                HttpMethod.POST,
                new HttpEntity<>(new MovimientoStockRequest(
                        TipoMovimientoStock.ENTRADA, varianteId, null, ubicOrigen.id(), null,
                        new BigDecimal("10.0000"), new BigDecimal("140.0000"), "Compra lote 2", "OC", 2L
                ), headersAdmin),
                MovimientoStockResponse.class
        );

        // Verificar costo promedio = (10*100 + 10*140)/20 = 120.0000
        ResponseEntity<ProductoResponse> respProdAct = restTemplate.exchange(
                "/api/v1/catalogo/productos/" + respProd.getBody().id(),
                HttpMethod.GET,
                new HttpEntity<>(headersAdmin),
                ProductoResponse.class
        );
        assertThat(respProdAct.getBody().variantes().getFirst().costoPromedio()).isEqualByComparingTo("120.0000");

        // 4. Transferencia de 5 unidades hacia Sucursal Norte (quedan 15 en A1-STOCK y 5 en N1-STOCK)
        ResponseEntity<MovimientoStockResponse> respTransf = restTemplate.exchange(
                "/api/v1/inventario/movimientos",
                HttpMethod.POST,
                new HttpEntity<>(new MovimientoStockRequest(
                        TipoMovimientoStock.TRANSFERENCIA, varianteId, ubicOrigen.id(), ubicDestino.id(), null,
                        new BigDecimal("5.0000"), null, "Reposicion Sucursal Norte", null, null
                ), headersAdmin),
                MovimientoStockResponse.class
        );
        assertThat(respTransf.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // 5. Intento de salida que supera disponible (pedir 16 cuando hay 15 en A1-STOCK) -> 409 Conflict
        ResponseEntity<ProblemDetail> respNegativo = restTemplate.exchange(
                "/api/v1/inventario/movimientos",
                HttpMethod.POST,
                new HttpEntity<>(new MovimientoStockRequest(
                        TipoMovimientoStock.SALIDA, varianteId, ubicOrigen.id(), null, null,
                        new BigDecimal("16.0000"), null, "Intento stock negativo", null, null
                ), headersAdmin),
                ProblemDetail.class
        );
        assertThat(respNegativo.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // 6. Prueba de concurrencia multihilo con PESSIMISTIC_WRITE:
        //    10 hilos concurrentes intentan retirar 3 unidades cada uno sobre 15 disponibles en A1-STOCK.
        //    Exactamente 5 deben tener exito (201) y 5 deben ser rechazados (409), stock final = 0.0000.
        int totalHilos = 10;
        ExecutorService pool = Executors.newFixedThreadPool(totalHilos);
        CountDownLatch listos = new CountDownLatch(totalHilos);
        CountDownLatch disparo = new CountDownLatch(1);
        List<Future<HttpStatus>> resultados = new ArrayList<>();

        for (int i = 0; i < totalHilos; i++) {
            final int idx = i;
            Callable<HttpStatus> tarea = () -> {
                listos.countDown();
                disparo.await();
                ResponseEntity<String> r = restTemplate.exchange(
                        "/api/v1/inventario/movimientos",
                        HttpMethod.POST,
                        new HttpEntity<>(new MovimientoStockRequest(
                                TipoMovimientoStock.SALIDA, varianteId, ubicOrigen.id(), null, null,
                                new BigDecimal("3.0000"), null, "Salida concurrente #" + idx, null, null
                        ), headersAdmin),
                        String.class
                );
                return HttpStatus.valueOf(r.getStatusCode().value());
            };
            resultados.add(pool.submit(tarea));
        }

        listos.await();
        disparo.countDown();

        int exitosos = 0;
        int rechazados = 0;
        for (Future<HttpStatus> f : resultados) {
            HttpStatus st = f.get();
            if (st == HttpStatus.CREATED) {
                exitosos++;
            } else if (st == HttpStatus.CONFLICT) {
                rechazados++;
            }
        }
        pool.shutdown();

        assertThat(exitosos).isEqualTo(5);
        assertThat(rechazados).isEqualTo(5);

        // 7. Conteo fisico en Sucursal Norte (sistema=5, contado=7 -> ajuste +2 al aprobar)
        ResponseEntity<ConteoFisicoResponse> respConteo = restTemplate.exchange(
                "/api/v1/inventario/conteos",
                HttpMethod.POST,
                new HttpEntity<>(new ConteoFisicoRequest(
                        ubicDestino.almacenId(),
                        "Conteo trimestral norte",
                        List.of(new ConteoLineaInput(varianteId, ubicDestino.id(), null, new BigDecimal("7.0000")))
                ), headersAdmin),
                ConteoFisicoResponse.class
        );
        assertThat(respConteo.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(respConteo.getBody().codigoDocumento()).startsWith("CNT01-");

        ResponseEntity<ConteoFisicoResponse> respAprob = restTemplate.exchange(
                "/api/v1/inventario/conteos/" + respConteo.getBody().id() + "/aprobar",
                HttpMethod.POST,
                new HttpEntity<>(headersAdmin),
                ConteoFisicoResponse.class
        );
        assertThat(respAprob.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respAprob.getBody().estado()).isEqualTo(EstadoConteoFisico.APROBADO);

        // 8. Conciliacion exacta: suma algebraica de movimientos == existencia fisica total (7.0000)
        ResponseEntity<ConciliacionKardexResponse> respConc = restTemplate.exchange(
                "/api/v1/inventario/conciliacion/" + varianteId,
                HttpMethod.GET,
                new HttpEntity<>(headersAdmin),
                ConciliacionKardexResponse.class
        );
        assertThat(respConc.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respConc.getBody().conciliado()).isTrue();
        assertThat(respConc.getBody().existenciaFisicaTotal()).isEqualByComparingTo("7.0000");
        assertThat(respConc.getBody().sumaMovimientos()).isEqualByComparingTo("7.0000");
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
