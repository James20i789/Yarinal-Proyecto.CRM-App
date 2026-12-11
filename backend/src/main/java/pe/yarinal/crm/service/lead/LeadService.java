package pe.yarinal.crm.service.lead;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.request.ContactoEmpresaItemRequest;
import pe.yarinal.crm.dto.crm.request.ContactoRequest;
import pe.yarinal.crm.dto.crm.request.EmailContactoItemRequest;
import pe.yarinal.crm.dto.crm.request.EmpresaRequest;
import pe.yarinal.crm.dto.crm.request.FusionRegistroRequest;
import pe.yarinal.crm.dto.crm.request.TelefonoContactoItemRequest;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.DuplicadoCandidatoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.lead.request.AsignacionLeadRequest;
import pe.yarinal.crm.dto.lead.request.CambioEstadoLeadRequest;
import pe.yarinal.crm.dto.lead.request.ConversionLeadRequest;
import pe.yarinal.crm.dto.lead.request.FiltroLeadRequest;
import pe.yarinal.crm.dto.lead.request.LeadPublicoRequest;
import pe.yarinal.crm.dto.lead.request.LeadRequest;
import pe.yarinal.crm.dto.lead.response.ConversionLeadResponse;
import pe.yarinal.crm.dto.lead.response.EstadoHistorialResponse;
import pe.yarinal.crm.dto.lead.response.LeadPublicoResponse;
import pe.yarinal.crm.dto.lead.response.LeadResponse;
import pe.yarinal.crm.entity.admin.Equipo;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EntidadEstadoHistorial;
import pe.yarinal.crm.entity.enums.EstadoLead;
import pe.yarinal.crm.entity.enums.FuenteLead;
import pe.yarinal.crm.entity.enums.TipoActividad;
import pe.yarinal.crm.entity.lead.LeadProspecto;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.LeadMapper;
import pe.yarinal.crm.repository.admin.EquipoRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.lead.LeadProspectoRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.common.PaginacionUtils;
import pe.yarinal.crm.service.crm.ContactoService;
import pe.yarinal.crm.service.crm.EmpresaService;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;
import pe.yarinal.crm.service.filtro.LeadFiltroSpecifications;
import pe.yarinal.crm.service.filtro.MotorFiltroUniversal;

@Service
public class LeadService {

    private static final int LIMITE_EXPORTACION_CSV = 5000;

    private final LeadProspectoRepository leadRepository;
    private final ContactoRepository contactoRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EquipoRepository equipoRepository;
    private final ContactoService contactoService;
    private final EmpresaService empresaService;
    private final LeadScoringService scoringService;
    private final AsignacionRoundRobinService roundRobinService;
    private final EstadoHistorialService estadoHistorialService;
    private final RateLimiterPublicoService rateLimiter;
    private final LineaTiempoCrmService lineaTiempoService;
    private final MotorFiltroUniversal motorFiltro;
    private final LeadMapper leadMapper;
    private final AuditoriaService auditoriaService;

    public LeadService(
            LeadProspectoRepository leadRepository,
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository,
            EquipoRepository equipoRepository,
            ContactoService contactoService,
            EmpresaService empresaService,
            LeadScoringService scoringService,
            AsignacionRoundRobinService roundRobinService,
            EstadoHistorialService estadoHistorialService,
            RateLimiterPublicoService rateLimiter,
            LineaTiempoCrmService lineaTiempoService,
            MotorFiltroUniversal motorFiltro,
            LeadMapper leadMapper,
            AuditoriaService auditoriaService
    ) {
        this.leadRepository = leadRepository;
        this.contactoRepository = contactoRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.equipoRepository = equipoRepository;
        this.contactoService = contactoService;
        this.empresaService = empresaService;
        this.scoringService = scoringService;
        this.roundRobinService = roundRobinService;
        this.estadoHistorialService = estadoHistorialService;
        this.rateLimiter = rateLimiter;
        this.lineaTiempoService = lineaTiempoService;
        this.motorFiltro = motorFiltro;
        this.leadMapper = leadMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public PageResponse<LeadResponse> buscar(FiltroLeadRequest filtro) {
        FiltroLeadRequest efectivo = filtro != null
                ? filtro
                : new FiltroLeadRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, 0, 20, null);

        Pageable pageable = PaginacionUtils.crearPageable(
                efectivo.paginaEfectiva(),
                efectivo.tamanoEfectivo(),
                efectivo.sort(),
                LeadFiltroSpecifications.CAMPOS_ORDEN_LEAD,
                "fechaCreacion",
                Sort.Direction.DESC
        );

        Specification<LeadProspecto> spec = LeadFiltroSpecifications.paraLeads(
                efectivo,
                NormalizacionCrmUtils.obtenerPropietarioRestringidoActual(),
                motorFiltro
        );

        Page<LeadResponse> pagina = leadRepository.findAll(spec, pageable).map(leadMapper::toLeadResponse);
        return PageResponse.from(pagina);
    }

