package pe.yarinal.crm.service.pipeline;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.pipeline.request.EtapaPipelineRequest;
import pe.yarinal.crm.dto.pipeline.request.MotivoCierreRequest;
import pe.yarinal.crm.dto.pipeline.request.PipelineRequest;
import pe.yarinal.crm.dto.pipeline.response.EtapaPipelineResponse;
import pe.yarinal.crm.dto.pipeline.response.MotivoCierreResponse;
import pe.yarinal.crm.dto.pipeline.response.PipelineResponse;
import pe.yarinal.crm.entity.enums.TipoMotivoCierre;
import pe.yarinal.crm.entity.pipeline.EtapaPipeline;
import pe.yarinal.crm.entity.pipeline.MotivoCierre;
import pe.yarinal.crm.entity.pipeline.Pipeline;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.pipeline.EtapaPipelineRepository;
import pe.yarinal.crm.repository.pipeline.MotivoCierreRepository;
import pe.yarinal.crm.repository.pipeline.PipelineRepository;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;

@Service
public class PipelineService {

    public static final Set<String> CAMPOS_OBLIGATORIOS_PERMITIDOS = Set.of(
            "monto", "fechaCierreEsp", "contactoId", "empresaId", "notas"
    );

    private final PipelineRepository pipelineRepository;
    private final EtapaPipelineRepository etapaRepository;
    private final MotivoCierreRepository motivoCierreRepository;

    public PipelineService(
            PipelineRepository pipelineRepository,
            EtapaPipelineRepository etapaRepository,
            MotivoCierreRepository motivoCierreRepository
    ) {
        this.pipelineRepository = pipelineRepository;
        this.etapaRepository = etapaRepository;
        this.motivoCierreRepository = motivoCierreRepository;
    }

    @Transactional(readOnly = true)
    public List<PipelineResponse> listarPipelines() {
        return pipelineRepository.findAllByOrderByPorDefectoDescNombreAsc().stream()
                .map(this::toPipelineResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PipelineResponse obtenerPipeline(Long id) {
        Pipeline p = pipelineRepository.findWithEtapasById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pipeline con id " + id + "."));
        return toPipelineResponse(p);
    }

    @Transactional
    public PipelineResponse crearPipeline(PipelineRequest req) {
        String nombre = req.nombre().trim();
        if (pipelineRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoNegocioException("Ya existe un pipeline con el nombre '" + nombre + "'.");
        }

        if (req.porDefecto()) {
            limpiarPorDefectoActual();
        }

        Pipeline pipeline = new Pipeline();
        pipeline.setNombre(nombre);
        pipeline.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(req.descripcion()));
        pipeline.setPorDefecto(req.porDefecto());
        pipeline.setActivo(req.activo());

        Pipeline guardado = pipelineRepository.save(pipeline);

        if (req.etapas() != null && !req.etapas().isEmpty()) {
            List<EtapaPipeline> etapas = new ArrayList<>();
            for (EtapaPipelineRequest er : req.etapas()) {
                validarCamposObligatorios(er.camposObligatorios());
                EtapaPipeline e = new EtapaPipeline();
                e.setPipeline(guardado);
                e.setNombre(er.nombre().trim());
                e.setOrden(er.orden());
                e.setProbabilidad(er.probabilidad());
                e.setTipo(er.tipo());
                e.setColor(NormalizacionCrmUtils.limpiarOpcional(er.color()));
                e.setCamposObligatorios(er.camposObligatorios() != null ? new ArrayList<>(er.camposObligatorios()) : new ArrayList<>());
                e.setActivo(er.activo());
                etapas.add(etapaRepository.save(e));
            }
            guardado.setEtapas(etapas);
        }

        return toPipelineResponse(guardado);
    }

    @Transactional
    public PipelineResponse actualizarPipeline(Long id, PipelineRequest req) {
        Pipeline pipeline = pipelineRepository.findWithEtapasById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pipeline con id " + id + "."));
        String nombre = req.nombre().trim();
        if (pipelineRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictoNegocioException("Ya existe otro pipeline con el nombre '" + nombre + "'.");
        }
        if (req.porDefecto() && !pipeline.isPorDefecto()) {
            limpiarPorDefectoActual();
        }
        pipeline.setNombre(nombre);
        pipeline.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(req.descripcion()));
        pipeline.setPorDefecto(req.porDefecto());
        pipeline.setActivo(req.activo());
        return toPipelineResponse(pipelineRepository.save(pipeline));
    }

