package pe.yarinal.crm.service.pipeline;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.lead.response.EstadoHistorialResponse;
import pe.yarinal.crm.dto.pipeline.request.CerrarOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.request.FiltroOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.request.MoverEtapaRequest;
import pe.yarinal.crm.dto.pipeline.request.OportunidadRequest;
import pe.yarinal.crm.dto.pipeline.request.ReabrirOportunidadRequest;
import pe.yarinal.crm.dto.pipeline.response.ColumnaKanbanResponse;
import pe.yarinal.crm.dto.pipeline.response.ForecastPipelineResponse;
import pe.yarinal.crm.dto.pipeline.response.OportunidadEtapaHistorialResponse;
import pe.yarinal.crm.dto.pipeline.response.OportunidadResponse;
import pe.yarinal.crm.dto.pipeline.response.TableroKanbanResponse;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EntidadEstadoHistorial;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;
import pe.yarinal.crm.entity.enums.TipoActividad;
import pe.yarinal.crm.entity.enums.TipoEtapaPipeline;
import pe.yarinal.crm.entity.enums.TipoMotivoCierre;
import pe.yarinal.crm.entity.lead.LeadProspecto;
import pe.yarinal.crm.entity.pipeline.EtapaPipeline;
import pe.yarinal.crm.entity.pipeline.MotivoCierre;
import pe.yarinal.crm.entity.pipeline.Oportunidad;
import pe.yarinal.crm.entity.pipeline.OportunidadEtapaHistorial;
import pe.yarinal.crm.entity.pipeline.Pipeline;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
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
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.PaginacionUtils;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;
import pe.yarinal.crm.service.lead.EstadoHistorialService;

@Service
public class OportunidadService {

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final Map<String, String> CAMPOS_ORDEN = PaginacionUtils.mapaIdentidad(
            Set.of("id", "nombre", "monto", "probabilidad", "fechaCierreEsp", "fechaCreacion", "estado")
    );

    private final OportunidadRepository oportunidadRepository;
    private final PipelineRepository pipelineRepository;
    private final EtapaPipelineRepository etapaRepository;
    private final MotivoCierreRepository motivoCierreRepository;
    private final OportunidadEtapaHistorialRepository etapaHistorialRepository;
    private final ContactoRepository contactoRepository;
    private final EmpresaRepository empresaRepository;
    private final LeadProspectoRepository leadRepository;
    private final UsuarioRepository usuarioRepository;
    private final EquipoRepository equipoRepository;
    private final PipelineService pipelineService;
    private final EstadoHistorialService estadoHistorialService;
    private final LineaTiempoCrmService lineaTiempoService;

    public OportunidadService(
            OportunidadRepository oportunidadRepository,
            PipelineRepository pipelineRepository,
            EtapaPipelineRepository etapaRepository,
            MotivoCierreRepository motivoCierreRepository,
            OportunidadEtapaHistorialRepository etapaHistorialRepository,
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            LeadProspectoRepository leadRepository,
            UsuarioRepository usuarioRepository,
            EquipoRepository equipoRepository,
            PipelineService pipelineService,
            EstadoHistorialService estadoHistorialService,
            LineaTiempoCrmService lineaTiempoService
    ) {
        this.oportunidadRepository = oportunidadRepository;
        this.pipelineRepository = pipelineRepository;
        this.etapaRepository = etapaRepository;
        this.motivoCierreRepository = motivoCierreRepository;
        this.etapaHistorialRepository = etapaHistorialRepository;
        this.contactoRepository = contactoRepository;
        this.empresaRepository = empresaRepository;
        this.leadRepository = leadRepository;
        this.usuarioRepository = usuarioRepository;
        this.equipoRepository = equipoRepository;
        this.pipelineService = pipelineService;
        this.estadoHistorialService = estadoHistorialService;
        this.lineaTiempoService = lineaTiempoService;
    }

