package pe.yarinal.crm.service.lead;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.EquipoMiembro;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.CriterioScoringLead;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;
import pe.yarinal.crm.entity.lead.LeadProspecto;
import pe.yarinal.crm.entity.lead.ReglaScoringLead;
import pe.yarinal.crm.exception.LimiteTasaExcedidoException;
import pe.yarinal.crm.mapper.LeadMapper;
import pe.yarinal.crm.repository.admin.EquipoRepository;
import pe.yarinal.crm.repository.admin.ParametroSistemaRepository;
import pe.yarinal.crm.repository.lead.LeadProspectoRepository;
import pe.yarinal.crm.repository.lead.ReglaScoringLeadRepository;
import pe.yarinal.crm.service.common.AuditoriaService;

@ExtendWith(MockitoExtension.class)
class LeadServicesTest {

    @Mock
    private ReglaScoringLeadRepository reglaRepository;
    @Mock
    private LeadProspectoRepository leadRepository;
    @Mock
    private ParametroSistemaRepository parametroRepository;
    @Mock
    private LeadMapper leadMapper;
    @Mock
    private AuditoriaService auditoriaService;
    @Mock
    private EquipoRepository equipoRepository;

    @Test
    void maquinaDeEstadosLeadDebeRespetarTransicionesValidasEInvalidas() {
        assertThat(EstadoLead.NUEVO.puedeTransicionarA(EstadoLead.CONTACTADO)).isTrue();
        assertThat(EstadoLead.NUEVO.puedeTransicionarA(EstadoLead.CALIFICADO)).isTrue();
        assertThat(EstadoLead.NUEVO.puedeTransicionarA(EstadoLead.DESCARTADO)).isTrue();
        assertThat(EstadoLead.NUEVO.puedeTransicionarA(EstadoLead.CONVERTIDO)).isFalse();

        assertThat(EstadoLead.CALIFICADO.puedeTransicionarA(EstadoLead.CONVERTIDO)).isTrue();
        assertThat(EstadoLead.DESCARTADO.puedeTransicionarA(EstadoLead.NUEVO)).isTrue();
        assertThat(EstadoLead.DESCARTADO.puedeTransicionarA(EstadoLead.CALIFICADO)).isFalse();
        assertThat(EstadoLead.CONVERTIDO.transicionesPermitidas()).isEmpty();
    }

    @Test
    void scoringDebeSumarReglasPositivasYRestarPenalizacionPorInactividad() {
        LeadScoringService service = new LeadScoringService(
                reglaRepository, leadRepository, parametroRepository, leadMapper, auditoriaService
        );

        Instant ahora = Instant.parse("2026-12-11T12:00:00Z");
        LeadProspecto lead = new LeadProspecto();
        lead.setEmailNorm("prospecto@empresa.pe");
        lead.setEmpresaNombre("Empresa SAC");
        lead.setFuente(FuenteLead.REFERIDO);
        lead.setUtmCampaign("q4_promo");
        lead.setUltimaActividadEn(ahora.minus(35, ChronoUnit.DAYS));

        List<ReglaScoringLead> reglas = List.of(
                crearRegla("R1", CriterioScoringLead.TIENE_EMPRESA, null, 10),
                crearRegla("R2", CriterioScoringLead.TIENE_EMAIL, null, 10),
                crearRegla("R3", CriterioScoringLead.FUENTE_ES, "REFERIDO", 20),
                crearRegla("R4", CriterioScoringLead.UTM_CAMPAIGN_PRESENTE, null, 5),
                crearRegla("R5", CriterioScoringLead.INACTIVO_DIAS, "30", -15)
        );

        int puntaje = service.evaluarReglas(lead, reglas, 30, ahora);
        assertThat(puntaje).isEqualTo(30); // 10 + 10 + 20 + 5 - 15
    }

    @Test
    void roundRobinDebeRotarEntreMiembrosActivosEnOrdenYActualizarPuntero() {
        AsignacionRoundRobinService service = new AsignacionRoundRobinService(equipoRepository);

        Usuario u1 = crearUsuario(1L, "ana", true);
        Usuario u2 = crearUsuario(2L, "beto", true);
        Usuario u3Inactivo = crearUsuario(3L, "carlos", false);

        Equipo equipo = new Equipo();
        equipo.setId(5L);
        equipo.setNombre("Ventas Lima");
        equipo.setActivo(true);
        Set<EquipoMiembro> miembros = new LinkedHashSet<>();
        miembros.add(crearMiembro(equipo, u2, 2));
        miembros.add(crearMiembro(equipo, u1, 1));
        miembros.add(crearMiembro(equipo, u3Inactivo, 3));
        equipo.setMiembros(miembros);

        when(equipoRepository.findParaActualizacionById(5L)).thenReturn(Optional.of(equipo));

        Usuario primero = service.asignarSiguienteMiembro(5L);
        Usuario segundo = service.asignarSiguienteMiembro(5L);
        Usuario tercero = service.asignarSiguienteMiembro(5L);

        assertThat(primero.getId()).isEqualTo(1L);
        assertThat(segundo.getId()).isEqualTo(2L);
        assertThat(tercero.getId()).isEqualTo(1L);
    }

    @Test
    void rateLimiterPublicoDebeBloquearCuandoSeExcedeElLimitePorIp() {
        RateLimiterPublicoService limiter = new RateLimiterPublicoService(2, 60);

        limiter.verificarYRegistrar("192.168.1.50");
        limiter.verificarYRegistrar("192.168.1.50");

        assertThatThrownBy(() -> limiter.verificarYRegistrar("192.168.1.50"))
                .isInstanceOf(LimiteTasaExcedidoException.class);

        // Otra IP mantiene su propia cuota independiente
        limiter.verificarYRegistrar("192.168.1.51");
    }

    private ReglaScoringLead crearRegla(String codigo, CriterioScoringLead criterio, String valor, int puntos) {
        ReglaScoringLead r = new ReglaScoringLead();
        r.setCodigo(codigo);
        r.setNombre(codigo);
        r.setCriterio(criterio);
        r.setValorCriterio(valor);
        r.setPuntos(puntos);
        r.setActivo(true);
        return r;
    }

    private Usuario crearUsuario(Long id, String username, boolean activo) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setUsername(username);
        u.setActivo(activo);
        return u;
    }

    private EquipoMiembro crearMiembro(Equipo eq, Usuario u, int orden) {
        EquipoMiembro m = new EquipoMiembro();
        m.setEquipo(eq);
        m.setUsuario(u);
        m.setOrden(orden);
        return m;
    }
}
