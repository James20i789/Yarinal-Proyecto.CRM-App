package pe.yarinal.crm.service.facturacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.*;
import pe.yarinal.crm.dto.postventa.PostventaDtos.*;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.entity.facturacion.Factura;
import pe.yarinal.crm.entity.facturacion.Pago;
import pe.yarinal.crm.entity.postventa.Ticket;
import pe.yarinal.crm.entity.venta.Pedido;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.catalogo.ProductoVarianteRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.facturacion.FacturaRepository;
import pe.yarinal.crm.repository.facturacion.NotaCreditoRepository;
import pe.yarinal.crm.repository.facturacion.PagoRepository;
import pe.yarinal.crm.repository.inventario.UbicacionRepository;
import pe.yarinal.crm.repository.postventa.TicketRepository;
import pe.yarinal.crm.repository.venta.PedidoRepository;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.inventario.InventarioService;
import pe.yarinal.crm.service.lead.EstadoHistorialService;
import pe.yarinal.crm.service.postventa.PostventaService;

@ExtendWith(MockitoExtension.class)
class FacturacionPostventaServicesTest {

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

    private FacturacionService facturacionService;
    private MutableClock reloj;
    private PostventaService postventaService;

    @BeforeEach
    void setUp() {
        facturacionService = new FacturacionService(
                facturaRepository,
                pagoRepository,
                notaCreditoRepository,
                pedidoRepository,
                varianteRepository,
                ubicacionRepository,
                inventarioService,
                numeracionService,
                estadoHistorialService
        );
        reloj = new MutableClock(Instant.parse("2026-06-01T10:00:00Z"));
        postventaService = new PostventaService(
                ticketRepository,
                contactoRepository,
                empresaRepository,
                pedidoRepository,
                usuarioRepository,
                numeracionService,
                estadoHistorialService,
                lineaTiempoService,
                reloj
        );
    }

    @Test
    void calculaVueltoExactoEnBigDecimalParaPagoMixtoYRechazaSobrepagoElectronico() {
        Pedido ped = new Pedido();
        ped.setId(10L);
        ped.setCodigoDocumento("PED01-000010");

        Factura factura = new Factura();
        factura.setId(50L);
        factura.setCodigoDocumento("B001-000050");
        factura.setPedido(ped);
        factura.setEstado(EstadoFactura.EMITIDA);
        factura.setMoneda("PEN");
        factura.setTotal(new BigDecimal("318.60"));
        factura.setSaldo(new BigDecimal("318.60"));

        when(facturaRepository.bloquearPorId(50L)).thenReturn(Optional.of(factura));

        // 1. Rechaza sobrepago puramente electronico sin efectivo para cubrir vuelto
        RegistrarPagoRequest sobrepagoElectronico = new RegistrarPagoRequest(
                null,
                "Transferencia excedente invalida",
                List.of(new PagoDetalleInput(MetodoPago.TRANSFERENCIA, new BigDecimal("400.00"), "OP-9981"))
        );
        assertThatThrownBy(() -> facturacionService.registrarPago(50L, sobrepagoElectronico))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("medios de pago electronicos");

        // 2. Acepta pago mixto TARJETA (200.00) + EFECTIVO (150.00) = 350.00 sobre saldo 318.60 -> vuelto exacto 31.40
        when(numeracionService.siguienteNumero(TipoDocumentoSerie.PAG, "PAG01"))
                .thenReturn(new NumeracionDocumentoService.NumeroEmitido("PAG01", 1, "PAG01-000001"));
        when(pagoRepository.save(any(Pago.class))).thenAnswer(inv -> {
            Pago p = inv.getArgument(0);
            p.setId(77L);
            return p;
        });

        PagoResponse pago = facturacionService.registrarPago(50L, new RegistrarPagoRequest(
                null,
                "Cobro mixto mostrador",
                List.of(
                        new PagoDetalleInput(MetodoPago.TARJETA, new BigDecimal("200.00"), "POS-4421"),
                        new PagoDetalleInput(MetodoPago.EFECTIVO, new BigDecimal("150.00"), null)
                )
        ));

        assertThat(pago.montoRecibido()).isEqualByComparingTo("350.00");
        assertThat(pago.montoAplicado()).isEqualByComparingTo("318.60");
        assertThat(pago.vuelto()).isEqualByComparingTo("31.40");
        assertThat(pago.saldoRestanteFactura()).isEqualByComparingTo("0.00");
        assertThat(pago.estadoFacturaActualizado()).isEqualTo(EstadoFactura.PAGADA);
        assertThat(pago.detalles()).hasSize(2);
    }

