package pe.yarinal.crm.service.tarea;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
import pe.yarinal.crm.dto.tarea.request.CambioEstadoTareaRequest;
import pe.yarinal.crm.dto.tarea.request.CompletarTareaRequest;
import pe.yarinal.crm.dto.tarea.request.FiltroTareaRequest;
import pe.yarinal.crm.dto.tarea.request.TareaRequest;
import pe.yarinal.crm.dto.tarea.response.MisTareasHoyResponse;
import pe.yarinal.crm.dto.tarea.response.TareaResponse;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EstadoTarea;
import pe.yarinal.crm.entity.enums.TipoActividad;
import pe.yarinal.crm.entity.enums.TipoTarea;
import pe.yarinal.crm.entity.pipeline.Oportunidad;
import pe.yarinal.crm.entity.tarea.Tarea;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.lead.LeadProspectoRepository;
import pe.yarinal.crm.repository.pipeline.OportunidadRepository;
import pe.yarinal.crm.repository.tarea.TareaRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.PaginacionUtils;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;

@Service
public class TareaService {

    private static final Map<String, String> CAMPOS_ORDEN = PaginacionUtils.mapaIdentidad(
            Set.of("id", "fechaVencimiento", "prioridad", "estado", "fechaCreacion", "titulo")
    );

    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ContactoRepository contactoRepository;
    private final EmpresaRepository empresaRepository;
    private final LeadProspectoRepository leadRepository;
    private final OportunidadRepository oportunidadRepository;
    private final LineaTiempoCrmService lineaTiempoService;

    public TareaService(
            TareaRepository tareaRepository,
            UsuarioRepository usuarioRepository,
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            LeadProspectoRepository leadRepository,
            OportunidadRepository oportunidadRepository,
            LineaTiempoCrmService lineaTiempoService
    ) {
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
        this.contactoRepository = contactoRepository;
        this.empresaRepository = empresaRepository;
        this.leadRepository = leadRepository;
        this.oportunidadRepository = oportunidadRepository;
        this.lineaTiempoService = lineaTiempoService;
    }

    @Transactional(readOnly = true)
    public PageResponse<TareaResponse> buscarTareas(FiltroTareaRequest filtro) {
        FiltroTareaRequest f = filtro != null
                ? filtro
                : new FiltroTareaRequest(null, null, null, null, null, null, null, null, null, null, false, false, 0, 20, null);
        Pageable pageable = PaginacionUtils.crearPageable(
                f.page() != null ? f.page() : 0,
                f.size() != null ? f.size() : 20,
                f.sort(),
                CAMPOS_ORDEN,
                "fechaVencimiento",
                Sort.Direction.ASC
        );
        Instant ahora = Instant.now();
        Page<Tarea> pagina = tareaRepository.findAll(construirSpecification(f, ahora), pageable);
        return PageResponse.from(pagina.map(t -> toResponse(t, ahora)));
    }

    @Transactional(readOnly = true)
    public MisTareasHoyResponse obtenerMisTareasHoy(Long responsableIdOpcional) {
        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual()
                .orElseThrow(() -> new SolicitudInvalidaException("No hay usuario autenticado."));
        Long respId = responsableIdOpcional != null ? responsableIdOpcional : actual.id();
        NormalizacionCrmUtils.verificarAccesoPropietario(respId);
        Usuario responsable = usuarioRepository.findById(respId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + respId + "."));

        List<Tarea> abiertas = tareaRepository.findByResponsableIdAndArchivadoFalseAndEstadoInOrderByFechaVencimientoAsc(
                respId,
                List.of(EstadoTarea.PENDIENTE, EstadoTarea.EN_PROGRESO)
        );

        Instant ahora = Instant.now();
        LocalDate hoyUtc = LocalDate.now(ZoneOffset.UTC);
        Instant inicioHoy = hoyUtc.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant finHoy = hoyUtc.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        List<TareaResponse> vencidas = new ArrayList<>();
        List<TareaResponse> hoy = new ArrayList<>();
        List<TareaResponse> proximas = new ArrayList<>();