    @Transactional(readOnly = true)
    public LeadResponse obtenerPorId(Long id) {
        return leadMapper.toLeadResponse(obtenerEntidadVerificada(id));
    }

    @Transactional(readOnly = true)
    public List<EstadoHistorialResponse> listarHistorialEstados(Long id) {
        obtenerEntidadVerificada(id);
        return estadoHistorialService.listarHistorial(EntidadEstadoHistorial.LEAD, id);
    }

    @Transactional
    public LeadPublicoResponse crearDesdeFormularioPublico(
            LeadPublicoRequest request,
            String ipCliente,
            String ipHash
    ) {
        rateLimiter.verificarYRegistrar(ipCliente);

        // Proteccion honeypot: el campo oculto debe llegar vacio
        if (request.sitioWebOculto() != null && !request.sitioWebOculto().isBlank()) {
            throw new SolicitudInvalidaException("Solicitud rechazada por validacion anti-spam.");
        }

        String emailLimpio = NormalizacionCrmUtils.limpiarOpcional(request.email());
        String telLimpio = NormalizacionCrmUtils.limpiarOpcional(request.telefono());
        if (emailLimpio == null && telLimpio == null) {
            throw new SolicitudInvalidaException(
                    "Debe proporcionar al menos un correo electronico o un numero de telefono."
            );
        }

        LeadProspecto lead = new LeadProspecto();
        Instant ahora = Instant.now();
        lead.setNombres(request.nombres().trim());
        lead.setApellidos(request.apellidos().trim());
        aplicarCanales(lead, emailLimpio, telLimpio);
        lead.setEmpresaNombre(NormalizacionCrmUtils.limpiarOpcional(request.empresaNombre()));
        lead.setCargo(NormalizacionCrmUtils.limpiarOpcional(request.cargo()));
        lead.setFuente(FuenteLead.WEB);
        lead.setUtmSource(NormalizacionCrmUtils.limpiarOpcional(request.utmSource()));
        lead.setUtmMedium(NormalizacionCrmUtils.limpiarOpcional(request.utmMedium()));
        lead.setUtmCampaign(NormalizacionCrmUtils.limpiarOpcional(request.utmCampaign()));
        lead.setNotas(NormalizacionCrmUtils.limpiarOpcional(request.notas()));
        lead.setEstado(EstadoLead.NUEVO);
        lead.setUltimaActividadEn(ahora);

        if (request.equipoId() != null) {
            Equipo equipo = equipoRepository.findById(request.equipoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el equipo con id " + request.equipoId() + "."
                    ));
            lead.setEquipo(equipo);
            lead.setPropietario(roundRobinService.asignarSiguienteMiembro(equipo.getId()));
        }

