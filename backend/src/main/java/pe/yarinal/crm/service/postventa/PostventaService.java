package pe.yarinal.crm.service.postventa;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.postventa.PostventaDtos.*;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.entity.postventa.Ticket;
import pe.yarinal.crm.entity.venta.Pedido;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.postventa.TicketRepository;
import pe.yarinal.crm.repository.venta.PedidoRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.crm.LineaTiempoCrmService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;
import pe.yarinal.crm.service.lead.EstadoHistorialService;

@Service
public class PostventaService {

    private final TicketRepository ticketRepository;
    private final ContactoRepository contactoRepository;
    private final EmpresaRepository empresaRepository;
    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final NumeracionDocumentoService numeracionService;
    private final EstadoHistorialService estadoHistorialService;
    private final LineaTiempoCrmService lineaTiempoService;
    private final Clock clock;

    @Autowired
    public PostventaService(
            TicketRepository ticketRepository,
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            PedidoRepository pedidoRepository,
            UsuarioRepository usuarioRepository,
            NumeracionDocumentoService numeracionService,
            EstadoHistorialService estadoHistorialService,
            LineaTiempoCrmService lineaTiempoService
    ) {
        this(
                ticketRepository,
                contactoRepository,
                empresaRepository,
                pedidoRepository,
                usuarioRepository,
                numeracionService,
                estadoHistorialService,
                lineaTiempoService,
                Clock.systemUTC()
        );
    }

    public PostventaService(
            TicketRepository ticketRepository,
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            PedidoRepository pedidoRepository,
            UsuarioRepository usuarioRepository,
            NumeracionDocumentoService numeracionService,
            EstadoHistorialService estadoHistorialService,
            LineaTiempoCrmService lineaTiempoService,
            Clock clock
    ) {
        this.ticketRepository = ticketRepository;
        this.contactoRepository = contactoRepository;
        this.empresaRepository = empresaRepository;
        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.numeracionService = numeracionService;
        this.estadoHistorialService = estadoHistorialService;
        this.lineaTiempoService = lineaTiempoService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> listarTickets(EstadoTicket estado) {
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        List<Ticket> lista = estado != null
                ? ticketRepository.findByEstadoOrderByLimiteResolucionAsc(estado)
                : ticketRepository.findAllByOrderByFechaCreacionDescIdDesc();
        return lista.stream()
                .filter(t -> restringido == null || perteneceACarteraVendedor(t, restringido))
                .map(this::toTicketResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse obtenerTicket(Long id) {
        Ticket t = ticketRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el ticket con id " + id + "."));
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        if (restringido != null && !perteneceACarteraVendedor(t, restringido)) {
            throw new AccessDeniedException("Solo puede acceder a tickets vinculados a su propia cartera.");
        }
        return toTicketResponse(t);
    }

    @Transactional
    public TicketResponse crearTicket(TicketRequest req) {
        if (req.contactoId() == null && req.empresaId() == null && req.pedidoId() == null) {
            throw new SolicitudInvalidaException("El ticket debe vincularse al menos a un contacto, empresa o pedido.");
        }

        Instant ahora = ahoraMicros();
        PoliticaSla politica = resolverPoliticaSla(req.prioridad());
        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.TKT, "TKT01");

        Ticket t = new Ticket();
        t.setSerie(num.serie());
        t.setNumero(num.correlativo());
        t.setCodigoDocumento(num.codigoFormateado());
        t.setAsunto(req.asunto().trim());
        t.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(req.descripcion()));
        t.setCategoria(req.categoria() != null && !req.categoria().isBlank()
                ? req.categoria().trim().toUpperCase()
                : "SOPORTE_TECNICO");
        t.setPrioridad(req.prioridad());
        t.setEstado(EstadoTicket.ABIERTO);
        t.setLimiteRespuesta(ahora.plus(politica.tiempoRespuesta()));
        t.setLimiteResolucion(ahora.plus(politica.tiempoResolucion()));
        t.setSlaPausaSegundos(0L);

        if (req.pedidoId() != null) {
            Pedido p = pedidoRepository.findDetalleById(req.pedidoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido con id " + req.pedidoId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    p.getPropietario() != null ? p.getPropietario().getId() : null
            );
            t.setPedido(p);
            if (req.contactoId() == null && p.getContacto() != null) {
                t.setContacto(p.getContacto());
            }
            if (req.empresaId() == null && p.getEmpresa() != null) {
                t.setEmpresa(p.getEmpresa());
            }
        }

        if (req.contactoId() != null) {
            Contacto c = contactoRepository.findById(req.contactoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto con id " + req.contactoId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    c.getPropietario() != null ? c.getPropietario().getId() : null
            );
            t.setContacto(c);
        }
        if (req.empresaId() != null) {
            Empresa e = empresaRepository.findById(req.empresaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa con id " + req.empresaId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    e.getPropietario() != null ? e.getPropietario().getId() : null
            );
            t.setEmpresa(e);
        }

        if (req.responsableId() != null) {
            Usuario resp = usuarioRepository.findById(req.responsableId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario responsable con id " + req.responsableId() + "."));
            t.setResponsable(resp);
        } else {
            UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);
            if (actual != null) {
                usuarioRepository.findById(actual.id()).ifPresent(t::setResponsable);
            }
        }

        Ticket guardado = ticketRepository.save(t);

        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.TICKET, guardado.getId(), null, EstadoTicket.ABIERTO.name(),
                "Apertura de ticket " + guardado.getCodigoDocumento()
        );

        lineaTiempoService.registrarEvento(
                TipoActividad.SISTEMA,
                EntidadActividad.TICKET,
                guardado.getId(),
                guardado.getContacto() != null ? guardado.getContacto().getId() : null,
                guardado.getEmpresa() != null ? guardado.getEmpresa().getId() : null,
                "Ticket creado: " + guardado.getCodigoDocumento() + " [" + guardado.getPrioridad() + "] - " + guardado.getAsunto(),
                guardado.getDescripcion(),
                Map.of(
                        "codigoTicket", guardado.getCodigoDocumento(),
                        "estado", EstadoTicket.ABIERTO.name(),
                        "prioridad", guardado.getPrioridad().name()
                )
        );

        return obtenerTicket(guardado.getId());
    }