    @Transactional(readOnly = true)
    public PageResponse<OportunidadResponse> buscarOportunidades(FiltroOportunidadRequest filtro) {
        FiltroOportunidadRequest f = filtro != null
                ? filtro
                : new FiltroOportunidadRequest(null, null, null, null, null, null, null, null, null, null, null, null, false, 0, 20, null);
        Pageable pageable = PaginacionUtils.crearPageable(
                f.page() != null ? f.page() : 0,
                f.size() != null ? f.size() : 20,
                f.sort(),
                CAMPOS_ORDEN,
                "fechaCreacion",
                Sort.Direction.DESC
        );
        Page<Oportunidad> pagina = oportunidadRepository.findAll(construirSpecification(f), pageable);
        return PageResponse.from(pagina.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public OportunidadResponse obtenerDetalle(Long id) {
        return toResponse(buscarEntidadDetalle(id));
    }

    @Transactional(readOnly = true)
    public TableroKanbanResponse obtenerTableroKanban(Long pipelineId) {
        Pipeline pipeline = resolverPipeline(pipelineId);
        List<EtapaPipeline> etapas = pipeline.getEtapas().stream()
                .filter(EtapaPipeline::isActivo)
                .sorted(Comparator.comparing(EtapaPipeline::getOrden))
                .toList();
        Long propietarioRestringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        List<Oportunidad> oportunidades = oportunidadRepository
                .findByPipelineIdAndArchivadoFalseOrderByFechaCreacionDesc(pipeline.getId()).stream()
                .filter(op -> propietarioRestringido == null
                        || (op.getPropietario() != null && propietarioRestringido.equals(op.getPropietario().getId())))
                .toList();

        Map<Long, List<Oportunidad>> porEtapa = new LinkedHashMap<>();
        for (EtapaPipeline e : etapas) {
            porEtapa.put(e.getId(), new ArrayList<>());
        }

        int totalAbiertas = 0;
        BigDecimal montoAbierto = BigDecimal.ZERO;
        BigDecimal forecastTotal = BigDecimal.ZERO;
        BigDecimal montoGanado = BigDecimal.ZERO;
        int totalGanadas = 0;
        int totalPerdidas = 0;

        for (Oportunidad op : oportunidades) {
            if (op.getEstado() == EstadoOportunidad.ABIERTA) {
                totalAbiertas++;
                montoAbierto = montoAbierto.add(op.getMonto());
                forecastTotal = forecastTotal.add(calcularPonderado(op.getMonto(), op.getProbabilidad()));
            } else if (op.getEstado() == EstadoOportunidad.GANADA) {
                totalGanadas++;
                montoGanado = montoGanado.add(op.getMonto());
            } else if (op.getEstado() == EstadoOportunidad.PERDIDA) {
                totalPerdidas++;
            }
            porEtapa.computeIfAbsent(op.getEtapa().getId(), k -> new ArrayList<>()).add(op);
        }

        List<ColumnaKanbanResponse> columnas = new ArrayList<>();
        for (EtapaPipeline etapa : etapas) {
            List<Oportunidad> opsCol = porEtapa.getOrDefault(etapa.getId(), List.of());
            BigDecimal sumMonto = BigDecimal.ZERO;
            BigDecimal sumPond = BigDecimal.ZERO;
            List<OportunidadResponse> items = new ArrayList<>();
            for (Oportunidad op : opsCol) {
                sumMonto = sumMonto.add(op.getMonto());
                sumPond = sumPond.add(calcularPonderado(op.getMonto(), op.getProbabilidad()));
                items.add(toResponse(op));
            }
            columnas.add(new ColumnaKanbanResponse(
                    pipelineService.toEtapaResponse(etapa),
                    items.size(),
                    sumMonto.setScale(2, RoundingMode.HALF_UP),
                    sumPond.setScale(2, RoundingMode.HALF_UP),
                    items
            ));
        }

        return new TableroKanbanResponse(
                pipeline.getId(),
                pipeline.getNombre(),
                totalAbiertas,
                montoAbierto.setScale(2, RoundingMode.HALF_UP),
                forecastTotal.setScale(2, RoundingMode.HALF_UP),
                montoGanado.setScale(2, RoundingMode.HALF_UP),
                totalGanadas,
                totalPerdidas,
                columnas
        );
    }

    @Transactional(readOnly = true)
    public ForecastPipelineResponse obtenerForecast(Long pipelineId) {
        Pipeline pipeline = resolverPipeline(pipelineId);
        List<EtapaPipeline> etapasAbiertas = pipeline.getEtapas().stream()
                .filter(e -> e.isActivo() && e.getTipo() == TipoEtapaPipeline.ABIERTA)
                .sorted(Comparator.comparing(EtapaPipeline::getOrden))
                .toList();
        Long propietarioRestringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        List<Oportunidad> oportunidades = oportunidadRepository
                .findByPipelineIdAndArchivadoFalseOrderByFechaCreacionDesc(pipeline.getId()).stream()
                .filter(op -> propietarioRestringido == null
                        || (op.getPropietario() != null && propietarioRestringido.equals(op.getPropietario().getId())))
                .toList();

        int totalAbiertas = 0;
        BigDecimal montoAbierto = BigDecimal.ZERO;
        BigDecimal forecastTotal = BigDecimal.ZERO;
        int totalGanadas = 0;
        BigDecimal montoGanado = BigDecimal.ZERO;
        int totalPerdidas = 0;

        Map<Long, List<Oportunidad>> abiertasPorEtapa = new LinkedHashMap<>();
        for (EtapaPipeline e : etapasAbiertas) {
            abiertasPorEtapa.put(e.getId(), new ArrayList<>());
        }

        Map<Long, AcumuladoPropietario> porProp = new LinkedHashMap<>();

        for (Oportunidad op : oportunidades) {
            Long propId = op.getPropietario() != null ? op.getPropietario().getId() : 0L;
            String propNombre = op.getPropietario() != null ? op.getPropietario().getNombreCompleto() : "Sin asignar";
            AcumuladoPropietario acum = porProp.computeIfAbsent(propId, k -> new AcumuladoPropietario(propId == 0L ? null : propId, propNombre));

            if (op.getEstado() == EstadoOportunidad.ABIERTA) {
                BigDecimal pond = calcularPonderado(op.getMonto(), op.getProbabilidad());
                totalAbiertas++;
                montoAbierto = montoAbierto.add(op.getMonto());
                forecastTotal = forecastTotal.add(pond);
                abiertasPorEtapa.computeIfAbsent(op.getEtapa().getId(), k -> new ArrayList<>()).add(op);
                acum.abiertas++;
                acum.montoAbierto = acum.montoAbierto.add(op.getMonto());
                acum.forecast = acum.forecast.add(pond);
            } else if (op.getEstado() == EstadoOportunidad.GANADA) {
                totalGanadas++;
                montoGanado = montoGanado.add(op.getMonto());
                acum.ganadas++;
                acum.montoGanado = acum.montoGanado.add(op.getMonto());
            } else {
                totalPerdidas++;
            }
        }

        List<ForecastPipelineResponse.ForecastEtapaItem> itemsEtapa = new ArrayList<>();
        for (EtapaPipeline e : etapasAbiertas) {
            List<Oportunidad> lista = abiertasPorEtapa.getOrDefault(e.getId(), List.of());
            BigDecimal mTot = BigDecimal.ZERO;
            BigDecimal mPond = BigDecimal.ZERO;
            for (Oportunidad op : lista) {
                mTot = mTot.add(op.getMonto());
                mPond = mPond.add(calcularPonderado(op.getMonto(), op.getProbabilidad()));
            }
            itemsEtapa.add(new ForecastPipelineResponse.ForecastEtapaItem(
                    e.getId(),
                    e.getNombre(),
                    e.getProbabilidad(),
                    lista.size(),
                    mTot.setScale(2, RoundingMode.HALF_UP),
                    mPond.setScale(2, RoundingMode.HALF_UP)
            ));
        }

        List<ForecastPipelineResponse.ForecastPropietarioItem> itemsProp = porProp.values().stream()
                .map(a -> new ForecastPipelineResponse.ForecastPropietarioItem(
                        a.propietarioId,
                        a.propietarioNombre,
                        a.abiertas,
                        a.montoAbierto.setScale(2, RoundingMode.HALF_UP),
                        a.forecast.setScale(2, RoundingMode.HALF_UP),
                        a.ganadas,
                        a.montoGanado.setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        int cerradas = totalGanadas + totalPerdidas;
        BigDecimal tasaConv = cerradas > 0
                ? BigDecimal.valueOf(totalGanadas).multiply(CIEN).divide(BigDecimal.valueOf(cerradas), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        return new ForecastPipelineResponse(
                pipeline.getId(),
                pipeline.getNombre(),
                totalAbiertas,
                montoAbierto.setScale(2, RoundingMode.HALF_UP),
                forecastTotal.setScale(2, RoundingMode.HALF_UP),
                totalGanadas,
                montoGanado.setScale(2, RoundingMode.HALF_UP),
                totalPerdidas,
                tasaConv,
                itemsEtapa,
                itemsProp
        );
    }

    @Transactional
    public OportunidadResponse crearOportunidad(OportunidadRequest req) {
        Pipeline pipeline = pipelineRepository.findById(req.pipelineId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pipeline con id " + req.pipelineId() + "."));
        EtapaPipeline etapa = validarEtapaEnPipeline(req.etapaId(), pipeline.getId());
        if (etapa.getTipo() != TipoEtapaPipeline.ABIERTA) {
            throw new SolicitudInvalidaException("Una oportunidad nueva debe crearse en una etapa de tipo ABIERTA.");
        }

        Instant ahora = Instant.now();
        Oportunidad op = new Oportunidad();
        aplicarDatosBasicos(op, req, pipeline, etapa);
        op.setEstado(EstadoOportunidad.ABIERTA);
        op.setUltimaActividadEn(ahora);
        op.setEtapaIngresadaEn(ahora);

        validarCamposObligatoriosDeEtapa(op, etapa);

        Oportunidad guardada = oportunidadRepository.save(op);

        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.OPORTUNIDAD,
                guardada.getId(),
                null,
                EstadoOportunidad.ABIERTA.name(),
                "Creacion de oportunidad en etapa " + etapa.getNombre()
        );
        registrarHistorialEtapa(guardada, null, etapa, null, ahora);
        lineaTiempoService.registrarEvento(
                TipoActividad.SISTEMA,
                EntidadActividad.OPORTUNIDAD,
                guardada.getId(),
                guardada.getContacto() != null ? guardada.getContacto().getId() : null,
                guardada.getEmpresa() != null ? guardada.getEmpresa().getId() : null,
                "Oportunidad creada: " + guardada.getNombre(),
                "Etapa inicial: " + etapa.getNombre() + " · Monto: " + guardada.getMoneda() + " " + guardada.getMonto(),
                Map.of("etapaId", etapa.getId(), "monto", guardada.getMonto())
        );

        return toResponse(buscarEntidadDetalle(guardada.getId()));
    }

    @Transactional
    public OportunidadResponse actualizarOportunidad(Long id, OportunidadRequest req) {
        Oportunidad op = buscarEntidadDetalle(id);
        if (op.getEstado() != EstadoOportunidad.ABIERTA) {
            throw new ConflictoNegocioException("Solo se pueden editar oportunidades en estado ABIERTA.");
        }
        Pipeline pipeline = pipelineRepository.findById(req.pipelineId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pipeline con id " + req.pipelineId() + "."));
        EtapaPipeline etapa = validarEtapaEnPipeline(req.etapaId(), pipeline.getId());
        if (etapa.getTipo() != TipoEtapaPipeline.ABIERTA) {
            throw new SolicitudInvalidaException("Para cerrar una oportunidad utilice la accion de cierre con motivo obligatorio.");
        }

        EtapaPipeline etapaAnterior = op.getEtapa();
        Instant ahora = Instant.now();
        aplicarDatosBasicos(op, req, pipeline, etapa);
        validarCamposObligatoriosDeEtapa(op, etapa);
        op.setUltimaActividadEn(ahora);

        if (!etapaAnterior.getId().equals(etapa.getId())) {
            long permanencia = Math.max(0L, Duration.between(op.getEtapaIngresadaEn(), ahora).getSeconds());
            op.setEtapaIngresadaEn(ahora);
            registrarHistorialEtapa(op, etapaAnterior, etapa, permanencia, ahora);
        }

        oportunidadRepository.save(op);
        return toResponse(buscarEntidadDetalle(id));
    }

    @Transactional
    public OportunidadResponse moverEtapa(Long id, MoverEtapaRequest req) {
        Oportunidad op = buscarEntidadDetalle(id);
        if (op.getEstado() != EstadoOportunidad.ABIERTA) {
            throw new ConflictoNegocioException(
                    "No se puede mover de etapa una oportunidad en estado " + op.getEstado() + ". Reabrala primero."
            );
        }
        EtapaPipeline destino = validarEtapaEnPipeline(req.etapaDestinoId(), op.getPipeline().getId());
        if (destino.getTipo() != TipoEtapaPipeline.ABIERTA) {
            throw new SolicitudInvalidaException(
                    "La etapa '" + destino.getNombre() + "' es de cierre (" + destino.getTipo()
                            + "). Utilice el endpoint /cerrar indicando el motivo obligatorio."
            );
        }
        if (op.getEtapa().getId().equals(destino.getId())) {
            return toResponse(op);
        }

        validarCamposObligatoriosDeEtapa(op, destino);

        EtapaPipeline anterior = op.getEtapa();
        Instant ahora = Instant.now();
        long permanencia = Math.max(0L, Duration.between(op.getEtapaIngresadaEn(), ahora).getSeconds());

        op.setEtapa(destino);
        op.setProbabilidad(destino.getProbabilidad());
        op.setEtapaIngresadaEn(ahora);
        op.setUltimaActividadEn(ahora);
        oportunidadRepository.save(op);

        registrarHistorialEtapa(op, anterior, destino, permanencia, ahora);
        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ETAPA,
                EntidadActividad.OPORTUNIDAD,
                op.getId(),
                op.getContacto() != null ? op.getContacto().getId() : null,
                op.getEmpresa() != null ? op.getEmpresa().getId() : null,
                "Etapa: " + anterior.getNombre() + " -> " + destino.getNombre(),
                NormalizacionCrmUtils.limpiarOpcional(req.nota()),
                Map.of(
                        "etapaAnteriorId", anterior.getId(),
                        "etapaNuevaId", destino.getId(),
                        "permanenciaSegundos", permanencia
                )
        );

        return toResponse(buscarEntidadDetalle(id));
    }

    @Transactional
    public OportunidadResponse cerrarOportunidad(Long id, CerrarOportunidadRequest req) {
        Oportunidad op = buscarEntidadDetalle(id);
        if (op.getEstado() != EstadoOportunidad.ABIERTA) {
            throw new ConflictoNegocioException(
                    "Transicion invalida: la oportunidad ya se encuentra en estado " + op.getEstado() + "."
            );
        }
        if (req.estadoFinal() != EstadoOportunidad.GANADA && req.estadoFinal() != EstadoOportunidad.PERDIDA) {
            throw new SolicitudInvalidaException("El estado final de cierre debe ser GANADA o PERDIDA.");
        }

        String detalleLimpio = NormalizacionCrmUtils.limpiarOpcional(req.motivoDetalle());
        MotivoCierre motivo = null;
        if (req.motivoCierreId() != null) {
            motivo = motivoCierreRepository.findById(req.motivoCierreId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el motivo de cierre con id " + req.motivoCierreId() + "."
                    ));
            TipoMotivoCierre tipoEsperado = req.estadoFinal() == EstadoOportunidad.GANADA
                    ? TipoMotivoCierre.GANADA
                    : TipoMotivoCierre.PERDIDA;
            if (motivo.getTipo() != tipoEsperado) {
                throw new SolicitudInvalidaException(
                        "El motivo '" + motivo.getNombre() + "' corresponde a cierre " + motivo.getTipo()
                                + " y no a " + req.estadoFinal() + "."
                );
            }
        }
        if (motivo == null && detalleLimpio == null) {
            throw new SolicitudInvalidaException(
                    "Debe indicar un motivo de cierre (motivoCierreId o motivoDetalle) para cerrar la oportunidad."
            );
        }

        Instant ahora = Instant.now();
        EtapaPipeline etapaAnterior = op.getEtapa();
        TipoEtapaPipeline tipoEtapaCierre = req.estadoFinal() == EstadoOportunidad.GANADA
                ? TipoEtapaPipeline.GANADA
                : TipoEtapaPipeline.PERDIDA;

        EtapaPipeline etapaCierre = etapaRepository
                .findFirstByPipelineIdAndTipoAndActivoTrueOrderByOrdenAsc(op.getPipeline().getId(), tipoEtapaCierre)
                .orElse(etapaAnterior);

        if (!etapaAnterior.getId().equals(etapaCierre.getId())) {
            long permanencia = Math.max(0L, Duration.between(op.getEtapaIngresadaEn(), ahora).getSeconds());
            op.setEtapa(etapaCierre);
            op.setEtapaIngresadaEn(ahora);
            registrarHistorialEtapa(op, etapaAnterior, etapaCierre, permanencia, ahora);
        }

        op.setEstado(req.estadoFinal());
        op.setProbabilidad(req.estadoFinal() == EstadoOportunidad.GANADA ? new BigDecimal("100.00") : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        op.setFechaCierreReal(ahora);
        op.setMotivoCierre(motivo);
        op.setMotivoCierreDetalle(detalleLimpio);
        op.setUltimaActividadEn(ahora);
        oportunidadRepository.save(op);

        String resumenMotivo = motivo != null
                ? (detalleLimpio != null ? motivo.getNombre() + " - " + detalleLimpio : motivo.getNombre())
                : detalleLimpio;

        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.OPORTUNIDAD,
                op.getId(),
                EstadoOportunidad.ABIERTA.name(),
                req.estadoFinal().name(),
                resumenMotivo
        );
        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ESTADO,
                EntidadActividad.OPORTUNIDAD,
                op.getId(),
                op.getContacto() != null ? op.getContacto().getId() : null,
                op.getEmpresa() != null ? op.getEmpresa().getId() : null,
                "Oportunidad cerrada como " + req.estadoFinal().name(),
                resumenMotivo,
                Map.of("estadoFinal", req.estadoFinal().name(), "monto", op.getMonto())
        );

        return toResponse(buscarEntidadDetalle(id));
    }

    @Transactional
    public OportunidadResponse reabrirOportunidad(Long id, ReabrirOportunidadRequest req) {
        Oportunidad op = buscarEntidadDetalle(id);
        if (op.getEstado() == EstadoOportunidad.ABIERTA) {
            throw new ConflictoNegocioException("La oportunidad ya se encuentra ABIERTA.");
        }
        EtapaPipeline destino = validarEtapaEnPipeline(req.etapaDestinoId(), op.getPipeline().getId());
        if (destino.getTipo() != TipoEtapaPipeline.ABIERTA) {
            throw new SolicitudInvalidaException("La etapa destino para reabrir debe ser de tipo ABIERTA.");
        }

        Instant ahora = Instant.now();
        EstadoOportunidad estadoAnterior = op.getEstado();
        EtapaPipeline etapaAnterior = op.getEtapa();
        long permanencia = Math.max(0L, Duration.between(op.getEtapaIngresadaEn(), ahora).getSeconds());

        op.setEstado(EstadoOportunidad.ABIERTA);
        op.setEtapa(destino);
        op.setProbabilidad(destino.getProbabilidad());
        op.setFechaCierreReal(null);
        op.setMotivoCierre(null);
        op.setMotivoCierreDetalle(null);
        op.setEtapaIngresadaEn(ahora);
        op.setUltimaActividadEn(ahora);
        oportunidadRepository.save(op);

        registrarHistorialEtapa(op, etapaAnterior, destino, permanencia, ahora);
        String motivo = NormalizacionCrmUtils.limpiarOpcional(req.motivo());
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.OPORTUNIDAD,
                op.getId(),
                estadoAnterior.name(),
                EstadoOportunidad.ABIERTA.name(),
                motivo != null ? motivo : "Reapertura comercial"
        );
        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ESTADO,
                EntidadActividad.OPORTUNIDAD,
                op.getId(),
                op.getContacto() != null ? op.getContacto().getId() : null,
                op.getEmpresa() != null ? op.getEmpresa().getId() : null,
                "Oportunidad reabierta desde " + estadoAnterior.name() + " a etapa " + destino.getNombre(),
                motivo,
                Map.of("estadoAnterior", estadoAnterior.name(), "etapaDestinoId", destino.getId())
        );

        return toResponse(buscarEntidadDetalle(id));
    }

    @Transactional
    public OportunidadResponse archivar(Long id, boolean archivar) {
        Oportunidad op = buscarEntidadDetalle(id);
        op.setArchivado(archivar);
        oportunidadRepository.save(op);
        return toResponse(op);
    }

    @Transactional(readOnly = true)
    public List<OportunidadEtapaHistorialResponse> listarHistorialEtapas(Long id) {
        if (!oportunidadRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("No existe la oportunidad con id " + id + ".");
        }
        return etapaHistorialRepository.findByOportunidadIdOrderByFechaCambioDescIdDesc(id).stream()
                .map(h -> new OportunidadEtapaHistorialResponse(
                        h.getId(),
                        h.getOportunidad().getId(),
                        h.getEtapaAnterior() != null ? h.getEtapaAnterior().getId() : null,
                        h.getEtapaAnterior() != null ? h.getEtapaAnterior().getNombre() : null,
                        h.getEtapaNueva().getId(),
                        h.getEtapaNueva().getNombre(),
                        h.getPermanenciaSegundos(),
                        h.getUsuarioId(),
                        h.getUsername(),
                        h.getFechaCambio()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EstadoHistorialResponse> listarHistorialEstados(Long id) {
        if (!oportunidadRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("No existe la oportunidad con id " + id + ".");
        }
        return estadoHistorialService.listarHistorial(EntidadEstadoHistorial.OPORTUNIDAD, id);
    }

    @Transactional(readOnly = true)
    public byte[] exportarCsv(FiltroOportunidadRequest filtro) {
        FiltroOportunidadRequest f = filtro != null
                ? filtro
                : new FiltroOportunidadRequest(null, null, null, null, null, null, null, null, null, null, null, null, false, 0, 500, null);
        List<Oportunidad> lista = oportunidadRepository.findAll(
                construirSpecification(f),
                Sort.by(Sort.Order.desc("fechaCreacion"))
        );
        StringBuilder sb = new StringBuilder();
        sb.append("id,nombre,pipeline,etapa,estado,monto,moneda,probabilidad,monto_ponderado,fecha_cierre_esp,propietario\n");
        for (Oportunidad op : lista) {
            sb.append(op.getId()).append(',')
                    .append(escaparCsv(op.getNombre())).append(',')
                    .append(escaparCsv(op.getPipeline().getNombre())).append(',')
                    .append(escaparCsv(op.getEtapa().getNombre())).append(',')
                    .append(op.getEstado().name()).append(',')
                    .append(op.getMonto()).append(',')
                    .append(op.getMoneda()).append(',')
                    .append(op.getProbabilidad()).append(',')
                    .append(calcularPonderado(op.getMonto(), op.getProbabilidad())).append(',')
                    .append(op.getFechaCierreEsp() != null ? op.getFechaCierreEsp() : "").append(',')
                    .append(escaparCsv(op.getPropietario() != null ? op.getPropietario().getNombreCompleto() : ""))
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static BigDecimal calcularPonderado(BigDecimal monto, BigDecimal probabilidad) {
        if (monto == null || probabilidad == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return monto.multiply(probabilidad).divide(CIEN, 2, RoundingMode.HALF_UP);
    }

    private void aplicarDatosBasicos(Oportunidad op, OportunidadRequest req, Pipeline pipeline, EtapaPipeline etapa) {
        op.setNombre(req.nombre().trim());
        op.setPipeline(pipeline);
        op.setEtapa(etapa);
        op.setMonto(req.monto().setScale(2, RoundingMode.HALF_UP));
        op.setMoneda(req.moneda() != null && !req.moneda().isBlank() ? req.moneda().trim().toUpperCase() : "PEN");
        op.setProbabilidad(req.probabilidad() != null ? req.probabilidad().setScale(2, RoundingMode.HALF_UP) : etapa.getProbabilidad());
        op.setFechaCierreEsp(req.fechaCierreEsp());
        op.setNotas(NormalizacionCrmUtils.limpiarOpcional(req.notas()));

        if (req.contactoId() != null) {
            Contacto c = contactoRepository.findById(req.contactoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto con id " + req.contactoId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    c.getPropietario() != null ? c.getPropietario().getId() : null
            );
            op.setContacto(c);
        } else {
            op.setContacto(null);
        }

        if (req.empresaId() != null) {
            Empresa e = empresaRepository.findById(req.empresaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa con id " + req.empresaId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    e.getPropietario() != null ? e.getPropietario().getId() : null
            );
            op.setEmpresa(e);
        } else {
            op.setEmpresa(null);
        }

        if (req.leadOrigenId() != null) {
            LeadProspecto l = leadRepository.findById(req.leadOrigenId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el lead con id " + req.leadOrigenId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    l.getPropietario() != null ? l.getPropietario().getId() : null
            );
            op.setLeadOrigen(l);
        } else {
            op.setLeadOrigen(null);
        }

        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        if (restringido != null) {
            Usuario u = usuarioRepository.findById(restringido)
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario propietario con id " + restringido + "."));
            op.setPropietario(u);
        } else if (req.propietarioId() != null) {
            Usuario u = usuarioRepository.findById(req.propietarioId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario propietario con id " + req.propietarioId() + "."));
            op.setPropietario(u);
        } else if (op.getPropietario() == null) {
            SecurityUtils.obtenerPrincipalActual()
                    .flatMap(p -> usuarioRepository.findById(p.id()))
                    .ifPresent(op::setPropietario);
        }

        if (req.equipoId() != null) {
            Equipo eq = equipoRepository.findById(req.equipoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el equipo con id " + req.equipoId() + "."));
            op.setEquipo(eq);
        } else {
            op.setEquipo(null);
        }
    }

    private void validarCamposObligatoriosDeEtapa(Oportunidad op, EtapaPipeline etapa) {
        List<String> requeridos = etapa.getCamposObligatorios();
        if (requeridos == null || requeridos.isEmpty()) {
            return;
        }
        List<String> faltantes = new ArrayList<>();
        for (String campo : requeridos) {
            switch (campo) {
                case "monto" -> {
                    if (op.getMonto() == null || op.getMonto().compareTo(BigDecimal.ZERO) <= 0) {
                        faltantes.add("monto (> 0)");
                    }
                }
                case "fechaCierreEsp" -> {
                    if (op.getFechaCierreEsp() == null) {
                        faltantes.add("fechaCierreEsp");
                    }
                }
                case "contactoId" -> {
                    if (op.getContacto() == null) {
                        faltantes.add("contactoId");
                    }
                }
                case "empresaId" -> {
                    if (op.getEmpresa() == null) {
                        faltantes.add("empresaId");
                    }
                }
                case "notas" -> {
                    if (op.getNotas() == null || op.getNotas().isBlank()) {
                        faltantes.add("notas");
                    }
                }
                default -> {
                    // Ignorar campos desconocidos ya filtrados en alta de etapa
                }
            }
        }
        if (!faltantes.isEmpty()) {
            throw new SolicitudInvalidaException(
                    "Para ingresar a la etapa '" + etapa.getNombre() + "' faltan campos obligatorios: "
                            + String.join(", ", faltantes) + "."
            );
        }
    }

    private EtapaPipeline validarEtapaEnPipeline(Long etapaId, Long pipelineId) {
        EtapaPipeline etapa = etapaRepository.findById(etapaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la etapa con id " + etapaId + "."));
        if (!etapa.getPipeline().getId().equals(pipelineId)) {
            throw new SolicitudInvalidaException("La etapa " + etapaId + " no pertenece al pipeline " + pipelineId + ".");
        }
        if (!etapa.isActivo()) {
            throw new SolicitudInvalidaException("La etapa '" + etapa.getNombre() + "' se encuentra inactiva.");
        }
        return etapa;
    }

    private Pipeline resolverPipeline(Long pipelineId) {
        if (pipelineId != null) {
            return pipelineRepository.findWithEtapasById(pipelineId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pipeline con id " + pipelineId + "."));
        }
        return pipelineRepository.findFirstByPorDefectoTrueAndActivoTrueOrderByIdAsc()
                .orElseGet(() -> pipelineRepository.findAllByOrderByPorDefectoDescNombreAsc().stream()
                        .findFirst()
                        .orElseThrow(() -> new RecursoNoEncontradoException("No hay pipelines configurados en el sistema.")));
    }

    private Oportunidad buscarEntidadDetalle(Long id) {
        Oportunidad op = oportunidadRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la oportunidad con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                op.getPropietario() != null ? op.getPropietario().getId() : null
        );
        return op;
    }

    private void registrarHistorialEtapa(
            Oportunidad op,
            EtapaPipeline anterior,
            EtapaPipeline nueva,
            Long permanenciaSegundos,
            Instant fecha
    ) {
        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);
        OportunidadEtapaHistorial h = new OportunidadEtapaHistorial();
        h.setOportunidad(op);
        h.setEtapaAnterior(anterior);
        h.setEtapaNueva(nueva);
        h.setPermanenciaSegundos(permanenciaSegundos);
        h.setUsuarioId(actual != null ? actual.id() : null);
        h.setUsername(actual != null ? actual.username() : "sistema");
        h.setFechaCambio(fecha);
        etapaHistorialRepository.save(h);
    }

    private Specification<Oportunidad> construirSpecification(FiltroOportunidadRequest f) {
        return (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            boolean archivado = Boolean.TRUE.equals(f.archivado());
            preds.add(cb.equal(root.get("archivado"), archivado));

            if (f.q() != null && !f.q().isBlank()) {
                String patron = "%" + f.q().trim().toLowerCase() + "%";
                preds.add(cb.like(cb.lower(root.get("nombre")), patron));
            }
            if (f.pipelineId() != null) {
                preds.add(cb.equal(root.get("pipeline").get("id"), f.pipelineId()));
            }
            if (f.etapaId() != null) {
                preds.add(cb.equal(root.get("etapa").get("id"), f.etapaId()));
            }
            if (f.estado() != null) {
                preds.add(cb.equal(root.get("estado"), f.estado()));
            }
            Long propietarioRestringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
            if (propietarioRestringido != null) {
                preds.add(cb.equal(root.get("propietario").get("id"), propietarioRestringido));
            } else if (f.propietarioId() != null) {
                preds.add(cb.equal(root.get("propietario").get("id"), f.propietarioId()));
            }
            if (f.equipoId() != null) {
                preds.add(cb.equal(root.get("equipo").get("id"), f.equipoId()));
            }
            if (f.contactoId() != null) {
                preds.add(cb.equal(root.get("contacto").get("id"), f.contactoId()));
            }
            if (f.empresaId() != null) {
                preds.add(cb.equal(root.get("empresa").get("id"), f.empresaId()));
            }
            if (f.montoMin() != null) {
                preds.add(cb.greaterThanOrEqualTo(root.get("monto"), f.montoMin()));
            }
            if (f.montoMax() != null) {
                preds.add(cb.lessThanOrEqualTo(root.get("monto"), f.montoMax()));
            }
            if (f.cierreDesde() != null) {
                preds.add(cb.greaterThanOrEqualTo(root.get("fechaCierreEsp"), f.cierreDesde()));
            }
            if (f.cierreHasta() != null) {
                preds.add(cb.lessThanOrEqualTo(root.get("fechaCierreEsp"), f.cierreHasta()));
            }
            return cb.and(preds.toArray(Predicate[]::new));
        };
    }

    private OportunidadResponse toResponse(Oportunidad op) {
        return new OportunidadResponse(
                op.getId(),
                op.getNombre(),
                op.getPipeline().getId(),
                op.getPipeline().getNombre(),
                op.getEtapa().getId(),
                op.getEtapa().getNombre(),
                op.getEtapa().getOrden(),
                op.getContacto() != null ? op.getContacto().getId() : null,
                op.getContacto() != null ? op.getContacto().getNombres() + " " + op.getContacto().getApellidos() : null,
                op.getEmpresa() != null ? op.getEmpresa().getId() : null,
                op.getEmpresa() != null ? op.getEmpresa().getRazonSocial() : null,
                op.getLeadOrigen() != null ? op.getLeadOrigen().getId() : null,
                op.getMonto(),
                op.getMoneda(),
                op.getProbabilidad(),
                calcularPonderado(op.getMonto(), op.getProbabilidad()),
                op.getFechaCierreEsp(),
                op.getFechaCierreReal(),
                op.getEstado(),
                op.getMotivoCierre() != null ? op.getMotivoCierre().getId() : null,
                op.getMotivoCierre() != null ? op.getMotivoCierre().getNombre() : null,
                op.getMotivoCierreDetalle(),
                op.getPropietario() != null ? op.getPropietario().getId() : null,
                op.getPropietario() != null ? op.getPropietario().getNombreCompleto() : null,
                op.getEquipo() != null ? op.getEquipo().getId() : null,
                op.getEquipo() != null ? op.getEquipo().getNombre() : null,
                op.getNotas(),
                op.getUltimaActividadEn(),
                op.getEtapaIngresadaEn(),
                op.isArchivado(),
                op.getFechaCreacion(),
                op.getFechaActualizacion()
        );
    }

    private static String escaparCsv(String valor) {
        return NormalizacionCrmUtils.escaparCeldaCsv(valor);
    }

    private static final class AcumuladoPropietario {
        final Long propietarioId;
        final String propietarioNombre;
        int abiertas = 0;
        BigDecimal montoAbierto = BigDecimal.ZERO;
        BigDecimal forecast = BigDecimal.ZERO;
        int ganadas = 0;
        BigDecimal montoGanado = BigDecimal.ZERO;

        AcumuladoPropietario(Long propietarioId, String propietarioNombre) {
            this.propietarioId = propietarioId;
            this.propietarioNombre = propietarioNombre;
        }
    }
}
