package pe.yarinal.crm.service.lead;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.lead.request.ReglaScoringLeadRequest;
import pe.yarinal.crm.dto.lead.response.ReglaScoringLeadResponse;
import pe.yarinal.crm.entity.admin.ParametroSistema;
import pe.yarinal.crm.entity.enums.CriterioScoringLead;
import pe.yarinal.crm.entity.lead.LeadProspecto;
import pe.yarinal.crm.entity.lead.ReglaScoringLead;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.LeadMapper;
import pe.yarinal.crm.repository.admin.ParametroSistemaRepository;
import pe.yarinal.crm.repository.lead.LeadProspectoRepository;
import pe.yarinal.crm.repository.lead.ReglaScoringLeadRepository;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;

@Service
public class LeadScoringService {

    private final ReglaScoringLeadRepository reglaRepository;
    private final LeadProspectoRepository leadRepository;
    private final ParametroSistemaRepository parametroRepository;
    private final LeadMapper leadMapper;
    private final AuditoriaService auditoriaService;

    public LeadScoringService(
            ReglaScoringLeadRepository reglaRepository,
            LeadProspectoRepository leadRepository,
            ParametroSistemaRepository parametroRepository,
            LeadMapper leadMapper,
            AuditoriaService auditoriaService
    ) {
        this.reglaRepository = reglaRepository;
        this.leadRepository = leadRepository;
        this.parametroRepository = parametroRepository;
        this.leadMapper = leadMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<ReglaScoringLeadResponse> listarReglas() {
        return reglaRepository.findAllByOrderByIdAsc().stream()
                .map(leadMapper::toReglaScoringResponse)
                .toList();
    }

    @Transactional
    public ReglaScoringLeadResponse crearRegla(ReglaScoringLeadRequest request, String ipHash) {
        String codigo = request.codigo().trim().toUpperCase(Locale.ROOT);
        if (reglaRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictoNegocioException("Ya existe una regla de scoring con el codigo '" + codigo + "'.");
        }
        validarValorCriterio(request.criterio(), request.valorCriterio());

        ReglaScoringLead regla = new ReglaScoringLead();
        regla.setCodigo(codigo);
        regla.setNombre(request.nombre().trim());
        regla.setCriterio(request.criterio());
        regla.setValorCriterio(NormalizacionCrmUtils.limpiarOpcional(request.valorCriterio()));
        regla.setPuntos(request.puntos());
        regla.setActivo(request.activo());

        ReglaScoringLead guardada = reglaRepository.save(regla);
        auditoriaService.registrar(
                "REGLA_SCORING_LEAD",
                guardada.getId(),
                "CREAR",
                ipHash,
                Map.of("codigo", guardada.getCodigo(), "puntos", guardada.getPuntos())
        );
        return leadMapper.toReglaScoringResponse(guardada);
    }

    @Transactional
    public ReglaScoringLeadResponse actualizarRegla(Long id, ReglaScoringLeadRequest request, String ipHash) {
        ReglaScoringLead regla = reglaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la regla de scoring con id " + id + "."));
        String codigo = request.codigo().trim().toUpperCase(Locale.ROOT);
        if (reglaRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ConflictoNegocioException("Ya existe otra regla de scoring con el codigo '" + codigo + "'.");
        }
        validarValorCriterio(request.criterio(), request.valorCriterio());

        regla.setCodigo(codigo);
        regla.setNombre(request.nombre().trim());
        regla.setCriterio(request.criterio());
        regla.setValorCriterio(NormalizacionCrmUtils.limpiarOpcional(request.valorCriterio()));
        regla.setPuntos(request.puntos());
        regla.setActivo(request.activo());

        ReglaScoringLead guardada = reglaRepository.save(regla);
        auditoriaService.registrar(
                "REGLA_SCORING_LEAD",
                guardada.getId(),
                "EDITAR",
                ipHash,
                Map.of("codigo", guardada.getCodigo(), "puntos", guardada.getPuntos(), "activo", guardada.isActivo())
        );
        return leadMapper.toReglaScoringResponse(guardada);
    }

    @Transactional
    public void eliminarRegla(Long id, String ipHash) {
        ReglaScoringLead regla = reglaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la regla de scoring con id " + id + "."));
        reglaRepository.delete(regla);
        auditoriaService.registrar("REGLA_SCORING_LEAD", id, "ELIMINAR", ipHash, Map.of("codigo", regla.getCodigo()));
    }

    public int calcularScore(LeadProspecto lead, Instant referenciaUtc) {
        List<ReglaScoringLead> reglasActivas = reglaRepository.findByActivoTrueOrderByIdAsc();
        int diasInactividadDefecto = cargarDiasInactividadDefecto();
        return evaluarReglas(lead, reglasActivas, diasInactividadDefecto, referenciaUtc);
    }

    public int evaluarReglas(
            LeadProspecto lead,
            List<ReglaScoringLead> reglasActivas,
            int diasInactividadDefecto,
            Instant referenciaUtc
    ) {
        int total = 0;
        for (ReglaScoringLead regla : reglasActivas) {
            if (aplicaRegla(lead, regla, diasInactividadDefecto, referenciaUtc)) {
                total += regla.getPuntos();
            }
        }
        return total;
    }

    @Transactional
    public int recalcularTodos(String ipHash) {
        List<ReglaScoringLead> reglasActivas = reglaRepository.findByActivoTrueOrderByIdAsc();
        int diasDefecto = cargarDiasInactividadDefecto();
        Instant ahora = Instant.now();

        List<LeadProspecto> leads = leadRepository.findByArchivadoFalseAndFusionadoEnIsNull();
        int actualizados = 0;
        for (LeadProspecto lead : leads) {
            int nuevoScore = evaluarReglas(lead, reglasActivas, diasDefecto, ahora);
            if (lead.getScore() != nuevoScore) {
                lead.setScore(nuevoScore);
                actualizados++;
            }
        }

        auditoriaService.registrar(
                "LEAD",
                null,
                "RECALCULAR_SCORING",
                ipHash,
                Map.of("evaluados", leads.size(), "actualizados", actualizados)
        );
        return actualizados;
    }

    private boolean aplicaRegla(
            LeadProspecto lead,
            ReglaScoringLead regla,
            int diasInactividadDefecto,
            Instant referenciaUtc
    ) {
        return switch (regla.getCriterio()) {
            case TIENE_EMAIL -> lead.getEmailNorm() != null && !lead.getEmailNorm().isBlank();
            case TIENE_TELEFONO -> lead.getTelefonoNorm() != null && !lead.getTelefonoNorm().isBlank();
            case TIENE_EMPRESA -> lead.getEmpresaNombre() != null && !lead.getEmpresaNombre().isBlank();
            case TIENE_CARGO -> lead.getCargo() != null && !lead.getCargo().isBlank();
            case UTM_CAMPAIGN_PRESENTE -> lead.getUtmCampaign() != null && !lead.getUtmCampaign().isBlank();
            case FUENTE_ES -> lead.getFuente() != null
                    && regla.getValorCriterio() != null
                    && lead.getFuente().name().equalsIgnoreCase(regla.getValorCriterio().trim());
            case INACTIVO_DIAS -> {
                int umbralDias = parsearDias(regla.getValorCriterio(), diasInactividadDefecto);
                Instant base = lead.getUltimaActividadEn() != null
                        ? lead.getUltimaActividadEn()
                        : lead.getFechaCreacion();
                if (base == null) {
                    yield false;
                }
                long dias = ChronoUnit.DAYS.between(base, referenciaUtc);
                yield dias >= umbralDias;
            }
        };
    }

    private void validarValorCriterio(CriterioScoringLead criterio, String valorCriterio) {
        if (criterio == CriterioScoringLead.FUENTE_ES && (valorCriterio == null || valorCriterio.isBlank())) {
            throw new SolicitudInvalidaException("El criterio FUENTE_ES requiere indicar la fuente en 'valorCriterio'.");
        }
        if (criterio == CriterioScoringLead.INACTIVO_DIAS && valorCriterio != null && !valorCriterio.isBlank()) {
            try {
                int d = Integer.parseInt(valorCriterio.trim());
                if (d < 1 || d > 3650) {
                    throw new SolicitudInvalidaException("Los dias de inactividad deben estar entre 1 y 3650.");
                }
            } catch (NumberFormatException ex) {
                throw new SolicitudInvalidaException("El valor de dias para INACTIVO_DIAS debe ser un entero.");
            }
        }
    }

    private int cargarDiasInactividadDefecto() {
        return parametroRepository.findByClave("crm.dias_inactividad_lead")
                .map(ParametroSistema::getValor)
                .map(v -> parsearDias(v, 30))
                .orElse(30);
    }

    private int parsearDias(String crudo, int respaldo) {
        if (crudo == null || crudo.isBlank()) {
            return respaldo;
        }
        try {
            return Math.max(1, Integer.parseInt(crudo.trim()));
        } catch (NumberFormatException ex) {
            return respaldo;
        }
    }
}
