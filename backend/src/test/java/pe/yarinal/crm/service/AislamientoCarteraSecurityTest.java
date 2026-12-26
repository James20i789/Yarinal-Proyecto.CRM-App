package pe.yarinal.crm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.AntiguedadSaldosResponse;
import pe.yarinal.crm.dto.pipeline.request.OportunidadRequest;
import pe.yarinal.crm.dto.postventa.PostventaDtos.TicketRequest;
import pe.yarinal.crm.dto.tarea.request.TareaRequest;
import pe.yarinal.crm.dto.venta.VentaDtos.CotizacionRequest;
import pe.yarinal.crm.dto.venta.VentaDtos.LineaVentaInput;
import pe.yarinal.crm.dto.venta.VentaDtos.PedidoRequest;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.entity.facturacion.Factura;
import pe.yarinal.crm.entity.inventario.Almacen;
import pe.yarinal.crm.entity.pipeline.EtapaPipeline;
import pe.yarinal.crm.entity.pipeline.Pipeline;
import pe.yarinal.crm.entity.postventa.Ticket;
import pe.yarinal.crm.entity.venta.Pedido;
import pe.yarinal.crm.repository.admin.EquipoRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.catalogo.ListaPrecioRepository;
import pe.yarinal.crm.repository.catalogo.ProductoVarianteRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.facturacion.FacturaRepository;
import pe.yarinal.crm.repository.facturacion.NotaCreditoRepository;
import pe.yarinal.crm.repository.facturacion.PagoRepository;
import pe.yarinal.crm.repository.inventario.AlmacenRepository;
import pe.yarinal.crm.repository.inventario.ExistenciaRepository;
import pe.yarinal.crm.repository.inventario.MovimientoStockRepository;
import pe.yarinal.crm.repository.inventario.UbicacionRepository;
import pe.yarinal.crm.repository.lead.LeadProspectoRepository;
import pe.yarinal.crm.repository.pipeline.EtapaPipelineRepository;
import pe.yarinal.crm.repository.pipeline.MotivoCierreRepository;
import pe.yarinal.crm.repository.pipeline.OportunidadEtapaHistorialRepository;
import pe.yarinal.crm.repository.pipeline.OportunidadRepository;
import pe.yarinal.crm.repository.pipeline.PipelineRepository;
import pe.yarinal.crm.repository.postventa.TicketRepository;
import pe.yarinal.crm.repository.tarea.TareaRepository;
import pe.yarinal.crm.repository.venta.CotizacionRepository;
import pe.yarinal.crm.repository.venta.EntregaVentaRepository;
import pe.yarinal.crm.repository.venta.PedidoRepository;
import pe.yarinal.crm.repository.venta.ReservaStockRepository;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.catalogo.CatalogoService;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.facturacion.FacturacionService;
import pe.yarinal.crm.service.inventario.InventarioService;
import pe.yarinal.crm.service.lead.EstadoHistorialService;
import pe.yarinal.crm.service.pipeline.OportunidadService;
import pe.yarinal.crm.service.pipeline.PipelineService;
import pe.yarinal.crm.service.postventa.PostventaService;
import pe.yarinal.crm.service.tarea.TareaService;
import pe.yarinal.crm.service.venta.VentaService;

/**
 * Pruebas unitarias de regresion de seguridad (SEC-01, SEC-02, SEC-03):
 * verifican aislamiento de cartera para VENDEDOR en Facturacion (M10),
 * Postventa (M11) y asociaciones cruzadas en Oportunidades (M3), Tareas (M4) y Ventas (M9).
 */
@ExtendWith(MockitoExtension.class)
class AislamientoCarteraSecurityTest {

    @Mock private FacturaRepository facturaRepository;
    @Mock private PagoRepository pagoRepository;
    @Mock private NotaCreditoRepository notaCreditoRepository;
    @Mock private PedidoRepository pedidoRepository;
    @Mock private ProductoVarianteRepository varianteRepository;
    @Mock private UbicacionRepository ubicacionRepository;
    @Mock private InventarioService inventarioService;
    @Mock private NumeracionDocumentoService numeracionService;
    @Mock private EstadoHistorialService estadoHistorialService;

