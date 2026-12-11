package pe.yarinal.crm.service.inventario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.*;
import pe.yarinal.crm.dto.inventario.InventarioDtos.MovimientoStockRequest;
import pe.yarinal.crm.entity.catalogo.ListaPrecio;
import pe.yarinal.crm.entity.catalogo.ListaPrecioItem;
import pe.yarinal.crm.entity.catalogo.Producto;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;
import pe.yarinal.crm.entity.enums.TipoMovimientoStock;
import pe.yarinal.crm.entity.enums.TipoProducto;
import pe.yarinal.crm.entity.inventario.Existencia;
import pe.yarinal.crm.entity.inventario.Ubicacion;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.repository.admin.ImpuestoRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.catalogo.*;
import pe.yarinal.crm.repository.inventario.*;
import pe.yarinal.crm.service.catalogo.CatalogoService;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;

class CatalogoInventarioServicesTest {

    @Test
    void costoPromedioPonderadoCalculaConPrecisionExacta() {
        BigDecimal nuevoCosto = InventarioService.calcularCostoPromedioPonderado(
                new BigDecimal("10.0000"),
                new BigDecimal("100.0000"),
                new BigDecimal("10.0000"),
                new BigDecimal("140.0000")
        );
        assertThat(nuevoCosto).isEqualByComparingTo("120.0000");

        BigDecimal segundoCosto = InventarioService.calcularCostoPromedioPonderado(
                new BigDecimal("20.0000"),
                new BigDecimal("120.0000"),
                new BigDecimal("10.0000"),
                new BigDecimal("150.0000")
        );
        assertThat(segundoCosto).isEqualByComparingTo("130.0000");
    }

    @Test
    void resolverPrecioAplicaDescuentoPorVolumenYValidaSkuDuplicado() {
        ProductoVarianteRepository varRepo = mock(ProductoVarianteRepository.class);
        ListaPrecioRepository lpRepo = mock(ListaPrecioRepository.class);
        ListaPrecioItemRepository lpiRepo = mock(ListaPrecioItemRepository.class);
        ProductoRepository prodRepo = mock(ProductoRepository.class);

        CatalogoService catalogoService = new CatalogoService(
                mock(CategoriaRepository.class),
                prodRepo,
                varRepo,
                mock(ProductoKitComponenteRepository.class),
                lpRepo,
                lpiRepo,
                mock(ImpuestoRepository.class)
        );

        Producto p = new Producto();
        p.setId(1L);
        p.setNombre("Lector 2D");
        ProductoVariante v = new ProductoVariante();
        v.setId(10L);
        v.setProducto(p);
        v.setSku("SKU-LEC-01");
        v.setPrecioVenta(new BigDecimal("200.00"));

        ListaPrecio lp = new ListaPrecio();
        lp.setId(2L);
        lp.setCodigo("LP-MAYORISTA");

        ListaPrecioItem tramo10 = new ListaPrecioItem();
        tramo10.setListaPrecio(lp);
        tramo10.setVariante(v);
        tramo10.setCantidadMinima(new BigDecimal("10.0000"));
        tramo10.setDescuentoPorcentaje(new BigDecimal("15.00"));

        when(varRepo.findDetalleById(10L)).thenReturn(Optional.of(v));
        when(lpRepo.findById(2L)).thenReturn(Optional.of(lp));
        when(lpiRepo.findByListaPrecioIdAndVarianteIdOrderByCantidadMinimaDesc(2L, 10L))
                .thenReturn(List.of(tramo10));

        PrecioResueltoResponse resuelto = catalogoService.resolverPrecio(10L, 2L, new BigDecimal("12"));
        assertThat(resuelto.precioUnitarioFinal()).isEqualByComparingTo("170.00");
        assertThat(resuelto.subtotalFinal()).isEqualByComparingTo("2040.00");

        // SKU duplicado debe lanzar 409 ConflictoNegocioException
        when(prodRepo.findById(1L)).thenReturn(Optional.of(p));
        when(varRepo.existsBySkuIgnoreCase("SKU-LEC-01")).thenReturn(true);
        assertThatThrownBy(() -> catalogoService.agregarVariante(1L, new VarianteRequest(
                "SKU-LEC-01", null, "Dup", null, new BigDecimal("100.00"), BigDecimal.ZERO, false, true
        ))).isInstanceOf(ConflictoNegocioException.class);
    }

    @Test
    void salidaConStockInsuficienteRechazaStockNegativoCon409() {
        ProductoVarianteRepository varRepo = mock(ProductoVarianteRepository.class);
        UbicacionRepository ubicRepo = mock(UbicacionRepository.class);
        ExistenciaRepository exRepo = mock(ExistenciaRepository.class);

        InventarioService invService = new InventarioService(
                mock(AlmacenRepository.class),
                ubicRepo,
                mock(LoteSerieRepository.class),
                exRepo,
                mock(MovimientoStockRepository.class),
                mock(ReglaReabastecimientoRepository.class),
                mock(ConteoFisicoRepository.class),
                varRepo,
                mock(UsuarioRepository.class),
                mock(NumeracionDocumentoService.class)
        );

        Producto p = new Producto();
        p.setId(1L);
        p.setTipo(TipoProducto.ALMACENABLE);
        ProductoVariante v = new ProductoVariante();
        v.setId(10L);
        v.setProducto(p);
        v.setSku("SKU-TEST");

        Ubicacion u = new Ubicacion();
        u.setId(5L);
        u.setCodigo("A1-STOCK");

        Existencia ex = new Existencia();
        ex.setId(1L);
        ex.setVariante(v);
        ex.setUbicacion(u);
        ex.setCantFisica(new BigDecimal("5.0000"));
        ex.setCantReservada(new BigDecimal("2.0000")); // Disponible = 3

        when(varRepo.bloquearParaStock(10L)).thenReturn(Optional.of(v));
        when(ubicRepo.findById(5L)).thenReturn(Optional.of(u));
        when(exRepo.bloquearExistencia(10L, 5L, 0L)).thenReturn(Optional.of(ex));

        // Pedir 4 cuando disponible es 3 (5 fisico - 2 reservado) debe rechazar
        assertThatThrownBy(() -> invService.registrarMovimiento(new MovimientoStockRequest(
                TipoMovimientoStock.SALIDA, 10L, 5L, null, null,
                new BigDecimal("4.0000"), null, "Despacho test", null, null
        ))).isInstanceOf(ConflictoNegocioException.class)
                .hasMessageContaining("Stock insuficiente");
    }
}