    @Test
    void clasificaAntiguedadSaldosEnCuatroTramosExactos() {
        LocalDate corte = LocalDate.of(2026, 6, 30);
        Empresa emp = new Empresa();
        emp.setId(1L);
        emp.setRazonSocial("Minera Andina S.A.C.");

        Factura f1 = crearFacturaConSaldo(1L, "B001-000001", emp, corte.minusDays(12), new BigDecimal("150.25"));
        Factura f2 = crearFacturaConSaldo(2L, "B001-000002", emp, corte.minusDays(45), new BigDecimal("320.50"));
        Factura f3 = crearFacturaConSaldo(3L, "B001-000003", emp, corte.minusDays(78), new BigDecimal("510.00"));
        Factura f4 = crearFacturaConSaldo(4L, "B001-000004", emp, corte.minusDays(120), new BigDecimal("980.75"));

        when(facturaRepository.findByEstadoInAndSaldoGreaterThanOrderByFechaVencimientoAsc(any(), eq(BigDecimal.ZERO)))
                .thenReturn(List.of(f4, f3, f2, f1));

        AntiguedadSaldosResponse res = facturacionService.obtenerAntiguedadSaldos(corte);

        assertThat(res.tramo0a30()).isEqualByComparingTo("150.25");
        assertThat(res.tramo31a60()).isEqualByComparingTo("320.50");
        assertThat(res.tramo61a90()).isEqualByComparingTo("510.00");
        assertThat(res.tramoMas90()).isEqualByComparingTo("980.75");
        assertThat(res.totalPorCobrar()).isEqualByComparingTo("1961.50");
        assertThat(res.items()).hasSize(4);
    }