    @Mock private TicketRepository ticketRepository;
    @Mock private ContactoRepository contactoRepository;
    @Mock private EmpresaRepository empresaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private LineaTiempoCrmService lineaTiempoService;

    @Mock private OportunidadRepository oportunidadRepository;
    @Mock private PipelineRepository pipelineRepository;
    @Mock private EtapaPipelineRepository etapaRepository;
    @Mock private MotivoCierreRepository motivoCierreRepository;
    @Mock private OportunidadEtapaHistorialRepository etapaHistorialRepository;
    @Mock private EquipoRepository equipoRepository;
    @Mock private PipelineService pipelineService;
    @Mock private LeadProspectoRepository leadRepository;

    @Mock private TareaRepository tareaRepository;

    @Mock private CotizacionRepository cotizacionRepository;
    @Mock private EntregaVentaRepository entregaRepository;
    @Mock private ReservaStockRepository reservaRepository;
    @Mock private ListaPrecioRepository listaPrecioRepository;
    @Mock private AlmacenRepository almacenRepository;
    @Mock private ExistenciaRepository existenciaRepository;
    @Mock private MovimientoStockRepository movimientoRepository;
    @Mock private CatalogoService catalogoService;

    @AfterEach
    void limpiarContextoSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void sec01_vendedorBNoPuedeLeerFacturaPagosNiAntiguedadDeVendedorA() {
        autenticarComoVendedor(20L, "vendedor_b");

        FacturacionService service = new FacturacionService(
                facturaRepository, pagoRepository, notaCreditoRepository, pedidoRepository,
                varianteRepository, ubicacionRepository, inventarioService, numeracionService,
                estadoHistorialService
        );

        Usuario vendA = usuario(10L, "vendedor_a");
        Usuario vendB = usuario(20L, "vendedor_b");

        Factura facA = facturaDe(100L, "B001-000100", vendA, new BigDecimal("500.00"));
        Factura facB = facturaDe(101L, "B001-000101", vendB, new BigDecimal("250.00"));

        when(facturaRepository.findDetalleById(100L)).thenReturn(Optional.of(facA));
        when(facturaRepository.findAllByOrderByFechaCreacionDescIdDesc()).thenReturn(List.of(facA, facB));
        when(facturaRepository.findByEstadoInAndSaldoGreaterThanOrderByFechaVencimientoAsc(any(), eq(BigDecimal.ZERO)))
                .thenReturn(List.of(facA, facB));

        assertThatThrownBy(() -> service.obtenerFactura(100L))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.listarPagosFactura(100L))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.listarNotasCreditoFactura(100L))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(service.listarFacturas())
                .extracting(f -> f.id())
                .containsExactly(101L);

        AntiguedadSaldosResponse aging = service.obtenerAntiguedadSaldos(LocalDate.of(2026, 6, 30));
        assertThat(aging.items()).extracting(i -> i.facturaId()).containsExactly(101L);
        assertThat(aging.totalPorCobrar()).isEqualByComparingTo("250.00");
    }

    @Test
    void sec03_vendedorBNoPuedeLeerNiAbrirTicketSobreCarteraDeVendedorA() {
        autenticarComoVendedor(20L, "vendedor_b");

        PostventaService service = new PostventaService(
                ticketRepository, contactoRepository, empresaRepository, pedidoRepository,
                usuarioRepository, numeracionService, estadoHistorialService, lineaTiempoService,
                Clock.systemUTC()
        );

        Usuario vendA = usuario(10L, "vendedor_a");
        Usuario vendB = usuario(20L, "vendedor_b");

        Contacto contactoA = contactoDe(300L, vendA);
        Contacto contactoB = contactoDe(301L, vendB);

        Ticket tktA = ticketDe(500L, "TKT01-000500", contactoA);
        Ticket tktB = ticketDe(501L, "TKT01-000501", contactoB);

        when(ticketRepository.findDetalleById(500L)).thenReturn(Optional.of(tktA));
        when(ticketRepository.findAllByOrderByFechaCreacionDescIdDesc()).thenReturn(List.of(tktA, tktB));
        when(contactoRepository.findById(300L)).thenReturn(Optional.of(contactoA));
        when(numeracionService.siguienteNumero(TipoDocumentoSerie.TKT, "TKT01"))
                .thenReturn(new NumeracionDocumentoService.NumeroEmitido("TKT01", 900, "TKT01-000900"));

        assertThatThrownBy(() -> service.obtenerTicket(500L))
                .isInstanceOf(AccessDeniedException.class);

        assertThat(service.listarTickets(null))
                .extracting(t -> t.id())
                .containsExactly(501L);

        assertThatThrownBy(() -> service.crearTicket(new TicketRequest(
                "Intento ticket ajeno", "No autorizado", "SOPORTE", PrioridadTicket.ALTA,
                300L, null, null, null
        ))).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void sec02_vendedorBNoPuedeAsociarEntidadesDeVendedorAEnOportunidadTareaOVentas() {
        autenticarComoVendedor(20L, "vendedor_b");

        Usuario vendA = usuario(10L, "vendedor_a");
        Contacto contactoA = contactoDe(300L, vendA);

        // 1. OportunidadService rechaza contacto de Vendedor A
        OportunidadService opService = new OportunidadService(
                oportunidadRepository, pipelineRepository, etapaRepository, motivoCierreRepository,
                etapaHistorialRepository, contactoRepository, empresaRepository, leadRepository,
                usuarioRepository, equipoRepository, pipelineService, estadoHistorialService,
                lineaTiempoService
        );
        Pipeline pipe = new Pipeline();
        pipe.setId(1L);
        EtapaPipeline etapa = new EtapaPipeline();
        etapa.setId(1L);
        etapa.setPipeline(pipe);
        etapa.setTipo(TipoEtapaPipeline.ABIERTA);
        etapa.setProbabilidad(new BigDecimal("20.00"));

        when(pipelineRepository.findById(1L)).thenReturn(Optional.of(pipe));
        when(etapaRepository.findById(1L)).thenReturn(Optional.of(etapa));
        when(contactoRepository.findById(300L)).thenReturn(Optional.of(contactoA));

        assertThatThrownBy(() -> opService.crearOportunidad(new OportunidadRequest(
                "Op cruzada", 1L, 1L, 300L, null, null, new BigDecimal("1000.00"),
                "PEN", null, LocalDate.now().plusDays(5), null, null, null
        ))).isInstanceOf(AccessDeniedException.class);

        // 2. TareaService rechaza asignar responsableId = Vendedor A y asociar contacto de Vendedor A
        TareaService tareaService = new TareaService(
                tareaRepository, usuarioRepository, contactoRepository, empresaRepository,
                leadRepository, oportunidadRepository, lineaTiempoService
        );
        assertThatThrownBy(() -> tareaService.crearTarea(new TareaRequest(
                "Asignar a ajeno", null, TipoTarea.LLAMADA, PrioridadTarea.ALTA,
                Instant.now().plusSeconds(3600), null, null, null, null, null, null, 10L
        ))).isInstanceOf(AccessDeniedException.class);

        Usuario vendB = usuario(20L, "vendedor_b");
        when(usuarioRepository.findById(20L)).thenReturn(Optional.of(vendB));
        assertThatThrownBy(() -> tareaService.crearTarea(new TareaRequest(
                "Asociar contacto ajeno", null, TipoTarea.LLAMADA, PrioridadTarea.ALTA,
                Instant.now().plusSeconds(3600), null, EntidadActividad.CONTACTO, 300L,
                null, null, null, 20L
        ))).isInstanceOf(AccessDeniedException.class);

        // 3. VentaService rechaza contacto de Vendedor A al crear cotizacion o pedido
        VentaService ventaService = new VentaService(
                cotizacionRepository, pedidoRepository, reservaRepository, entregaRepository,
                contactoRepository, empresaRepository, oportunidadRepository, listaPrecioRepository,
                almacenRepository, varianteRepository, existenciaRepository, movimientoRepository,
                usuarioRepository, catalogoService, numeracionService, estadoHistorialService
        );
        when(numeracionService.siguienteNumero(TipoDocumentoSerie.COT, "COT01"))
                .thenReturn(new NumeracionDocumentoService.NumeroEmitido("COT01", 1, "COT01-000001"));
        assertThatThrownBy(() -> ventaService.crearCotizacion(new CotizacionRequest(
                300L, null, null, null, "PEN", LocalDate.now().plusDays(10),
                BigDecimal.ZERO, null, List.of(new LineaVentaInput(1L, BigDecimal.ONE, null, BigDecimal.ZERO))
        ))).isInstanceOf(AccessDeniedException.class);

        Almacen alm = new Almacen();
        alm.setId(1L);
        when(almacenRepository.findById(1L)).thenReturn(Optional.of(alm));
        when(numeracionService.siguienteNumero(TipoDocumentoSerie.PED, "PED01"))
                .thenReturn(new NumeracionDocumentoService.NumeroEmitido("PED01", 1, "PED01-000001"));
        assertThatThrownBy(() -> ventaService.crearPedidoDirecto(new PedidoRequest(
                300L, null, 1L, null, "PEN", BigDecimal.ZERO, null,
                List.of(new LineaVentaInput(1L, BigDecimal.ONE, null, BigDecimal.ZERO))
        ))).isInstanceOf(AccessDeniedException.class);
    }

    private void autenticarComoVendedor(Long id, String username) {
        UsuarioPrincipal principal = new UsuarioPrincipal(
                id, username, Set.of("VENDEDOR"),
                Set.of("CRM:LEER", "PIPELINE:CREAR", "ACTIVIDAD:CREAR", "VENTA:CREAR",
                        "FACTURACION:LEER", "POSTVENTA:LEER", "POSTVENTA:CREAR")
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of())
        );
    }

    private Usuario usuario(Long id, String username) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setUsername(username);
        u.setNombreCompleto(username);
        return u;
    }

    private Contacto contactoDe(Long id, Usuario propietario) {
        Contacto c = new Contacto();
        c.setId(id);
        c.setNombres("Cliente");
        c.setApellidos("Privado");
        c.setPropietario(propietario);
        return c;
    }

    private Factura facturaDe(Long id, String codigo, Usuario propietario, BigDecimal saldo) {
        Pedido p = new Pedido();
        p.setId(id);
        p.setCodigoDocumento("PED01-" + id);
        p.setPropietario(propietario);
        Empresa emp = new Empresa();
        emp.setId(id);
        emp.setRazonSocial("Empresa " + id);

        Factura f = new Factura();
        f.setId(id);
        f.setCodigoDocumento(codigo);
        f.setPedido(p);
        f.setEmpresa(emp);
        f.setEstado(EstadoFactura.EMITIDA);
        f.setMoneda("PEN");
        f.setFechaEmision(LocalDate.of(2026, 6, 1));
        f.setFechaVencimiento(LocalDate.of(2026, 6, 20));
        f.setSubtotal(saldo);
        f.setImpuestoTotal(BigDecimal.ZERO);
        f.setTotal(saldo);
        f.setSaldo(saldo);
        return f;
    }

    private Ticket ticketDe(Long id, String codigo, Contacto contacto) {
        Ticket t = new Ticket();
        t.setId(id);
        t.setCodigoDocumento(codigo);
        t.setAsunto("Asunto " + id);
        t.setCategoria("SOPORTE");
        t.setPrioridad(PrioridadTicket.ALTA);
        t.setEstado(EstadoTicket.ABIERTO);
        t.setContacto(contacto);
        t.setLimiteRespuesta(Instant.now().plusSeconds(3600));
        t.setLimiteResolucion(Instant.now().plusSeconds(7200));
        t.setSlaPausaSegundos(0L);
        return t;
    }
}
