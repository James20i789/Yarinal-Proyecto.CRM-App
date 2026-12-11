package pe.yarinal.crm.service.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.yarinal.crm.dto.pipeline.request.CerrarOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.request.MoverEtapaRequest;
import pe.yarinal.crm.dto.pipeline.request.ReabrirOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.response.OportunidadResponse;
import pe.yarinal.crm.dto.tarea.request.CompletarTareaRequest;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EntidadEstadoHistorial;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;
import pe.yarinal.crm.entity.enums.EstadoTarea;
import pe.yarinal.crm.entity.enums.PrioridadTarea;
import pe.yarinal.crm.entity.enums.TipoActividad;
import pe.yarinal.crm.entity.enums.TipoEtapaPipeline;
import pe.yarinal.crm.entity.enums.TipoMotivoCierre;
import pe.yarinal.crm.entity.enums.TipoTarea;
import pe.yarinal.crm.entity.pipeline.EtapaPipeline;
import pe.yarinal.crm.entity.pipeline.MotivoCierre;
import pe.yarinal.crm.entity.pipeline.Oportunidad;
import pe.yarinal.crm.entity.pipeline.Pipeline;
import pe.yarinal.crm.entity.tarea.Tarea;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.admin.EquipoRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.lead.LeadProspectoRepository;
import pe.yarinal.crm.repository.pipeline.EtapaPipelineRepository;
import pe.yarinal.crm.repository.pipeline.MotivoCierreRepository;
import pe.yarinal.crm.repository.pipeline.OportunidadEtapaHistorialRepository;
import pe.yarinal.crm.repository.pipeline.OportunidadRepository;
import pe.yarinal.crm.repository.pipeline.PipelineRepository;
import pe.yarinal.crm.repository.tarea.TareaRepository;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.lead.EstadoHistorialService;
import pe.yarinal.crm.service.tarea.TareaService;

class PipelineOportunidadServicesTest {

    private OportunidadRepository oportunidadRepository;
    private PipelineRepository pipelineRepository;
    private EtapaPipelineRepository etapaRepository;
    private MotivoCierreRepository motivoCierreRepository;
    private OportunidadEtapaHistorialRepository etapaHistorialRepository;
    private EstadoHistorialService estadoHistorialService;
    private LineaTiempoCrmService lineaTiempoService;
    private OportunidadService oportunidadService;

    private Pipeline pipeline;
    private EtapaPipeline etapaProspeccion;
    private EtapaPipeline etapaPropuesta;
    private EtapaPipeline etapaGanada;

    @BeforeEach
    void setUp() {
        oportunidadRepository = mock(OportunidadRepository.class);
        pipelineRepository = mock(PipelineRepository.class);
        etapaRepository = mock(EtapaPipelineRepository.class);
        motivoCierreRepository = mock(MotivoCierreRepository.class);
        etapaHistorialRepository = mock(OportunidadEtapaHistorialRepository.class);
        estadoHistorialService = mock(EstadoHistorialService.class);
        lineaTiempoService = mock(LineaTiempoCrmService.class);

        PipelineService pipelineService = new PipelineService(pipelineRepository, etapaRepository, motivoCierreRepository);
        oportunidadService = new OportunidadService(
                oportunidadRepository,
                pipelineRepository,
                etapaRepository,
                motivoCierreRepository,
                etapaHistorialRepository,
                mock(ContactoRepository.class),
                mock(EmpresaRepository.class),
                mock(LeadProspectoRepository.class),
                mock(UsuarioRepository.class),
                mock(EquipoRepository.class),
                pipelineService,
                estadoHistorialService,
                lineaTiempoService
        );

        pipeline = new Pipeline();
        pipeline.setId(1L);
        pipeline.setNombre("Pipeline Principal");

        etapaProspeccion = crearEtapa(10L, "Prospeccion", 1, new BigDecimal("10.00"), TipoEtapaPipeline.ABIERTA, List.of());
        etapaPropuesta = crearEtapa(11L, "Propuesta Enviada", 3, new BigDecimal("50.00"), TipoEtapaPipeline.ABIERTA, List.of("monto", "fechaCierreEsp"));
        etapaGanada = crearEtapa(12L, "Cierre Ganado", 5, new BigDecimal("100.00"), TipoEtapaPipeline.GANADA, List.of());
    }