    @Transactional
    public EtapaPipelineResponse crearEtapa(Long pipelineId, EtapaPipelineRequest req) {
        Pipeline pipeline = pipelineRepository.findById(pipelineId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pipeline con id " + pipelineId + "."));
        if (etapaRepository.existsByPipelineIdAndOrden(pipelineId, req.orden())) {
            throw new ConflictoNegocioException(
                    "Ya existe una etapa con orden " + req.orden() + " en el pipeline '" + pipeline.getNombre() + "'."
            );
        }
        validarCamposObligatorios(req.camposObligatorios());

        EtapaPipeline etapa = new EtapaPipeline();
        etapa.setPipeline(pipeline);
        etapa.setNombre(req.nombre().trim());
        etapa.setOrden(req.orden());
        etapa.setProbabilidad(req.probabilidad());
        etapa.setTipo(req.tipo());
        etapa.setColor(NormalizacionCrmUtils.limpiarOpcional(req.color()));
        etapa.setCamposObligatorios(req.camposObligatorios() != null ? new ArrayList<>(req.camposObligatorios()) : new ArrayList<>());
        etapa.setActivo(req.activo());
        return toEtapaResponse(etapaRepository.save(etapa));
    }

    @Transactional
    public EtapaPipelineResponse actualizarEtapa(Long pipelineId, Long etapaId, EtapaPipelineRequest req) {
        EtapaPipeline etapa = etapaRepository.findById(etapaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la etapa con id " + etapaId + "."));
        if (!etapa.getPipeline().getId().equals(pipelineId)) {
            throw new SolicitudInvalidaException("La etapa " + etapaId + " no pertenece al pipeline " + pipelineId + ".");
        }
        if (etapaRepository.existsByPipelineIdAndOrdenAndIdNot(pipelineId, req.orden(), etapaId)) {
            throw new ConflictoNegocioException("Ya existe otra etapa con el orden " + req.orden() + " en este pipeline.");
        }
        validarCamposObligatorios(req.camposObligatorios());

        etapa.setNombre(req.nombre().trim());
        etapa.setOrden(req.orden());
        etapa.setProbabilidad(req.probabilidad());
        etapa.setTipo(req.tipo());
        etapa.setColor(NormalizacionCrmUtils.limpiarOpcional(req.color()));
        etapa.setCamposObligatorios(req.camposObligatorios() != null ? new ArrayList<>(req.camposObligatorios()) : new ArrayList<>());
        etapa.setActivo(req.activo());
        return toEtapaResponse(etapaRepository.save(etapa));
    }

    @Transactional(readOnly = true)
    public List<MotivoCierreResponse> listarMotivosCierre(TipoMotivoCierre tipo) {
        List<MotivoCierre> motivos = tipo == null
                ? motivoCierreRepository.findAllByOrderByTipoAscNombreAsc()
                : motivoCierreRepository.findByTipoAndActivoTrueOrderByNombreAsc(tipo);
        return motivos.stream().map(this::toMotivoResponse).toList();
    }

    @Transactional
    public MotivoCierreResponse crearMotivoCierre(MotivoCierreRequest req) {
        String codigo = req.codigo().trim().toUpperCase();
        if (motivoCierreRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictoNegocioException("Ya existe un motivo de cierre con codigo '" + codigo + "'.");
        }
        MotivoCierre motivo = new MotivoCierre();
        motivo.setCodigo(codigo);
        motivo.setNombre(req.nombre().trim());
        motivo.setTipo(req.tipo());
        motivo.setActivo(req.activo());
        return toMotivoResponse(motivoCierreRepository.save(motivo));
    }

    private void limpiarPorDefectoActual() {
        List<Pipeline> existentes = pipelineRepository.findAll();
        for (Pipeline p : existentes) {
            if (p.isPorDefecto()) {
                p.setPorDefecto(false);
                pipelineRepository.save(p);
            }
        }
    }

    private void validarCamposObligatorios(List<String> campos) {
        if (campos == null) {
            return;
        }
        for (String campo : campos) {
            if (campo == null || !CAMPOS_OBLIGATORIOS_PERMITIDOS.contains(campo)) {
                throw new SolicitudInvalidaException(
                        "Campo obligatorio no soportado en etapa: '" + campo + "'. Permitidos: " + CAMPOS_OBLIGATORIOS_PERMITIDOS
                );
            }
        }
    }

    public PipelineResponse toPipelineResponse(Pipeline p) {
        List<EtapaPipelineResponse> etapas = p.getEtapas().stream()
                .sorted(Comparator.comparing(EtapaPipeline::getOrden))
                .map(this::toEtapaResponse)
                .toList();
        return new PipelineResponse(
                p.getId(),
                p.getNombre(),
                p.getDescripcion(),
                p.isPorDefecto(),
                p.isActivo(),
                etapas,
                p.getFechaActualizacion()
        );
    }

    public EtapaPipelineResponse toEtapaResponse(EtapaPipeline e) {
        return new EtapaPipelineResponse(
                e.getId(),
                e.getPipeline().getId(),
                e.getNombre(),
                e.getOrden(),
                e.getProbabilidad(),
                e.getTipo(),
                e.getColor(),
                e.getCamposObligatorios() != null ? List.copyOf(e.getCamposObligatorios()) : List.of(),
                e.isActivo()
        );
    }

    public MotivoCierreResponse toMotivoResponse(MotivoCierre m) {
        return new MotivoCierreResponse(m.getId(), m.getCodigo(), m.getNombre(), m.getTipo(), m.isActivo());
    }
}
