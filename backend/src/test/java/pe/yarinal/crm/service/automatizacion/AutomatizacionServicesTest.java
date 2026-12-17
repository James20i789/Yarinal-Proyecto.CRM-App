package pe.yarinal.crm.service.automatizacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.yarinal.crm.dto.automatizacion.AutomatizacionDtos.EnvioCorreoLogResponse;
import pe.yarinal.crm.dto.automatizacion.AutomatizacionDtos.ResumenCicloAutomatizacionResponse;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.automatizacion.EnvioCorreoLog;
import pe.yarinal.crm.entity.automatizacion.PlantillaCorreo;
import pe.yarinal.crm.entity.automatizacion.ReglaAutomatizacion;
import pe.yarinal.crm.entity.automatizacion.ReglaEjecucion;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.entity.lead.LeadProspecto;
import pe.yarinal.crm.entity.pipeline.Oportunidad;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.automatizacion.EnvioCorreoLogRepository;
import pe.yarinal.crm.repository.automatizacion.PlantillaCorreoRepository;
import pe.yarinal.crm.repository.automatizacion.ReglaAutomatizacionRepository;
import pe.yarinal.crm.repository.automatizacion.ReglaEjecucionRepository;
import pe.yarinal.crm.repository.facturacion.FacturaRepository;
import pe.yarinal.crm.repository.lead.LeadProspectoRepository;
import pe.yarinal.crm.repository.pipeline.OportunidadRepository;
import pe.yarinal.crm.repository.tarea.TareaRepository;
import pe.yarinal.crm.service.inventario.InventarioService;
import pe.yarinal.crm.service.lead.EstadoHistorialService;

@ExtendWith(MockitoExtension.class)
class AutomatizacionServicesTest {

    @Mock private PlantillaCorreoRepository plantillaRepository;
    @Mock private ReglaAutomatizacionRepository reglaRepository;
    @Mock private ReglaEjecucionRepository ejecucionRepository;
    @Mock private EnvioCorreoLogRepository correoLogRepository;
    @Mock private LeadProspectoRepository leadRepository;
    @Mock private OportunidadRepository oportunidadRepository;
    @Mock private FacturaRepository facturaRepository;
    @Mock private TareaRepository tareaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private InventarioService inventarioService;
    @Mock private EstadoHistorialService estadoHistorialService;

    private AutomatizacionService automatizacionService;

    @BeforeEach
    void setUp() {
        Clock relojFijo = Clock.fixed(Instant.parse("2026-08-15T12:00:00Z"), ZoneOffset.UTC);
        automatizacionService = new AutomatizacionService(
                plantillaRepository,
                reglaRepository,
                ejecucionRepository,
                correoLogRepository,
                leadRepository,
                oportunidadRepository,
                facturaRepository,
                tareaRepository,
                usuarioRepository,
                inventarioService,
                estadoHistorialService,
                relojFijo,
                false,
                "localhost",
                25,
                "notificaciones@yarinal.pe"
        );
    }

    @Test
    void renderizaVariablesDePlantillaRegistraCorreoLocalYRechazaEnvioMasivo() {
        PlantillaCorreo plantilla = new PlantillaCorreo();
        plantilla.setId(1L);
        plantilla.setCodigo("PLT_BIENVENIDA");
        plantilla.setAsunto("Bienvenido {{nombre}}");
        plantilla.setCuerpo("Hola {{nombre}}, recibimos tu solicitud por {{fuente}}.");

        assertThat(AutomatizacionService.renderizarPlantilla(
                plantilla.getCuerpo(),
                Map.of("nombre", "Carlos", "fuente", "WEB")
        )).isEqualTo("Hola Carlos, recibimos tu solicitud por WEB.");

        assertThatThrownBy(() -> automatizacionService.registrarYEnviarCorreoIndividual(
                null,
                plantilla,
                "uno@cliente.pe, dos@cliente.pe",
                Map.of("nombre", "Carlos"),
                Instant.now()
        )).isInstanceOf(SolicitudInvalidaException.class)
          .hasMessageContaining("envio masivo");

        when(correoLogRepository.save(any(EnvioCorreoLog.class))).thenAnswer(inv -> {
            EnvioCorreoLog log = inv.getArgument(0);
            log.setId(10L);
            return log;
        });

        EnvioCorreoLogResponse res = automatizacionService.registrarYEnviarCorreoIndividual(
                null,
                plantilla,
                "carlos@cliente.pe",
                Map.of("nombre", "Carlos", "fuente", "WEB"),
                Instant.parse("2026-08-15T12:00:00Z")
        );
        assertThat(res.estadoEnvio()).isEqualTo(EstadoEnvioCorreo.REGISTRADO_LOCAL);
        assertThat(res.asuntoRenderizado()).isEqualTo("Bienvenido Carlos");
        assertThat(res.cuerpoRenderizado()).isEqualTo("Hola Carlos, recibimos tu solicitud por WEB.");
    }