        lead.setScore(scoringService.calcularScore(lead, ahora));
        LeadProspecto guardado = leadRepository.save(lead);

        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.LEAD, guardado.getId(), null, EstadoLead.NUEVO.name(), "Ingreso formulario publico"
        );
        auditoriaService.registrarExplicito(
                "LEAD",
                guardado.getId(),
                "CAPTAR_PUBLICO",
                null,
                "publico",
                ipHash,
                Map.of("fuente", guardado.getFuente().name(), "score", guardado.getScore())
        );

        return new LeadPublicoResponse(
                guardado.getId(),
                "Solicitud recibida correctamente. Un asesor se pondra en contacto pronto.",
                ahora
        );
    }

    @Transactional
    public LeadResponse crear(LeadRequest request, String ipHash) {
        String emailLimpio = NormalizacionCrmUtils.limpiarOpcional(request.email());
        String telLimpio = NormalizacionCrmUtils.limpiarOpcional(request.telefono());
        if (emailLimpio == null && telLimpio == null) {
            throw new SolicitudInvalidaException(
                    "Debe proporcionar al menos un correo electronico o un telefono para el lead."
            );
        }

        String emailNorm = emailLimpio != null ? NormalizacionCrmUtils.normalizarEmail(emailLimpio) : null;
        String telNorm = telLimpio != null ? NormalizacionCrmUtils.normalizarTelefono(telLimpio) : null;
        verificarSinDuplicadoLeadActivo(emailNorm, telNorm, null);

        LeadProspecto lead = new LeadProspecto();
        Instant ahora = Instant.now();
        aplicarDatosLead(lead, request, emailLimpio, telLimpio);
        lead.setEstado(EstadoLead.NUEVO);
        lead.setUltimaActividadEn(ahora);

        resolverAsignacionInicial(lead, request.propietarioId(), request.equipoId(), request.asignarRoundRobin());
        lead.setScore(scoringService.calcularScore(lead, ahora));

        LeadProspecto guardado = leadRepository.save(lead);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.LEAD, guardado.getId(), null, EstadoLead.NUEVO.name(), "Alta manual"
        );
        lineaTiempoService.registrarEvento(
                TipoActividad.SISTEMA,
                EntidadActividad.LEAD,
                guardado.getId(),
                null,
                null,
                "Lead registrado (" + guardado.getFuente() + ")",
                null,
                Map.of("fuente", guardado.getFuente().name(), "score", guardado.getScore())
        );
        auditoriaService.registrar(
                "LEAD",
                guardado.getId(),
                "CREAR",
                ipHash,
                Map.of("fuente", guardado.getFuente().name(), "score", guardado.getScore())
        );

        return leadMapper.toLeadResponse(guardado);
    }

    @Transactional
    public LeadResponse actualizar(Long id, LeadRequest request, String ipHash) {
        LeadProspecto lead = obtenerEntidadVerificada(id);
        asegurarEditable(lead);

        String emailLimpio = NormalizacionCrmUtils.limpiarOpcional(request.email());
        String telLimpio = NormalizacionCrmUtils.limpiarOpcional(request.telefono());
        if (emailLimpio == null && telLimpio == null) {
            throw new SolicitudInvalidaException(
                    "El lead debe mantener al menos un correo electronico o telefono."
            );
        }

        String emailNorm = emailLimpio != null ? NormalizacionCrmUtils.normalizarEmail(emailLimpio) : null;
        String telNorm = telLimpio != null ? NormalizacionCrmUtils.normalizarTelefono(telLimpio) : null;
        verificarSinDuplicadoLeadActivo(emailNorm, telNorm, id);

        aplicarDatosLead(lead, request, emailLimpio, telLimpio);
        if (request.equipoId() != null) {
            Equipo equipo = equipoRepository.findById(request.equipoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el equipo con id " + request.equipoId() + "."
                    ));
            lead.setEquipo(equipo);
        }
        if (request.propietarioId() != null && NormalizacionCrmUtils.obtenerPropietarioRestringidoActual() == null) {
            Usuario prop = usuarioRepository.findById(request.propietarioId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el usuario propietario con id " + request.propietarioId() + "."
                    ));
            lead.setPropietario(prop);
        }

        Instant ahora = Instant.now();
        lead.setUltimaActividadEn(ahora);
        lead.setScore(scoringService.calcularScore(lead, ahora));
        LeadProspecto guardado = leadRepository.save(lead);

        auditoriaService.registrar(
                "LEAD",
                guardado.getId(),
                "EDITAR",
                ipHash,
                Map.of("estado", guardado.getEstado().name(), "score", guardado.getScore())
        );
        return leadMapper.toLeadResponse(guardado);
    }

    @Transactional
    public LeadResponse cambiarEstado(Long id, CambioEstadoLeadRequest request, String ipHash) {
        LeadProspecto lead = obtenerEntidadVerificada(id);
        if (lead.getFusionadoEn() != null) {
            throw new ConflictoNegocioException("El lead fue absorbido en una fusion.");
        }

        EstadoLead anterior = lead.getEstado();
        EstadoLead destino = request.estado();
        if (destino == EstadoLead.CONVERTIDO) {
            throw new ConflictoNegocioException(
                    "Para pasar a CONVERTIDO debe ejecutar el endpoint de conversion atomica /convertir."
            );
        }
        if (!anterior.puedeTransicionarA(destino)) {
            throw new ConflictoNegocioException(
                    "Transicion de estado invalida en Lead: " + anterior + " -> " + destino + "."
            );
        }

        String motivo = NormalizacionCrmUtils.limpiarOpcional(request.motivo());
        if (destino == EstadoLead.DESCARTADO && motivo == null) {
            throw new SolicitudInvalidaException("Debe indicar un motivo obligatorio al descartar un lead.");
        }

        lead.setEstado(destino);
        lead.setMotivoDescarte(destino == EstadoLead.DESCARTADO ? motivo : null);
        lead.setUltimaActividadEn(Instant.now());
        LeadProspecto guardado = leadRepository.save(lead);

        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.LEAD, id, anterior.name(), destino.name(), motivo
        );
        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ESTADO,
                EntidadActividad.LEAD,
                id,
                null,
                null,
                "Estado de lead actualizado: " + anterior + " -> " + destino,
                motivo,
                Map.of("anterior", anterior.name(), "nuevo", destino.name())
        );
        auditoriaService.registrar(
                "LEAD", id, "CAMBIAR_ESTADO", ipHash, Map.of("anterior", anterior.name(), "nuevo", destino.name())
        );
        return leadMapper.toLeadResponse(guardado);
    }

    @Transactional
    public LeadResponse asignarManual(Long id, AsignacionLeadRequest request, String ipHash) {
        LeadProspecto lead = obtenerEntidadVerificada(id);
        asegurarEditable(lead);

        if (request.equipoId() != null) {
            Equipo equipo = equipoRepository.findById(request.equipoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el equipo con id " + request.equipoId() + "."
                    ));
            lead.setEquipo(equipo);
        }
        if (request.propietarioId() != null) {
            Usuario prop = usuarioRepository.findById(request.propietarioId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el usuario con id " + request.propietarioId() + "."
                    ));
            lead.setPropietario(prop);
        }
        lead.setUltimaActividadEn(Instant.now());
        LeadProspecto guardado = leadRepository.save(lead);

        auditoriaService.registrar(
                "LEAD",
                id,
                "ASIGNAR_MANUAL",
                ipHash,
                Map.of("propietarioId", guardado.getPropietario() != null ? guardado.getPropietario().getId() : 0L)
        );
        return leadMapper.toLeadResponse(guardado);
    }

    @Transactional
    public LeadResponse asignarRoundRobin(Long id, Long equipoId, String ipHash) {
        LeadProspecto lead = obtenerEntidadVerificada(id);
        asegurarEditable(lead);

        Long equipoObjetivoId = equipoId != null
                ? equipoId
                : (lead.getEquipo() != null ? lead.getEquipo().getId() : null);
        if (equipoObjetivoId == null) {
            throw new SolicitudInvalidaException("Debe indicar un equipoId para la asignacion round-robin.");
        }

        Equipo equipo = equipoRepository.findById(equipoObjetivoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el equipo con id " + equipoObjetivoId + "."
                ));
        Usuario asignado = roundRobinService.asignarSiguienteMiembro(equipoObjetivoId);
        lead.setEquipo(equipo);
        lead.setPropietario(asignado);
        lead.setUltimaActividadEn(Instant.now());

        LeadProspecto guardado = leadRepository.save(lead);
        auditoriaService.registrar(
                "LEAD",
                id,
                "ASIGNAR_ROUND_ROBIN",
                ipHash,
                Map.of("equipoId", equipoObjetivoId, "propietarioId", asignado.getId())
        );
        return leadMapper.toLeadResponse(guardado);
    }

    @Transactional(readOnly = true)
    public List<DuplicadoCandidatoResponse> detectarDuplicados(String email, String telefono, Long excluirId) {
        String emailNorm = (email != null && !email.isBlank()) ? NormalizacionCrmUtils.normalizarEmail(email) : null;
        String telNorm = (telefono != null && !telefono.isBlank()) ? NormalizacionCrmUtils.normalizarTelefono(telefono) : null;
        if (emailNorm == null && telNorm == null) {
            return List.of();
        }

        List<DuplicadoCandidatoResponse> resultado = new ArrayList<>();
        for (LeadProspecto l : leadRepository.buscarPosiblesDuplicados(emailNorm, telNorm, excluirId)) {
            List<String> motivos = new ArrayList<>();
            if (emailNorm != null && emailNorm.equals(l.getEmailNorm())) {
                motivos.add("EMAIL_LEAD");
            }
            if (telNorm != null && telNorm.equals(l.getTelefonoNorm())) {
                motivos.add("TELEFONO_LEAD");
            }
            resultado.add(new DuplicadoCandidatoResponse(
                    l.getId(),
                    l.getNombreCompleto(),
                    "Lead #" + l.getId() + " (" + l.getEstado() + ")",
                    motivos
            ));
        }

        List<Contacto> contactosDup = contactoRepository.buscarPosiblesDuplicados(
                emailNorm != null,
                emailNorm != null ? List.of(emailNorm) : List.of("__ninguno__"),
                telNorm != null,
                telNorm != null ? List.of(telNorm) : List.of("__ninguno__"),
                null,
                null,
                null
        );
        for (Contacto c : contactosDup) {
            List<String> motivos = new ArrayList<>();
            if (emailNorm != null && c.getEmails().stream().anyMatch(e -> emailNorm.equals(e.getEmailNorm()))) {
                motivos.add("EMAIL_CONTACTO_EXISTENTE");
            }
            if (telNorm != null && c.getTelefonos().stream().anyMatch(t -> telNorm.equals(t.getTelefonoNorm()))) {
                motivos.add("TELEFONO_CONTACTO_EXISTENTE");
            }
            resultado.add(new DuplicadoCandidatoResponse(
                    c.getId(),
                    c.getNombreCompleto(),
                    "Contacto existente #" + c.getId(),
                    motivos
            ));
        }
        return resultado;
    }

    @Transactional
    public LeadResponse fusionar(Long maestroId, FusionRegistroRequest request, String ipHash) {
        if (maestroId.equals(request.secundarioId())) {
            throw new SolicitudInvalidaException("No se puede fusionar un lead consigo mismo.");
        }
        LeadProspecto maestro = obtenerEntidadVerificada(maestroId);
        LeadProspecto secundario = obtenerEntidadVerificada(request.secundarioId());
        asegurarEditable(maestro);
        asegurarEditable(secundario);

        if (maestro.getEmail() == null && secundario.getEmail() != null) {
            maestro.setEmail(secundario.getEmail());
            maestro.setEmailNorm(secundario.getEmailNorm());
        }
        if (maestro.getTelefono() == null && secundario.getTelefono() != null) {
            maestro.setTelefono(secundario.getTelefono());
            maestro.setTelefonoNorm(secundario.getTelefonoNorm());
        }
        if (maestro.getEmpresaNombre() == null && secundario.getEmpresaNombre() != null) {
            maestro.setEmpresaNombre(secundario.getEmpresaNombre());
        }
        if (maestro.getEmpresaRuc() == null && secundario.getEmpresaRuc() != null) {
            maestro.setEmpresaRuc(secundario.getEmpresaRuc());
        }
        if (maestro.getCargo() == null && secundario.getCargo() != null) {
            maestro.setCargo(secundario.getCargo());
        }
        if (maestro.getUtmCampaign() == null && secundario.getUtmCampaign() != null) {
            maestro.setUtmSource(secundario.getUtmSource());
            maestro.setUtmMedium(secundario.getUtmMedium());
            maestro.setUtmCampaign(secundario.getUtmCampaign());
        }

        secundario.setFusionadoEn(maestro);
        secundario.setArchivado(true);
        leadRepository.saveAndFlush(secundario);

        Instant ahora = Instant.now();
        maestro.setUltimaActividadEn(ahora);
        maestro.setScore(scoringService.calcularScore(maestro, ahora));
        LeadProspecto guardado = leadRepository.save(maestro);

        lineaTiempoService.registrarEvento(
                TipoActividad.FUSION,
                EntidadActividad.LEAD,
                maestroId,
                null,
                null,
                "Fusion de lead #" + secundario.getId() + " en #" + maestroId,
                request.motivo(),
                Map.of("leadAbsorbidoId", secundario.getId())
        );
        auditoriaService.registrar(
                "LEAD", maestroId, "FUSIONAR", ipHash, Map.of("secundarioId", secundario.getId())
        );
        return leadMapper.toLeadResponse(guardado);
    }

    /**
     * Conversion atomica (@Transactional) de Lead CALIFICADO a Contacto + Empresa (opcional).
     * Cualquier fallo en empresa, contacto o validacion revierte toda la transaccion (rollback).
     */
    @Transactional
    public ConversionLeadResponse convertir(Long id, ConversionLeadRequest request, String ipHash) {
        LeadProspecto lead = obtenerEntidadVerificada(id);
        if (lead.getEstado() != EstadoLead.CALIFICADO) {
            throw new ConflictoNegocioException(
                    "Solo se pueden convertir leads en estado CALIFICADO (estado actual: " + lead.getEstado() + ")."
            );
        }

        Long propietarioId = lead.getPropietario() != null
                ? lead.getPropietario().getId()
                : SecurityUtils.obtenerUsuarioIdActual().orElse(null);

        // 1. Resolver o crear Empresa dentro de la misma transaccion
        Long empresaId = null;
        boolean empresaCreada = false;
        if (request != null && request.empresaExistenteId() != null) {
            Empresa existente = empresaRepository.findById(request.empresaExistenteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe la empresa con id " + request.empresaExistenteId() + "."
                    ));
            empresaId = existente.getId();
        } else {
            String razonSocial = request != null && NormalizacionCrmUtils.limpiarOpcional(request.empresaRazonSocial()) != null
                    ? request.empresaRazonSocial().trim()
                    : lead.getEmpresaNombre();
            boolean debeCrearEmpresa = (request != null && request.crearEmpresa())
                    || (request == null && razonSocial != null);

            if (debeCrearEmpresa && razonSocial != null) {
                String ruc = request != null && NormalizacionCrmUtils.limpiarOpcional(request.empresaRuc()) != null
                        ? request.empresaRuc().trim()
                        : lead.getEmpresaRuc();
                EmpresaRequest empReq = new EmpresaRequest(
                        razonSocial,
                        null,
                        ruc,
                        request != null ? NormalizacionCrmUtils.limpiarOpcional(request.empresaRubro()) : null,
                        null,
                        null,
                        lead.getTelefono(),
                        lead.getEmail(),
                        null,
                        propietarioId,
                        CicloVidaCrm.OPORTUNIDAD,
                        request != null ? NormalizacionCrmUtils.limpiarOpcional(request.notasConversion()) : lead.getNotas(),
                        List.of(),
                        Set.of(),
                        Map.of()
                );
                EmpresaResponse creada = empresaService.crear(empReq, ipHash);
                empresaId = creada.id();
                empresaCreada = true;
            }
        }

        // 2. Resolver o crear Contacto dentro de la misma transaccion
        Long contactoId;
        boolean contactoCreado = false;
        if (request != null && request.contactoExistenteId() != null) {
            Contacto existente = contactoRepository.findById(request.contactoExistenteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el contacto con id " + request.contactoExistenteId() + "."
                    ));
            contactoId = existente.getId();
        } else {
            List<EmailContactoItemRequest> emails = lead.getEmail() != null
                    ? List.of(new EmailContactoItemRequest(lead.getEmail(), true))
                    : List.of();
            List<TelefonoContactoItemRequest> telefonos = lead.getTelefono() != null
                    ? List.of(new TelefonoContactoItemRequest(lead.getTelefono(), "Principal", true))
                    : List.of();
            String rolEmpresa = request != null && NormalizacionCrmUtils.limpiarOpcional(request.rolEnEmpresa()) != null
                    ? request.rolEnEmpresa().trim()
                    : (lead.getCargo() != null ? lead.getCargo() : "Contacto Principal");
            List<ContactoEmpresaItemRequest> empresas = empresaId != null
                    ? List.of(new ContactoEmpresaItemRequest(empresaId, rolEmpresa, true))
                    : List.of();

            ContactoRequest ctoReq = new ContactoRequest(
                    lead.getNombres(),
                    lead.getApellidos(),
                    null,
                    null,
                    lead.getCargo(),
                    null,
                    lead.getEmail() != null ? CanalPreferido.EMAIL : CanalPreferido.TELEFONO,
                    request != null && request.cicloVidaContacto() != null
                            ? request.cicloVidaContacto()
                            : CicloVidaCrm.OPORTUNIDAD,
                    propietarioId,
                    lead.getNotas(),
                    emails,
                    telefonos,
                    List.of(),
                    empresas,
                    Set.of(),
                    Map.of()
            );
            ContactoResponse creado = contactoService.crear(ctoReq, ipHash);
            contactoId = creado.id();
            contactoCreado = true;
        }

        // 3. Actualizar Lead a CONVERTIDO y enlazar referencias creadas
        lead.setEstado(EstadoLead.CONVERTIDO);
        lead.setContactoConvertido(contactoRepository.getReferenceById(contactoId));
        if (empresaId != null) {
            lead.setEmpresaConvertida(empresaRepository.getReferenceById(empresaId));
        }
        lead.setUltimaActividadEn(Instant.now());
        LeadProspecto guardado = leadRepository.save(lead);

        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.LEAD,
                id,
                EstadoLead.CALIFICADO.name(),
                EstadoLead.CONVERTIDO.name(),
                request != null ? request.notasConversion() : "Conversion atomica a Contacto/Empresa"
        );
        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ETAPA,
                EntidadActividad.LEAD,
                id,
                contactoId,
                empresaId,
                "Lead #" + id + " convertido atomicamente a Contacto #" + contactoId,
                request != null ? request.notasConversion() : null,
                Map.of("contactoId", contactoId, "empresaId", empresaId != null ? empresaId : 0L)
        );
        auditoriaService.registrar(
                "LEAD",
                id,
                "CONVERTIR",
                ipHash,
                Map.of("contactoId", contactoId, "empresaId", empresaId != null ? empresaId : 0L)
        );

        return new ConversionLeadResponse(
                leadMapper.toLeadResponse(guardado),
                contactoId,
                empresaId,
                contactoCreado,
                empresaCreada
        );
    }

    @Transactional
    public LeadResponse cambiarArchivado(Long id, boolean archivar, String ipHash) {
        LeadProspecto lead = obtenerEntidadVerificada(id);
        lead.setArchivado(archivar);
        LeadProspecto guardado = leadRepository.save(lead);
        auditoriaService.registrar(
                "LEAD", id, archivar ? "ARCHIVAR" : "RESTAURAR", ipHash, Map.of("archivado", archivar)
        );
        return leadMapper.toLeadResponse(guardado);
    }

    @Transactional(readOnly = true)
    public String exportarCsv(FiltroLeadRequest filtro) {
        Specification<LeadProspecto> spec = LeadFiltroSpecifications.paraLeads(
                filtro,
                NormalizacionCrmUtils.obtenerPropietarioRestringidoActual(),
                motorFiltro
        );
        Pageable pageable = PageRequest.of(0, LIMITE_EXPORTACION_CSV, Sort.by(Sort.Direction.ASC, "id"));
        List<LeadProspecto> leads = leadRepository.findAll(spec, pageable).getContent();

        StringBuilder sb = new StringBuilder();
        sb.append("id,nombres,apellidos,email,telefono,empresa,fuente,utm_source,utm_campaign,estado,score,archivado\n");
        for (LeadProspecto l : leads) {
            sb.append(NormalizacionCrmUtils.escaparCeldaCsv(l.getId())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getNombres())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getApellidos())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getEmail())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getTelefono())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getEmpresaNombre())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getFuente())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getUtmSource())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getUtmCampaign())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(l.getEstado())).append(',')
                    .append(l.getScore()).append(',')
                    .append(l.isArchivado())
                    .append('\n');
        }
        return sb.toString();
    }

    private LeadProspecto obtenerEntidadVerificada(Long id) {
        LeadProspecto lead = leadRepository.findConDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el lead con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                lead.getPropietario() != null ? lead.getPropietario().getId() : null
        );
        return lead;
    }

    private void asegurarEditable(LeadProspecto lead) {
        if (lead.getEstado() == EstadoLead.CONVERTIDO) {
            throw new ConflictoNegocioException("Un lead ya convertido no admite modificaciones.");
        }
        if (lead.getFusionadoEn() != null) {
            throw new ConflictoNegocioException("El lead fue absorbido en una fusion y no admite modificaciones.");
        }
    }

    private void verificarSinDuplicadoLeadActivo(String emailNorm, String telNorm, Long excluirId) {
        if (emailNorm == null && telNorm == null) {
            return;
        }
        List<LeadProspecto> duplicados = leadRepository.buscarPosiblesDuplicados(emailNorm, telNorm, excluirId);
        if (!duplicados.isEmpty()) {
            LeadProspecto existente = duplicados.getFirst();
            throw new ConflictoNegocioException(
                    "Posible lead duplicado detectado (id=" + existente.getId()
                            + ") con igual email o telefono normalizado. Puede fusionarlos."
            );
        }
    }

    private void aplicarDatosLead(LeadProspecto lead, LeadRequest request, String emailLimpio, String telLimpio) {
        lead.setNombres(request.nombres().trim());
        lead.setApellidos(request.apellidos().trim());
        aplicarCanales(lead, emailLimpio, telLimpio);
        lead.setEmpresaNombre(NormalizacionCrmUtils.limpiarOpcional(request.empresaNombre()));
        lead.setEmpresaRuc(NormalizacionCrmUtils.limpiarOpcional(request.empresaRuc()));
        lead.setCargo(NormalizacionCrmUtils.limpiarOpcional(request.cargo()));
        lead.setFuente(request.fuente() != null ? request.fuente() : FuenteLead.MANUAL);
        lead.setUtmSource(NormalizacionCrmUtils.limpiarOpcional(request.utmSource()));
        lead.setUtmMedium(NormalizacionCrmUtils.limpiarOpcional(request.utmMedium()));
        lead.setUtmCampaign(NormalizacionCrmUtils.limpiarOpcional(request.utmCampaign()));
        lead.setNotas(NormalizacionCrmUtils.limpiarOpcional(request.notas()));
    }

    private void aplicarCanales(LeadProspecto lead, String emailLimpio, String telLimpio) {
        lead.setEmail(emailLimpio);
        lead.setEmailNorm(emailLimpio != null ? NormalizacionCrmUtils.normalizarEmail(emailLimpio) : null);
        lead.setTelefono(telLimpio);
        lead.setTelefonoNorm(telLimpio != null ? NormalizacionCrmUtils.normalizarTelefono(telLimpio) : null);
    }

    private void resolverAsignacionInicial(
            LeadProspecto lead,
            Long propietarioSolicitadoId,
            Long equipoSolicitadoId,
            boolean usarRoundRobin
    ) {
        if (equipoSolicitadoId != null) {
            Equipo equipo = equipoRepository.findById(equipoSolicitadoId)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el equipo con id " + equipoSolicitadoId + "."
                    ));
            lead.setEquipo(equipo);
        }

        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        if (restringido != null) {
            lead.setPropietario(usuarioRepository.getReferenceById(restringido));
            return;
        }

        if (usarRoundRobin && equipoSolicitadoId != null) {
            lead.setPropietario(roundRobinService.asignarSiguienteMiembro(equipoSolicitadoId));
            return;
        }

        Long efectivoId = propietarioSolicitadoId != null
                ? propietarioSolicitadoId
                : SecurityUtils.obtenerUsuarioIdActual().orElse(null);
        if (efectivoId != null) {
            Usuario prop = usuarioRepository.findById(efectivoId)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el usuario propietario con id " + efectivoId + "."
                    ));
            lead.setPropietario(prop);
        }
    }
}