    @Transactional
    public TicketResponse actualizarTicket(Long id, TicketRequest req) {
        Ticket t = ticketRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el ticket con id " + id + "."));
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        if (restringido != null && !perteneceACarteraVendedor(t, restringido)) {
            throw new AccessDeniedException("Solo puede modificar tickets vinculados a su propia cartera.");
        }
        if (t.getEstado() == EstadoTicket.CERRADO) {
            throw new ConflictoNegocioException("No se puede modificar un ticket cerrado.");
        }

        t.setAsunto(req.asunto().trim());
        t.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(req.descripcion()));
        if (req.categoria() != null && !req.categoria().isBlank()) {
            t.setCategoria(req.categoria().trim().toUpperCase());
        }
        if (req.responsableId() != null) {
            Usuario resp = usuarioRepository.findById(req.responsableId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario responsable con id " + req.responsableId() + "."));
            t.setResponsable(resp);
        }
        ticketRepository.save(t);
        return obtenerTicket(t.getId());
    }

    @Transactional
    public TicketResponse cambiarEstado(Long id, CambioEstadoTicketRequest req) {
        Ticket t = ticketRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el ticket con id " + id + "."));
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        if (restringido != null && !perteneceACarteraVendedor(t, restringido)) {
            throw new AccessDeniedException("Solo puede cambiar estado de tickets vinculados a su propia cartera.");
        }

        EstadoTicket actual = t.getEstado();
        EstadoTicket destino = req.estado();

        boolean transicionValida = switch (actual) {
            case ABIERTO -> destino == EstadoTicket.EN_PROCESO;
            case EN_PROCESO -> destino == EstadoTicket.ESPERANDO_CLIENTE || destino == EstadoTicket.RESUELTO;
            case ESPERANDO_CLIENTE -> destino == EstadoTicket.EN_PROCESO;
            case RESUELTO -> destino == EstadoTicket.EN_PROCESO || destino == EstadoTicket.CERRADO;
            case CERRADO -> false;
        };

        if (!transicionValida) {
            throw new ConflictoNegocioException(
                    "Transicion de estado de ticket no permitida: " + actual + " -> " + destino + "."
            );
        }

        Instant ahora = ahoraMicros();

        if (actual == EstadoTicket.ABIERTO && destino == EstadoTicket.EN_PROCESO && t.getPrimeraRespuestaEn() == null) {
            t.setPrimeraRespuestaEn(ahora);
        }

        if (destino == EstadoTicket.ESPERANDO_CLIENTE) {
            t.setSlaPausadoDesde(ahora);
        } else if (actual == EstadoTicket.ESPERANDO_CLIENTE && t.getSlaPausadoDesde() != null) {
            long segundosPausa = Math.max(0L, Duration.between(t.getSlaPausadoDesde(), ahora).getSeconds());
            t.setSlaPausaSegundos(t.getSlaPausaSegundos() + segundosPausa);
            t.setLimiteResolucion(t.getLimiteResolucion().plusSeconds(segundosPausa));
            if (t.getPrimeraRespuestaEn() == null) {
                t.setLimiteRespuesta(t.getLimiteRespuesta().plusSeconds(segundosPausa));
            }
            t.setSlaPausadoDesde(null);
        }

        if (destino == EstadoTicket.RESUELTO) {
            t.setResueltoEn(ahora);
            t.setResolucionDetalle(NormalizacionCrmUtils.limpiarOpcional(req.comentario()));
        } else if (actual == EstadoTicket.RESUELTO && destino == EstadoTicket.EN_PROCESO) {
            t.setResueltoEn(null);
        } else if (destino == EstadoTicket.CERRADO) {
            t.setCerradoEn(ahora);
        }

        t.setEstado(destino);
        ticketRepository.save(t);

        String comentarioLimpio = NormalizacionCrmUtils.limpiarOpcional(req.comentario());
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.TICKET, t.getId(), actual.name(), destino.name(), comentarioLimpio
        );

        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ESTADO,
                EntidadActividad.TICKET,
                t.getId(),
                t.getContacto() != null ? t.getContacto().getId() : null,
                t.getEmpresa() != null ? t.getEmpresa().getId() : null,
                "Ticket " + t.getCodigoDocumento() + ": " + actual + " -> " + destino,
                comentarioLimpio,
                Map.of(
                        "codigoTicket", t.getCodigoDocumento(),
                        "estadoAnterior", actual.name(),
                        "estadoNuevo", destino.name(),
                        "slaPausaSegundos", t.getSlaPausaSegundos()
                )
        );

        return obtenerTicket(t.getId());
    }

    private boolean perteneceACarteraVendedor(Ticket t, Long vendedorId) {
        if (t == null || vendedorId == null) {
            return false;
        }
        if (t.getPedido() != null && t.getPedido().getPropietario() != null
                && vendedorId.equals(t.getPedido().getPropietario().getId())) {
            return true;
        }
        if (t.getContacto() != null && t.getContacto().getPropietario() != null
                && vendedorId.equals(t.getContacto().getPropietario().getId())) {
            return true;
        }
        if (t.getEmpresa() != null && t.getEmpresa().getPropietario() != null
                && vendedorId.equals(t.getEmpresa().getPropietario().getId())) {
            return true;
        }
        return t.getResponsable() != null && vendedorId.equals(t.getResponsable().getId());
    }

    private Instant ahoraMicros() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    public static PoliticaSla resolverPoliticaSla(PrioridadTicket prioridad) {
        return switch (prioridad) {
            case CRITICA -> new PoliticaSla(Duration.ofHours(1), Duration.ofHours(4));
            case ALTA -> new PoliticaSla(Duration.ofHours(2), Duration.ofHours(12));
            case MEDIA -> new PoliticaSla(Duration.ofHours(4), Duration.ofHours(24));
            case BAJA -> new PoliticaSla(Duration.ofHours(8), Duration.ofHours(48));
        };
    }

    public record PoliticaSla(Duration tiempoRespuesta, Duration tiempoResolucion) {
    }

    private TicketResponse toTicketResponse(Ticket t) {
        Instant refEvaluacion = t.getSlaPausadoDesde() != null ? t.getSlaPausadoDesde() : ahoraMicros();
        boolean respVencida = t.getPrimeraRespuestaEn() != null
                ? t.getPrimeraRespuestaEn().isAfter(t.getLimiteRespuesta())
                : refEvaluacion.isAfter(t.getLimiteRespuesta());
        boolean resolVencida = t.getResueltoEn() != null
                ? t.getResueltoEn().isAfter(t.getLimiteResolucion())
                : (t.getEstado() != EstadoTicket.CERRADO && refEvaluacion.isAfter(t.getLimiteResolucion()));

        return new TicketResponse(
                t.getId(),
                t.getCodigoDocumento(),
                t.getAsunto(),
                t.getDescripcion(),
                t.getCategoria(),
                t.getPrioridad(),
                t.getEstado(),
                t.getContacto() != null ? t.getContacto().getId() : null,
                t.getContacto() != null ? (t.getContacto().getNombres() + " " + t.getContacto().getApellidos()).trim() : null,
                t.getEmpresa() != null ? t.getEmpresa().getId() : null,
                t.getEmpresa() != null ? t.getEmpresa().getRazonSocial() : null,
                t.getPedido() != null ? t.getPedido().getId() : null,
                t.getPedido() != null ? t.getPedido().getCodigoDocumento() : null,
                t.getResponsable() != null ? t.getResponsable().getId() : null,
                t.getResponsable() != null ? t.getResponsable().getNombreCompleto() : null,
                t.getLimiteRespuesta(),
                t.getLimiteResolucion(),
                t.getPrimeraRespuestaEn(),
                t.getResueltoEn(),
                t.getCerradoEn(),
                t.getSlaPausadoDesde() != null,
                t.getSlaPausadoDesde(),
                t.getSlaPausaSegundos(),
                respVencida,
                resolVencida,
                t.getResolucionDetalle(),
                t.getFechaCreacion()
        );
    }
}