    @Test
    void ejecutaCicloProgramadoIdempotenteSinDuplicarTareasNiRegistrosAlRedisparar() {
        Usuario vendedor = new Usuario();
        vendedor.setId(2L);
        vendedor.setUsername("vendedor");
        vendedor.setEmail("vendedor@yarinal.pe");
        vendedor.setActivo(true);

        PlantillaCorreo plt = new PlantillaCorreo();
        plt.setId(1L);
        plt.setCodigo("PLT_ALERTA");
        plt.setAsunto("Alerta {{nombre}}");
        plt.setCuerpo("Seguimiento requerido para {{nombre}}");

        ReglaAutomatizacion regLead = new ReglaAutomatizacion();
        regLead.setId(10L);
        regLead.setCodigo("REG_LEAD_NUEVO");
        regLead.setNombre("Asignar lead nuevo");
        regLead.setDisparador(DisparadorAutomatizacion.LEAD_NUEVO);
        regLead.setCondiciones(Map.of("scoreMinimo", 0));
        regLead.setAcciones(Map.of("asignarUsername", "vendedor", "crearTarea", true, "enviarCorreo", true));
        regLead.setPlantilla(plt);
        regLead.setActivo(true);

        ReglaAutomatizacion regOport = new ReglaAutomatizacion();
        regOport.setId(20L);
        regOport.setCodigo("REG_OPORT_INACTIVA");
        regOport.setNombre("Oportunidad sin actividad 7d");
        regOport.setDisparador(DisparadorAutomatizacion.OPORTUNIDAD_INACTIVA);
        regOport.setCondiciones(Map.of("diasInactividad", 7));
        regOport.setAcciones(Map.of("crearTarea", true, "enviarCorreo", true));
        regOport.setPlantilla(plt);
        regOport.setActivo(true);

        LeadProspecto lead = new LeadProspecto();
        lead.setId(101L);
        lead.setNombres("Elena");
        lead.setApellidos("Rojas");
        lead.setEmail("elena@empresa.pe");
        lead.setEstado(EstadoLead.NUEVO);
        lead.setFuente(FuenteLead.WEB);

        Oportunidad opInactiva = new Oportunidad();
        opInactiva.setId(202L);
        opInactiva.setNombre("Renovacion Licencias");
        opInactiva.setEstado(EstadoOportunidad.ABIERTA);
        opInactiva.setMonto(new BigDecimal("15000.00"));
        opInactiva.setMoneda("PEN");
        opInactiva.setPropietario(vendedor);
        opInactiva.setUltimaActividadEn(Instant.parse("2026-08-15T12:00:00Z").minus(Duration.ofDays(9)));

        Set<String> clavesRegistradas = new HashSet<>();

        when(reglaRepository.findByActivoTrueOrderByIdAsc()).thenReturn(List.of(regLead, regOport));
        when(leadRepository.findByArchivadoFalseAndFusionadoEnIsNull()).thenReturn(List.of(lead));
        when(oportunidadRepository.findAll()).thenReturn(List.of(opInactiva));
        when(oportunidadRepository.findDetalleById(202L)).thenReturn(Optional.of(opInactiva));
        when(usuarioRepository.findConRolesYPermisosByUsernameIgnoreCase("vendedor")).thenReturn(Optional.of(vendedor));

        when(ejecucionRepository.existsByClaveIdemp(any())).thenAnswer(inv -> clavesRegistradas.contains(inv.getArgument(0)));
        when(ejecucionRepository.save(any(ReglaEjecucion.class))).thenAnswer(inv -> {
            ReglaEjecucion ej = inv.getArgument(0);
            clavesRegistradas.add(ej.getClaveIdemp());
            ej.setId((long) clavesRegistradas.size());
            return ej;
        });
        when(correoLogRepository.save(any(EnvioCorreoLog.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. Primera corrida ejecuta ambas reglas
        ResumenCicloAutomatizacionResponse corrida1 = automatizacionService.ejecutarCicloProgramado();
        assertThat(corrida1.reglasEvaluadas()).isEqualTo(2);
        assertThat(corrida1.nuevasEjecuciones()).isEqualTo(2);
        assertThat(corrida1.ejecucionesOmitidasPorIdempotencia()).isZero();
        assertThat(corrida1.tareasGeneradas()).isEqualTo(2);
        assertThat(corrida1.correosRegistrados()).isEqualTo(2);

        // 2. Segunda corrida inmediata produce CERO ejecuciones duplicadas
        ResumenCicloAutomatizacionResponse corrida2 = automatizacionService.ejecutarCicloProgramado();
        assertThat(corrida2.nuevasEjecuciones()).isZero();
        assertThat(corrida2.ejecucionesOmitidasPorIdempotencia()).isEqualTo(2);
        assertThat(corrida2.tareasGeneradas()).isZero();
        assertThat(corrida2.correosRegistrados()).isZero();

        verify(tareaRepository, times(2)).save(any());
        verify(ejecucionRepository, times(2)).save(any());
    }
}