        for (Tarea t : abiertas) {
            TareaResponse dto = toResponse(t, ahora);
            if (t.getFechaVencimiento().isBefore(ahora) && t.getFechaVencimiento().isBefore(inicioHoy)) {
                vencidas.add(dto);
            } else if (t.getFechaVencimiento().isBefore(finHoy)) {
                if (t.getFechaVencimiento().isBefore(ahora)) {
                    vencidas.add(dto);
                } else {
                    hoy.add(dto);
                }
            } else {
                proximas.add(dto);
            }
        }

        return new MisTareasHoyResponse(
                responsable.getId(),
                responsable.getNombreCompleto(),
                vencidas.size(),
                hoy.size(),
                proximas.size(),
                vencidas,
                hoy,
                proximas
        );
    }

    @Transactional(readOnly = true)
    public TareaResponse obtenerDetalle(Long id) {
        return toResponse(buscarEntidadDetalle(id), Instant.now());
    }

    @Transactional
    public TareaResponse crearTarea(TareaRequest req) {
        Tarea t = new Tarea();
        aplicarDatos(t, req);
        t.setEstado(EstadoTarea.PENDIENTE);
        Tarea guardada = tareaRepository.save(t);
        return toResponse(buscarEntidadDetalle(guardada.getId()), Instant.now());
    }

    @Transactional
    public TareaResponse actualizarTarea(Long id, TareaRequest req) {
        Tarea t = buscarEntidadDetalle(id);
        aplicarDatos(t, req);
        tareaRepository.save(t);
        return toResponse(buscarEntidadDetalle(id), Instant.now());
    }

    @Transactional
    public TareaResponse completarTarea(Long id, CompletarTareaRequest req) {
        String resultado = req != null ? req.resultado() : null;
        return cambiarEstado(id, new CambioEstadoTareaRequest(EstadoTarea.COMPLETADA, resultado));
    }

    @Transactional
    public TareaResponse cambiarEstado(Long id, CambioEstadoTareaRequest req) {
        Tarea t = buscarEntidadDetalle(id);
        EstadoTarea anterior = t.getEstado();
        t.setEstado(req.estado());
        if (req.resultado() != null) {
            t.setResultado(NormalizacionCrmUtils.limpiarOpcional(req.resultado()));
        }
        Instant ahora = Instant.now();
        if (req.estado() == EstadoTarea.COMPLETADA) {
            t.setFechaCompletada(ahora);
            if (anterior != EstadoTarea.COMPLETADA) {
                registrarActividadDeTareaCompletada(t);
            }
        } else {
            t.setFechaCompletada(null);
        }
        tareaRepository.save(t);
        return toResponse(buscarEntidadDetalle(id), ahora);
    }

    @Transactional
    public void archivarTarea(Long id) {
        Tarea t = buscarEntidadDetalle(id);
        t.setArchivado(true);
        tareaRepository.save(t);
    }

    private void aplicarDatos(Tarea t, TareaRequest req) {
        t.setTitulo(req.titulo().trim());
        t.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(req.descripcion()));
        t.setTipo(req.tipo());
        t.setPrioridad(req.prioridad());
        t.setFechaVencimiento(req.fechaVencimiento());
        t.setRecordatorioEn(req.recordatorioEn());

        // Responsable: explicito o usuario autenticado (restringido a propia cartera para VENDEDOR)
        Long respId = req.responsableId();
        if (respId == null) {
            respId = SecurityUtils.obtenerPrincipalActual()
                    .map(UsuarioPrincipal::id)
                    .orElseThrow(() -> new SolicitudInvalidaException("Debe indicar el responsable de la tarea."));
        } else {
            NormalizacionCrmUtils.verificarAccesoPropietario(respId);
        }
        final Long respIdFinal = respId;
        Usuario responsable = usuarioRepository.findById(respIdFinal)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario responsable con id " + respIdFinal + "."));
        t.setResponsable(responsable);

        // Verificacion polimorfica explicita de entidad asociada
        t.setEntidadTipo(req.entidadTipo());
        t.setEntidadId(req.entidadId());

        Contacto contacto = null;
        Empresa empresa = null;
        Oportunidad oportunidad = null;

        if (req.entidadTipo() != null) {
            if (req.entidadId() == null || req.entidadId() <= 0) {
                throw new SolicitudInvalidaException("Debe indicar entidadId cuando se especifica entidadTipo.");
            }
            switch (req.entidadTipo()) {
                case CONTACTO -> {
                    contacto = contactoRepository.findById(req.entidadId())
                            .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto con id " + req.entidadId() + "."));
                    NormalizacionCrmUtils.verificarAccesoPropietario(
                            contacto.getPropietario() != null ? contacto.getPropietario().getId() : null
                    );
                }
                case EMPRESA -> {
                    empresa = empresaRepository.findById(req.entidadId())
                            .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa con id " + req.entidadId() + "."));
                    NormalizacionCrmUtils.verificarAccesoPropietario(
                            empresa.getPropietario() != null ? empresa.getPropietario().getId() : null
                    );
                }
                case LEAD -> {
                    var lead = leadRepository.findById(req.entidadId())
                            .orElseThrow(() -> new RecursoNoEncontradoException("No existe el lead con id " + req.entidadId() + "."));
                    NormalizacionCrmUtils.verificarAccesoPropietario(
                            lead.getPropietario() != null ? lead.getPropietario().getId() : null
                    );
                }
                case OPORTUNIDAD -> {
                    oportunidad = oportunidadRepository.findDetalleById(req.entidadId())
                            .orElseThrow(() -> new RecursoNoEncontradoException("No existe la oportunidad con id " + req.entidadId() + "."));
                    NormalizacionCrmUtils.verificarAccesoPropietario(
                            oportunidad.getPropietario() != null ? oportunidad.getPropietario().getId() : null
                    );
                    contacto = oportunidad.getContacto();
                    empresa = oportunidad.getEmpresa();
                }
                default -> {
                    // PEDIDO / TICKET verificables en fases posteriores
                }
            }
        }

        if (req.oportunidadId() != null && oportunidad == null) {
            oportunidad = oportunidadRepository.findDetalleById(req.oportunidadId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la oportunidad con id " + req.oportunidadId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    oportunidad.getPropietario() != null ? oportunidad.getPropietario().getId() : null
            );
            if (contacto == null) {
                contacto = oportunidad.getContacto();
            }
            if (empresa == null) {
                empresa = oportunidad.getEmpresa();
            }
            if (t.getEntidadTipo() == null) {
                t.setEntidadTipo(EntidadActividad.OPORTUNIDAD);
                t.setEntidadId(oportunidad.getId());
            }
        }
        if (req.contactoId() != null && contacto == null) {
            contacto = contactoRepository.findById(req.contactoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto con id " + req.contactoId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    contacto.getPropietario() != null ? contacto.getPropietario().getId() : null
            );
        }
        if (req.empresaId() != null && empresa == null) {
            empresa = empresaRepository.findById(req.empresaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa con id " + req.empresaId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    empresa.getPropietario() != null ? empresa.getPropietario().getId() : null
            );
        }

        t.setContacto(contacto);
        t.setEmpresa(empresa);
        t.setOportunidad(oportunidad);
    }

    private void registrarActividadDeTareaCompletada(Tarea t) {
        EntidadActividad entTipo = t.getEntidadTipo();
        Long entId = t.getEntidadId();
        if (entTipo == null || entId == null) {
            if (t.getOportunidad() != null) {
                entTipo = EntidadActividad.OPORTUNIDAD;
                entId = t.getOportunidad().getId();
            } else if (t.getContacto() != null) {
                entTipo = EntidadActividad.CONTACTO;
                entId = t.getContacto().getId();
            } else if (t.getEmpresa() != null) {
                entTipo = EntidadActividad.EMPRESA;
                entId = t.getEmpresa().getId();
            } else {
                return;
            }
        }

        TipoActividad tipoAct = switch (t.getTipo()) {
            case LLAMADA -> TipoActividad.LLAMADA;
            case REUNION, DEMO -> TipoActividad.REUNION;
            case CORREO -> TipoActividad.CORREO;
            case SEGUIMIENTO, OTRO -> TipoActividad.NOTA;
        };

        lineaTiempoService.registrarEvento(
                tipoAct,
                entTipo,
                entId,
                t.getContacto() != null ? t.getContacto().getId() : null,
                t.getEmpresa() != null ? t.getEmpresa().getId() : null,
                "Tarea completada: " + t.getTitulo(),
                t.getResultado(),
                Map.of("tareaId", t.getId(), "tipoTarea", t.getTipo().name())
        );
    }

    private Tarea buscarEntidadDetalle(Long id) {
        Tarea tarea = tareaRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la tarea con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                tarea.getResponsable() != null ? tarea.getResponsable().getId() : null
        );
        return tarea;
    }

    private Specification<Tarea> construirSpecification(FiltroTareaRequest f, Instant ahora) {
        return (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            boolean archivado = Boolean.TRUE.equals(f.archivado());
            preds.add(cb.equal(root.get("archivado"), archivado));

            if (f.q() != null && !f.q().isBlank()) {
                String patron = "%" + f.q().trim().toLowerCase() + "%";
                preds.add(cb.like(cb.lower(root.get("titulo")), patron));
            }
            Long responsableRestringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
            if (responsableRestringido != null) {
                preds.add(cb.equal(root.get("responsable").get("id"), responsableRestringido));
            } else if (f.responsableId() != null) {
                preds.add(cb.equal(root.get("responsable").get("id"), f.responsableId()));
            }
            if (f.estado() != null) {
                preds.add(cb.equal(root.get("estado"), f.estado()));
            }
            if (f.prioridad() != null) {
                preds.add(cb.equal(root.get("prioridad"), f.prioridad()));
            }
            if (f.tipo() != null) {
                preds.add(cb.equal(root.get("tipo"), f.tipo()));
            }
            if (f.entidadTipo() != null) {
                preds.add(cb.equal(root.get("entidadTipo"), f.entidadTipo()));
            }
            if (f.entidadId() != null) {
                preds.add(cb.equal(root.get("entidadId"), f.entidadId()));
            }
            if (f.oportunidadId() != null) {
                preds.add(cb.equal(root.get("oportunidad").get("id"), f.oportunidadId()));
            }
            if (f.vencimientoDesde() != null) {
                preds.add(cb.greaterThanOrEqualTo(root.get("fechaVencimiento"), f.vencimientoDesde()));
            }
            if (f.vencimientoHasta() != null) {
                preds.add(cb.lessThanOrEqualTo(root.get("fechaVencimiento"), f.vencimientoHasta()));
            }
            if (Boolean.TRUE.equals(f.soloVencidas())) {
                preds.add(root.get("estado").in(EstadoTarea.PENDIENTE, EstadoTarea.EN_PROGRESO));
                preds.add(cb.lessThan(root.get("fechaVencimiento"), ahora));
            }
            return cb.and(preds.toArray(Predicate[]::new));
        };
    }

    private TareaResponse toResponse(Tarea t, Instant ahora) {
        boolean vencida = (t.getEstado() == EstadoTarea.PENDIENTE || t.getEstado() == EstadoTarea.EN_PROGRESO)
                && t.getFechaVencimiento().isBefore(ahora);
        return new TareaResponse(
                t.getId(),
                t.getTitulo(),
                t.getDescripcion(),
                t.getTipo(),
                t.getPrioridad(),
                t.getEstado(),
                t.getFechaVencimiento(),
                t.getFechaCompletada(),
                t.getRecordatorioEn(),
                vencida,
                t.getEntidadTipo(),
                t.getEntidadId(),
                t.getContacto() != null ? t.getContacto().getId() : null,
                t.getContacto() != null ? t.getContacto().getNombres() + " " + t.getContacto().getApellidos() : null,
                t.getEmpresa() != null ? t.getEmpresa().getId() : null,
                t.getEmpresa() != null ? t.getEmpresa().getRazonSocial() : null,
                t.getOportunidad() != null ? t.getOportunidad().getId() : null,
                t.getOportunidad() != null ? t.getOportunidad().getNombre() : null,
                t.getResponsable().getId(),
                t.getResponsable().getNombreCompleto(),
                t.getResultado(),
                t.isArchivado(),
                t.getFechaCreacion(),
                t.getFechaActualizacion()
        );
    }
}
