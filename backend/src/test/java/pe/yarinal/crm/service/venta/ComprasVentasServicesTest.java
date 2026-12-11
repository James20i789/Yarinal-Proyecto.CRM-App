package pe.yarinal.crm.service.venta;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import pe.yarinal.crm.dto.compra.CompraDtos.RecepcionCompraRequest;
import pe.yarinal.crm.dto.compra.CompraDtos.RecepcionLineaInput;
import pe.yarinal.crm.entity.catalogo.Producto;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;
import pe.yarinal.crm.entity.compra.OrdenCompra;
import pe.yarinal.crm.entity.enums.EstadoCotizacion;
import pe.yarinal.crm.entity.enums.EstadoOrdenCompra;
import pe.yarinal.crm.entity.enums.EstadoPedido;
import pe.yarinal.crm.entity.enums.TipoProducto;
import pe.yarinal.crm.entity.inventario.Almacen;
import pe.yarinal.crm.entity.venta.Cotizacion;
import pe.yarinal.crm.entity.venta.Pedido;
import pe.yarinal.crm.entity.venta.PedidoLinea;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.catalogo.ListaPrecioRepository;
import pe.yarinal.crm.repository.catalogo.ProductoVarianteRepository;
import pe.yarinal.crm.repository.compra.OrdenCompraRepository;
import pe.yarinal.crm.repository.compra.ProveedorRepository;
import pe.yarinal.crm.repository.compra.RecepcionCompraRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.inventario.AlmacenRepository;
import pe.yarinal.crm.repository.inventario.ExistenciaRepository;
import pe.yarinal.crm.repository.inventario.MovimientoStockRepository;
import pe.yarinal.crm.repository.inventario.UbicacionRepository;
import pe.yarinal.crm.repository.pipeline.OportunidadRepository;
import pe.yarinal.crm.repository.venta.*;
import pe.yarinal.crm.service.catalogo.CatalogoService;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.compra.CompraService;
import pe.yarinal.crm.service.inventario.InventarioService;
import pe.yarinal.crm.service.lead.EstadoHistorialService;

class ComprasVentasServicesTest {

    @Test
    void recibirMercaderiaSobreOrdenEnBorradorRechazaCon409() {
        OrdenCompraRepository ocRepo = mock(OrdenCompraRepository.class);
        CompraService compraService = new CompraService(
                mock(ProveedorRepository.class), ocRepo, mock(RecepcionCompraRepository.class),
                mock(AlmacenRepository.class), mock(UbicacionRepository.class),
                mock(ProductoVarianteRepository.class), mock(NumeracionDocumentoService.class),
                mock(InventarioService.class), mock(EstadoHistorialService.class)
        );

        OrdenCompra oc = new OrdenCompra();
        oc.setId(1L);
        oc.setEstado(EstadoOrdenCompra.BORRADOR);
        when(ocRepo.findDetalleById(1L)).thenReturn(Optional.of(oc));

        assertThatThrownBy(() -> compraService.recibirMercaderia(1L, new RecepcionCompraRequest(
                1L, null, List.of(new RecepcionLineaInput(1L, BigDecimal.ONE, null))
        ))).isInstanceOf(ConflictoNegocioException.class);
    }

    @Test
    void aceptarCotizacionVencidaYConfirmarPedidoSinStockRechazanCon409() {
        CotizacionRepository cotRepo = mock(CotizacionRepository.class);
        PedidoRepository pedRepo = mock(PedidoRepository.class);
        ProductoVarianteRepository varRepo = mock(ProductoVarianteRepository.class);
        ExistenciaRepository exRepo = mock(ExistenciaRepository.class);

        VentaService ventaService = new VentaService(
                cotRepo, pedRepo, mock(ReservaStockRepository.class), mock(EntregaVentaRepository.class),
                mock(ContactoRepository.class), mock(EmpresaRepository.class), mock(OportunidadRepository.class),
                mock(ListaPrecioRepository.class), mock(AlmacenRepository.class), varRepo, exRepo,
                mock(MovimientoStockRepository.class), mock(UsuarioRepository.class),
                mock(CatalogoService.class), mock(NumeracionDocumentoService.class), mock(EstadoHistorialService.class)
        );

        Cotizacion vencida = new Cotizacion();
        vencida.setId(10L);
        vencida.setEstado(EstadoCotizacion.ENVIADA);
        vencida.setFechaVigencia(LocalDate.now().minusDays(1));
        when(cotRepo.findDetalleById(10L)).thenReturn(Optional.of(vencida));

        assertThatThrownBy(() -> ventaService.cambiarEstadoCotizacion(10L, EstadoCotizacion.ACEPTADA, "Tarde"))
                .isInstanceOf(ConflictoNegocioException.class)
                .hasMessageContaining("vigencia");

        // Pedido sin stock disponible -> 409
        Almacen alm = new Almacen();
        alm.setId(1L);
        alm.setNombre("Almacen Principal");
        Producto p = new Producto();
        p.setTipo(TipoProducto.ALMACENABLE);
        ProductoVariante v = new ProductoVariante();
        v.setId(5L);
        v.setSku("SKU-SIN-STOCK");
        v.setProducto(p);

        Pedido ped = new Pedido();
        ped.setId(20L);
        ped.setAlmacen(alm);
        ped.setEstado(EstadoPedido.BORRADOR);
        PedidoLinea pl = new PedidoLinea();
        pl.setVariante(v);
        pl.setCantidad(new BigDecimal("10.0000"));
        ped.setLineas(List.of(pl));

        when(pedRepo.findDetalleById(20L)).thenReturn(Optional.of(ped));
        when(varRepo.bloquearParaStock(5L)).thenReturn(Optional.of(v));
        when(exRepo.bloquearDisponiblesEnAlmacenOrdenado(5L, 1L)).thenReturn(List.of());

        assertThatThrownBy(() -> ventaService.confirmarPedido(20L))
                .isInstanceOf(ConflictoNegocioException.class)
                .hasMessageContaining("Stock insuficiente");
    }
}