    @Test
    void calcularPonderadoUsaPrecisionBigDecimalExacta() {
        BigDecimal ponderado = OportunidadService.calcularPonderado(new BigDecimal("12345.67"), new BigDecimal("33.33"));
        assertThat(ponderado).isEqualByComparingTo("4114.81");
    }

    @Test
    void moverEtapaValidaCamposObligatoriosYRegistraHistorialCuandoCumple() {
        Oportunidad op = crearOportunidadDemo(100L, etapaProspeccion, new BigDecimal("20000.00"), null);
        when(oportunidadRepository.findDetalleById(100L)).thenReturn(Optional.of(op));
        when(etapaRepository.findById(11L)).thenReturn(Optional.of(etapaPropuesta));

        // Sin fechaCierreEsp debe fallar con 400
        assertThatThrownBy(() -> oportunidadService.moverEtapa(100L, new MoverEtapaRequest(11L, "Avance")))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("fechaCierreEsp");

        // Con fechaCierreEsp valida debe moverse, actualizar probabilidad y registrar historial + timeline
        op.setFechaCierreEsp(LocalDate.now().plusDays(10));
        when(oportunidadRepository.save(any(Oportunidad.class))).thenAnswer(inv -> inv.getArgument(0));

        OportunidadResponse res = oportunidadService.moverEtapa(100L, new MoverEtapaRequest(11L, "Propuesta lista"));
        assertThat(res.etapaId()).isEqualTo(11L);
        assertThat(res.probabilidad()).isEqualByComparingTo("50.00");
        assertThat(res.montoPonderado()).isEqualByComparingTo("10000.00");
        verify(etapaHistorialRepository).save(any());
        verify(lineaTiempoService).registrarEvento(
                eq(TipoActividad.CAMBIO_ETAPA),
                eq(EntidadActividad.OPORTUNIDAD),
                eq(100L),
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void cerrarExigeMotivoObligatorioYReabrirRestauraEstadoAbierto() {
        Oportunidad op = crearOportunidadDemo(101L, etapaPropuesta, new BigDecimal("15000.00"), LocalDate.now().plusDays(5));
        when(oportunidadRepository.findDetalleById(101L)).thenReturn(Optional.of(op));
        when(oportunidadRepository.save(any(Oportunidad.class))).thenAnswer(inv -> inv.getArgument(0));
        when(etapaRepository.findFirstByPipelineIdAndTipoAndActivoTrueOrderByOrdenAsc(1L, TipoEtapaPipeline.GANADA))
                .thenReturn(Optional.of(etapaGanada));

        // Sin motivo debe rechazar
        assertThatThrownBy(() -> oportunidadService.cerrarOportunidad(101L, new CerrarOportunidadRequest(EstadoOportunidad.GANADA, null, "   ")))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("motivo");

        // Con motivo valido cierra como GANADA y probabilidad 100%
        MotivoCierre motivo = new MotivoCierre();
        motivo.setId(5L);
        motivo.setCodigo("GAN_VALOR");
        motivo.setNombre("Propuesta de valor");
        motivo.setTipo(TipoMotivoCierre.GANADA);
        when(motivoCierreRepository.findById(5L)).thenReturn(Optional.of(motivo));

        OportunidadResponse cerrada = oportunidadService.cerrarOportunidad(
                101L,
                new CerrarOportunidadRequest(EstadoOportunidad.GANADA, 5L, "Contrato firmado")
        );
        assertThat(cerrada.estado()).isEqualTo(EstadoOportunidad.GANADA);
        assertThat(cerrada.probabilidad()).isEqualByComparingTo("100.00");
        assertThat(cerrada.etapaId()).isEqualTo(12L);
        verify(estadoHistorialService).registrarTransicion(
                eq(EntidadEstadoHistorial.OPORTUNIDAD),
                eq(101L),
                eq("ABIERTA"),
                eq("GANADA"),
                any()
        );

        // Intentar mover una oportunidad cerrada debe devolver 409 ConflictoNegocioException
        when(etapaRepository.findById(10L)).thenReturn(Optional.of(etapaProspeccion));
        assertThatThrownBy(() -> oportunidadService.moverEtapa(101L, new MoverEtapaRequest(10L, null)))
                .isInstanceOf(ConflictoNegocioException.class);

        // Reabrir devuelve a ABIERTA en etapaProspeccion
        OportunidadResponse reabierta = oportunidadService.reabrirOportunidad(
                101L,
                new ReabrirOportunidadRequest(10L, "Cliente solicita adenda")
        );
        assertThat(reabierta.estado()).isEqualTo(EstadoOportunidad.ABIERTA);
        assertThat(reabierta.etapaId()).isEqualTo(10L);
        assertThat(reabierta.fechaCierreReal()).isNull();
    }

    @Test
    void completarTareaRegistraActividadAutomaticaEnLineaDeTiempo() {
        TareaRepository tareaRepo = mock(TareaRepository.class);
        LineaTiempoCrmService timelineMock = mock(LineaTiempoCrmService.class);
        TareaService tareaService = new TareaService(
                tareaRepo,
                mock(UsuarioRepository.class),
                mock(ContactoRepository.class),
                mock(EmpresaRepository.class),
                mock(LeadProspectoRepository.class),
                oportunidadRepository,
                timelineMock
        );

        Usuario resp = new Usuario();
        resp.setId(3L);
        resp.setNombreCompleto("Diego Quispe");

        Tarea tarea = new Tarea();
        tarea.setId(77L);
        tarea.setTitulo("Llamar para cerrar propuesta");
        tarea.setTipo(TipoTarea.LLAMADA);
        tarea.setPrioridad(PrioridadTarea.ALTA);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setFechaVencimiento(Instant.now().plusSeconds(3600));
        tarea.setEntidadTipo(EntidadActividad.OPORTUNIDAD);
        tarea.setEntidadId(100L);
        tarea.setResponsable(resp);

        when(tareaRepo.findDetalleById(77L)).thenReturn(Optional.of(tarea));
        when(tareaRepo.save(any(Tarea.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = tareaService.completarTarea(77L, new CompletarTareaRequest("Cliente confirmo fecha de firma"));
        assertThat(res.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        assertThat(res.fechaCompletada()).isNotNull();
        verify(timelineMock).registrarEvento(
                eq(TipoActividad.LLAMADA),
                eq(EntidadActividad.OPORTUNIDAD),
                eq(100L),
                any(),
                any(),
                eq("Tarea completada: Llamar para cerrar propuesta"),
                eq("Cliente confirmo fecha de firma"),
                any()
        );
    }

    private EtapaPipeline crearEtapa(
            Long id,
            String nombre,
            int orden,
            BigDecimal prob,
            TipoEtapaPipeline tipo,
            List<String> campos
    ) {
        EtapaPipeline e = new EtapaPipeline();
        e.setId(id);
        e.setPipeline(pipeline);
        e.setNombre(nombre);
        e.setOrden(orden);
        e.setProbabilidad(prob);
        e.setTipo(tipo);
        e.setCamposObligatorios(campos);
        e.setActivo(true);
        return e;
    }

    private Oportunidad crearOportunidadDemo(Long id, EtapaPipeline etapa, BigDecimal monto, LocalDate fechaCierre) {
        Oportunidad op = new Oportunidad();
        op.setId(id);
        op.setNombre("Proyecto ERP AgroAndina");
        op.setPipeline(pipeline);
        op.setEtapa(etapa);
        op.setMonto(monto);
        op.setMoneda("PEN");
        op.setProbabilidad(etapa.getProbabilidad());
        op.setFechaCierreEsp(fechaCierre);
        op.setEstado(EstadoOportunidad.ABIERTA);
        op.setEtapaIngresadaEn(Instant.now().minusSeconds(120));
        return op;
    }
}