    @Test
    void pausaYReanudaSlaDeTicketDesplazandoLimiteResolucionExactamenteYRegistraTimeline() {
        Contacto contacto = new Contacto();
        contacto.setId(5L);
        contacto.setNombres("Lucia");
        contacto.setApellidos("Paredes");

        Ticket almacenado = new Ticket();
        when(contactoRepository.findById(5L)).thenReturn(Optional.of(contacto));
        when(numeracionService.siguienteNumero(TipoDocumentoSerie.TKT, "TKT01"))
                .thenReturn(new NumeracionDocumentoService.NumeroEmitido("TKT01", 101, "TKT01-000101"));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(99L);
            copiarTicket(t, almacenado);
            return t;
        });
        when(ticketRepository.findDetalleById(99L)).thenReturn(Optional.of(almacenado));

        // 1. Crear ticket CRITICO en T0 = 10:00:00Z -> respuesta 11:00:00Z, resolucion 14:00:00Z
        TicketResponse creado = postventaService.crearTicket(new TicketRequest(
                "Caida de enlace troncal",
                "Sin conectividad en sede sur",
                "INCIDENCIA_RED",
                PrioridadTicket.CRITICA,
                5L,
                null,
                null,
                null
        ));

        assertThat(creado.limiteRespuesta()).isEqualTo(Instant.parse("2026-06-01T11:00:00Z"));
        assertThat(creado.limiteResolucion()).isEqualTo(Instant.parse("2026-06-01T14:00:00Z"));
        verify(lineaTiempoService).registrarEvento(
                eq(TipoActividad.SISTEMA), eq(EntidadActividad.TICKET), eq(99L), eq(5L), eq(null), any(), any(), any()
        );

        // 2. T0 + 15m -> EN_PROCESO (registra primera respuesta)
        reloj.avanzar(Duration.ofMinutes(15));
        TicketResponse enProceso = postventaService.cambiarEstado(99L, new CambioEstadoTicketRequest(
                EstadoTicket.EN_PROCESO, "Ingeniero asignado revisando logs"
        ));
        assertThat(enProceso.primeraRespuestaEn()).isEqualTo(Instant.parse("2026-06-01T10:15:00Z"));
        assertThat(enProceso.slaRespuestaVencido()).isFalse();

        // 3. T0 + 30m -> ESPERANDO_CLIENTE (pausa SLA)
        reloj.avanzar(Duration.ofMinutes(15));
        TicketResponse pausado = postventaService.cambiarEstado(99L, new CambioEstadoTicketRequest(
                EstadoTicket.ESPERANDO_CLIENTE, "Esperando acceso VPN del cliente"
        ));
        assertThat(pausado.slaPausado()).isTrue();
        assertThat(pausado.slaPausadoDesde()).isEqualTo(Instant.parse("2026-06-01T10:30:00Z"));

        // 4. Transcurren 2 horas (7200s) en pausa -> vuelve a EN_PROCESO -> limiteResolucion pasa de 14:00 a 16:00!
        reloj.avanzar(Duration.ofHours(2));
        TicketResponse reanudado = postventaService.cambiarEstado(99L, new CambioEstadoTicketRequest(
                EstadoTicket.EN_PROCESO, "Cliente habilito acceso VPN"
        ));
        assertThat(reanudado.slaPausado()).isFalse();
        assertThat(reanudado.slaPausaSegundos()).isEqualTo(7200L);
        assertThat(reanudado.limiteResolucion()).isEqualTo(Instant.parse("2026-06-01T16:00:00Z"));

        // 5. Rechaza salto directo EN_PROCESO -> CERRADO sin pasar por RESUELTO
        assertThatThrownBy(() -> postventaService.cambiarEstado(99L, new CambioEstadoTicketRequest(
                EstadoTicket.CERRADO, "Cierre invalido"
        ))).isInstanceOf(ConflictoNegocioException.class);
    }

    private Factura crearFacturaConSaldo(Long id, String cod, Empresa emp, LocalDate vencimiento, BigDecimal saldo) {
        Pedido p = new Pedido();
        p.setId(id);
        p.setCodigoDocumento("PED01-00000" + id);
        Factura f = new Factura();
        f.setId(id);
        f.setCodigoDocumento(cod);
        f.setPedido(p);
        f.setEmpresa(emp);
        f.setEstado(EstadoFactura.VENCIDA);
        f.setMoneda("PEN");
        f.setFechaEmision(vencimiento.minusDays(30));
        f.setFechaVencimiento(vencimiento);
        f.setTotal(saldo);
        f.setSaldo(saldo);
        return f;
    }

    private void copiarTicket(Ticket origen, Ticket destino) {
        destino.setId(origen.getId());
        destino.setSerie(origen.getSerie());
        destino.setNumero(origen.getNumero());
        destino.setCodigoDocumento(origen.getCodigoDocumento());
        destino.setAsunto(origen.getAsunto());
        destino.setDescripcion(origen.getDescripcion());
        destino.setCategoria(origen.getCategoria());
        destino.setPrioridad(origen.getPrioridad());
        destino.setEstado(origen.getEstado());
        destino.setContacto(origen.getContacto());
        destino.setEmpresa(origen.getEmpresa());
        destino.setPedido(origen.getPedido());
        destino.setResponsable(origen.getResponsable());
        destino.setLimiteRespuesta(origen.getLimiteRespuesta());
        destino.setLimiteResolucion(origen.getLimiteResolucion());
        destino.setPrimeraRespuestaEn(origen.getPrimeraRespuestaEn());
        destino.setResueltoEn(origen.getResueltoEn());
        destino.setCerradoEn(origen.getCerradoEn());
        destino.setSlaPausadoDesde(origen.getSlaPausadoDesde());
        destino.setSlaPausaSegundos(origen.getSlaPausaSegundos());
        destino.setResolucionDetalle(origen.getResolucionDetalle());
    }

    private static final class MutableClock extends Clock {
        private Instant actual;

        private MutableClock(Instant inicial) {
            this.actual = inicial;
        }

        void avanzar(Duration duracion) {
            this.actual = this.actual.plus(duracion);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return actual;
        }
    }
}
