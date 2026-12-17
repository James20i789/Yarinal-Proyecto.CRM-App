package pe.yarinal.crm.service.automatizacion;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.automatizacion.AutomatizacionDtos.*;
import pe.yarinal.crm.dto.inventario.InventarioDtos.AlertaReabastecimientoResponse;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.automatizacion.EnvioCorreoLog;
import pe.yarinal.crm.entity.automatizacion.PlantillaCorreo;
import pe.yarinal.crm.entity.automatizacion.ReglaAutomatizacion;
import pe.yarinal.crm.entity.automatizacion.ReglaEjecucion;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.entity.facturacion.Factura;
import pe.yarinal.crm.entity.lead.LeadProspecto;
import pe.yarinal.crm.entity.pipeline.Oportunidad;
import pe.yarinal.crm.entity.tarea.Tarea;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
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
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;
import pe.yarinal.crm.service.inventario.InventarioService;
import pe.yarinal.crm.service.lead.EstadoHistorialService;

@Service
public class AutomatizacionService {

    private static final Pattern PATRON_VARIABLE = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*}}");

    private final PlantillaCorreoRepository plantillaRepository;
    private final ReglaAutomatizacionRepository reglaRepository;
    private final ReglaEjecucionRepository ejecucionRepository;
    private final EnvioCorreoLogRepository correoLogRepository;
    private final LeadProspectoRepository leadRepository;
    private final OportunidadRepository oportunidadRepository;
    private final FacturaRepository facturaRepository;
    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioService inventarioService;
    private final EstadoHistorialService estadoHistorialService;
    private final Clock clock;

    private boolean smtpEnabled;
    private String smtpHost;
    private int smtpPort;
    private String smtpFrom;

    @Autowired
    public AutomatizacionService(
            PlantillaCorreoRepository plantillaRepository,
            ReglaAutomatizacionRepository reglaRepository,
            ReglaEjecucionRepository ejecucionRepository,
            EnvioCorreoLogRepository correoLogRepository,
            LeadProspectoRepository leadRepository,
            OportunidadRepository oportunidadRepository,
            FacturaRepository facturaRepository,
            TareaRepository tareaRepository,
            UsuarioRepository usuarioRepository,
            InventarioService inventarioService,
            EstadoHistorialService estadoHistorialService,
            @Value("${app.smtp.enabled:false}") boolean smtpEnabled,
            @Value("${app.smtp.host:localhost}") String smtpHost,
            @Value("${app.smtp.port:25}") int smtpPort,
            @Value("${app.smtp.from:notificaciones@yarinal.pe}") String smtpFrom
    ) {
        this(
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
                Clock.systemUTC(),
                smtpEnabled,
                smtpHost,
                smtpPort,
                smtpFrom
        );
    }

    public AutomatizacionService(
            PlantillaCorreoRepository plantillaRepository,
            ReglaAutomatizacionRepository reglaRepository,
            ReglaEjecucionRepository ejecucionRepository,
            EnvioCorreoLogRepository correoLogRepository,
            LeadProspectoRepository leadRepository,
            OportunidadRepository oportunidadRepository,
            FacturaRepository facturaRepository,
            TareaRepository tareaRepository,
            UsuarioRepository usuarioRepository,
            InventarioService inventarioService,
            EstadoHistorialService estadoHistorialService,
            Clock clock,
            boolean smtpEnabled,
            String smtpHost,
            int smtpPort,
            String smtpFrom
    ) {
        this.plantillaRepository = plantillaRepository;
        this.reglaRepository = reglaRepository;
        this.ejecucionRepository = ejecucionRepository;
        this.correoLogRepository = correoLogRepository;
        this.leadRepository = leadRepository;
        this.oportunidadRepository = oportunidadRepository;
        this.facturaRepository = facturaRepository;
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
        this.inventarioService = inventarioService;
        this.estadoHistorialService = estadoHistorialService;
        this.clock = clock;
        this.smtpEnabled = smtpEnabled;
        this.smtpHost = smtpHost;
        this.smtpPort = smtpPort;
        this.smtpFrom = smtpFrom;
    }

    // ==================== PLANTILLAS DE CORREO ====================

    @Transactional(readOnly = true)
    public List<PlantillaCorreoResponse> listarPlantillas() {
        return plantillaRepository.findAllByOrderByCodigoAsc().stream()
                .map(this::toPlantillaResponse)
                .toList();
    }

    @Transactional
    public PlantillaCorreoResponse crearPlantilla(PlantillaCorreoRequest req) {
        String cod = req.codigo().trim().toUpperCase();
        if (plantillaRepository.existsByCodigoIgnoreCase(cod)) {
            throw new ConflictoNegocioException("Ya existe una plantilla con codigo '" + cod + "'.");
        }
        PlantillaCorreo p = new PlantillaCorreo();
        p.setCodigo(cod);
        p.setNombre(req.nombre().trim());
        p.setAsunto(req.asunto().trim());
        p.setCuerpo(req.cuerpo().trim());
        p.setVariables(req.variables() != null ? req.variables() : List.of());
        p.setActivo(req.activo());
        return toPlantillaResponse(plantillaRepository.save(p));
    }

    @Transactional
    public PlantillaCorreoResponse actualizarPlantilla(Long id, PlantillaCorreoRequest req) {
        PlantillaCorreo p = plantillaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la plantilla con id " + id + "."));
        p.setNombre(req.nombre().trim());
        p.setAsunto(req.asunto().trim());
        p.setCuerpo(req.cuerpo().trim());
        p.setVariables(req.variables() != null ? req.variables() : List.of());
        p.setActivo(req.activo());
        return toPlantillaResponse(plantillaRepository.save(p));
    }

    // ==================== REGLAS DE AUTOMATIZACION ====================

    @Transactional(readOnly = true)
    public List<ReglaAutomatizacionResponse> listarReglas() {
        return reglaRepository.findAllByOrderByIdAsc().stream()
                .map(this::toReglaResponse)
                .toList();
    }

    @Transactional
    public ReglaAutomatizacionResponse crearRegla(ReglaAutomatizacionRequest req) {
        String cod = req.codigo().trim().toUpperCase();
        if (reglaRepository.existsByCodigoIgnoreCase(cod)) {
            throw new ConflictoNegocioException("Ya existe una regla de automatizacion con codigo '" + cod + "'.");
        }
        ReglaAutomatizacion r = new ReglaAutomatizacion();
        r.setCodigo(cod);
        aplicarCamposRegla(r, req);
        ReglaAutomatizacion guardada = reglaRepository.save(r);
        return toReglaResponse(reglaRepository.findDetalleById(guardada.getId()).orElse(guardada));
    }

    @Transactional
    public ReglaAutomatizacionResponse actualizarRegla(Long id, ReglaAutomatizacionRequest req) {
        ReglaAutomatizacion r = reglaRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la regla con id " + id + "."));
        aplicarCamposRegla(r, req);
        reglaRepository.save(r);
        return toReglaResponse(r);
    }

    @Transactional
    public ReglaAutomatizacionResponse cambiarEstadoRegla(Long id, boolean activo) {
        ReglaAutomatizacion r = reglaRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la regla con id " + id + "."));
        r.setActivo(activo);
        reglaRepository.save(r);
        return toReglaResponse(r);
    }

    @Transactional
    public void eliminarRegla(Long id) {
        ReglaAutomatizacion r = reglaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la regla con id " + id + "."));
        if (!ejecucionRepository.findByReglaIdOrderByFechaEjecucionDescIdDesc(id).isEmpty()) {
            r.setActivo(false);
            reglaRepository.save(r);
            return;
        }
        reglaRepository.delete(r);
    }

    @Transactional(readOnly = true)
    public List<ReglaEjecucionResponse> listarEjecuciones(Long reglaId) {
        List<ReglaEjecucion> lista = reglaId != null
                ? ejecucionRepository.findByReglaIdOrderByFechaEjecucionDescIdDesc(reglaId)
                : ejecucionRepository.findTop100ByOrderByFechaEjecucionDescIdDesc();
        return lista.stream().map(this::toEjecucionResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<EnvioCorreoLogResponse> listarCorreosRegistrados() {
        return correoLogRepository.findTop100ByOrderByFechaRegistroDescIdDesc().stream()
                .map(this::toCorreoLogResponse)
                .toList();
    }

    // ==================== MOTOR IDEMPOTENTE DE EJECUCION ====================

    @Transactional
    public ResumenCicloAutomatizacionResponse ejecutarCicloProgramado() {
        Instant ahora = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        LocalDate hoyUtc = LocalDate.ofInstant(ahora, ZoneOffset.UTC);
        List<ReglaAutomatizacion> activas = reglaRepository.findByActivoTrueOrderByIdAsc();

        ContadoresCiclo cont = new ContadoresCiclo();
        cont.reglasEvaluadas = activas.size();

        for (ReglaAutomatizacion regla : activas) {
            switch (regla.getDisparador()) {
                case LEAD_NUEVO -> evaluarReglaLeadsNuevos(regla, ahora, cont);
                case OPORTUNIDAD_INACTIVA -> evaluarReglaOportunidadesInactivas(regla, ahora, cont);
                case STOCK_BAJO -> evaluarReglaStockBajo(regla, ahora, hoyUtc, cont);
                case FACTURA_VENCIDA -> evaluarReglaFacturasVencidas(regla, ahora, hoyUtc, cont);
            }
        }

        return new ResumenCicloAutomatizacionResponse(
                cont.reglasEvaluadas,
                cont.nuevasEjecuciones,
                cont.omitidas,
                cont.tareasGeneradas,
                cont.correosRegistrados,
                ahora
        );
    }

    private void evaluarReglaLeadsNuevos(ReglaAutomatizacion regla, Instant ahora, ContadoresCiclo cont) {
        int scoreMin = extraerEntero(regla.getCondiciones(), "scoreMinimo", 0);
        String fuenteReq = extraerTexto(regla.getCondiciones(), "fuente");

        List<LeadProspecto> leads = leadRepository.findByArchivadoFalseAndFusionadoEnIsNull();
        for (LeadProspecto lead : leads) {
            if (lead.getEstado() != EstadoLead.NUEVO) continue;
            if (lead.getScore() < scoreMin) continue;
            if (fuenteReq != null && !fuenteReq.equalsIgnoreCase(lead.getFuente().name())) continue;

            String claveIdemp = "REG:" + regla.getId() + ":LEAD:" + lead.getId();
            if (ejecucionRepository.existsByClaveIdemp(claveIdemp)) {
                cont.omitidas++;
                continue;
            }

            Usuario responsable = lead.getPropietario();
            String usernameAsignar = extraerTexto(regla.getAcciones(), "asignarUsername");
            if (responsable == null) {
                responsable = resolverUsuarioPorUsernameOFallback(usernameAsignar);
                if (responsable != null) {
                    lead.setPropietario(responsable);
                    leadRepository.save(lead);
                }
            }
            if (responsable == null) {
                responsable = resolverUsuarioPorUsernameOFallback("admin");
            }

            StringBuilder detalle = new StringBuilder("Lead NUEVO procesado");
            if (extraerBooleano(regla.getAcciones(), "crearTarea", true) && responsable != null) {
                String titulo = extraerTextoODefault(regla.getAcciones(), "tituloTarea", "Contactar nuevo lead");
                PrioridadTarea prio = parsearPrioridadTarea(extraerTexto(regla.getAcciones(), "prioridadTarea"));
                crearTareaAutomatica(
                        titulo + ": " + lead.getNombres() + " " + lead.getApellidos(),
                        "Generada por regla " + regla.getCodigo(),
                        prio,
                        ahora.plus(Duration.ofHours(24)),
                        EntidadActividad.LEAD,
                        lead.getId(),
                        null,
                        null,
                        null,
                        responsable
                );
                cont.tareasGeneradas++;
                detalle.append("; tarea asignada a ").append(responsable.getUsername());
            }

            ReglaEjecucion ejec = guardarEjecucion(regla, claveIdemp, "LEAD", lead.getId(), detalle.toString(), ahora);
            cont.nuevasEjecuciones++;

            if (extraerBooleano(regla.getAcciones(), "enviarCorreo", true) && regla.getPlantilla() != null) {
                String dest = lead.getEmail() != null && !lead.getEmail().isBlank()
                        ? lead.getEmail()
                        : (responsable != null ? responsable.getEmail() : "comercial@yarinal.pe");
                Map<String, String> vars = Map.of(
                        "nombre", (lead.getNombres() + " " + lead.getApellidos()).trim(),
                        "fuente", lead.getFuente().name(),
                        "empresa", lead.getEmpresaNombre() != null ? lead.getEmpresaNombre() : ""
                );
                registrarYEnviarCorreoIndividual(ejec, regla.getPlantilla(), dest, vars, ahora);
                cont.correosRegistrados++;
            }
        }
    }

    private void evaluarReglaOportunidadesInactivas(ReglaAutomatizacion regla, Instant ahora, ContadoresCiclo cont) {
        int diasInactividad = extraerEntero(regla.getCondiciones(), "diasInactividad", 7);

        for (Oportunidad op : oportunidadRepository.findAll()) {
            if (op.isArchivado() || op.getEstado() != EstadoOportunidad.ABIERTA) continue;

            Instant ref = op.getUltimaActividadEn() != null ? op.getUltimaActividadEn() : op.getFechaCreacion();
            if (ref == null) continue;
            long dias = Duration.between(ref, ahora).toDays();
            if (dias < diasInactividad) continue;

            String claveIdemp = "REG:" + regla.getId() + ":OP_INACT:" + op.getId() + ":" + ref.getEpochSecond();
            if (ejecucionRepository.existsByClaveIdemp(claveIdemp)) {
                cont.omitidas++;
                continue;
            }

            Oportunidad opDet = oportunidadRepository.findDetalleById(op.getId()).orElse(op);
            Usuario responsable = opDet.getPropietario() != null
                    ? opDet.getPropietario()
                    : resolverUsuarioPorUsernameOFallback("gerente");

            String detalle = "Oportunidad inactiva por " + dias + " dias";
            if (extraerBooleano(regla.getAcciones(), "crearTarea", true) && responsable != null) {
                String titulo = extraerTextoODefault(regla.getAcciones(), "tituloTarea", "Reactivar oportunidad inactiva");
                PrioridadTarea prio = parsearPrioridadTarea(extraerTexto(regla.getAcciones(), "prioridadTarea"));
                crearTareaAutomatica(
                        titulo + ": " + opDet.getNombre(),
                        "Sin actividad registrada durante " + dias + " dias (regla " + regla.getCodigo() + ")",
                        prio,
                        ahora.plus(Duration.ofHours(12)),
                        EntidadActividad.OPORTUNIDAD,
                        opDet.getId(),
                        opDet.getContacto(),
                        opDet.getEmpresa(),
                        opDet,
                        responsable
                );
                cont.tareasGeneradas++;
            }

            ReglaEjecucion ejec = guardarEjecucion(regla, claveIdemp, "OPORTUNIDAD", opDet.getId(), detalle, ahora);
            cont.nuevasEjecuciones++;

            if (extraerBooleano(regla.getAcciones(), "enviarCorreo", true)
                    && regla.getPlantilla() != null
                    && responsable != null) {
                Map<String, String> vars = Map.of(
                        "nombre", opDet.getNombre(),
                        "dias", String.valueOf(dias),
                        "monto", opDet.getMoneda() + " " + opDet.getMonto().toPlainString()
                );
                registrarYEnviarCorreoIndividual(ejec, regla.getPlantilla(), responsable.getEmail(), vars, ahora);
                cont.correosRegistrados++;
            }
        }
    }

    private void evaluarReglaStockBajo(
            ReglaAutomatizacion regla,
            Instant ahora,
            LocalDate hoyUtc,
            ContadoresCiclo cont
    ) {
        List<AlertaReabastecimientoResponse> alertas = inventarioService.listarAlertasReabastecimiento(true);
        String userResp = extraerTextoODefault(regla.getAcciones(), "responsableUsername", "compras");
        Usuario responsable = resolverUsuarioPorUsernameOFallback(userResp);

        for (AlertaReabastecimientoResponse al : alertas) {
            String claveIdemp = "REG:" + regla.getId() + ":REAB:" + al.reglaId() + ":" + hoyUtc;
            if (ejecucionRepository.existsByClaveIdemp(claveIdemp)) {
                cont.omitidas++;
                continue;
            }

            String detalle = "Alerta stock bajo SKU " + al.sku() + " en " + al.almacenNombre()
                    + " (disp=" + al.stockDisponible() + ", min=" + al.stockMinimo() + ")";
            if (extraerBooleano(regla.getAcciones(), "crearTarea", true) && responsable != null) {
                String titulo = extraerTextoODefault(regla.getAcciones(), "tituloTarea", "Reposicion por stock bajo");
                PrioridadTarea prio = parsearPrioridadTarea(extraerTexto(regla.getAcciones(), "prioridadTarea"));
                crearTareaAutomatica(
                        titulo + " [" + al.sku() + "]",
                        detalle + ". Sugerencia de compra: " + al.cantidadReorden(),
                        prio,
                        ahora.plus(Duration.ofHours(24)),
                        null,
                        null,
                        null,
                        null,
                        null,
                        responsable
                );
                cont.tareasGeneradas++;
            }

            ReglaEjecucion ejec = guardarEjecucion(regla, claveIdemp, "REGLA_REABASTECIMIENTO", al.reglaId(), detalle, ahora);
            cont.nuevasEjecuciones++;

            if (extraerBooleano(regla.getAcciones(), "enviarCorreo", true)
                    && regla.getPlantilla() != null
                    && responsable != null) {
                Map<String, String> vars = new HashMap<>();
                vars.put("almacen", al.almacenNombre());
                vars.put("sku", al.sku());
                vars.put("disponible", al.stockDisponible().toPlainString());
                vars.put("minimo", al.stockMinimo().toPlainString());
                vars.put("reorden", al.cantidadReorden().toPlainString());
                registrarYEnviarCorreoIndividual(ejec, regla.getPlantilla(), responsable.getEmail(), vars, ahora);
                cont.correosRegistrados++;
            }
        }
    }

    private void evaluarReglaFacturasVencidas(
            ReglaAutomatizacion regla,
            Instant ahora,
            LocalDate hoyUtc,
            ContadoresCiclo cont
    ) {
        List<Factura> abiertas = facturaRepository.findByEstadoInAndSaldoGreaterThanOrderByFechaVencimientoAsc(
                List.of(EstadoFactura.EMITIDA, EstadoFactura.PAGADA_PARCIAL, EstadoFactura.VENCIDA),
                BigDecimal.ZERO
        );
        String userResp = extraerTextoODefault(regla.getAcciones(), "responsableUsername", "gerente");
        Usuario responsable = resolverUsuarioPorUsernameOFallback(userResp);

        for (Factura f : abiertas) {
            if (!f.getFechaVencimiento().isBefore(hoyUtc)) continue;

            String claveIdemp = "REG:" + regla.getId() + ":FAC_VENC:" + f.getId();
            if (ejecucionRepository.existsByClaveIdemp(claveIdemp)) {
                cont.omitidas++;
                continue;
            }

            if (f.getEstado() != EstadoFactura.VENCIDA) {
                EstadoFactura ant = f.getEstado();
                f.setEstado(EstadoFactura.VENCIDA);
                facturaRepository.save(f);
                estadoHistorialService.registrarTransicion(
                        EntidadEstadoHistorial.FACTURA, f.getId(), ant.name(), EstadoFactura.VENCIDA.name(),
                        "Marcada como VENCIDA por regla " + regla.getCodigo()
                );
            }

            String cliente = f.getEmpresa() != null
                    ? f.getEmpresa().getRazonSocial()
                    : (f.getContacto() != null
                            ? (f.getContacto().getNombres() + " " + f.getContacto().getApellidos()).trim()
                            : "Cliente");

            String detalle = "Comprobante vencido " + f.getCodigoDocumento() + " saldo " + f.getMoneda() + " " + f.getSaldo();
            if (extraerBooleano(regla.getAcciones(), "crearTarea", true) && responsable != null) {
                String titulo = extraerTextoODefault(regla.getAcciones(), "tituloTarea", "Cobranza comprobante vencido");
                PrioridadTarea prio = parsearPrioridadTarea(extraerTexto(regla.getAcciones(), "prioridadTarea"));
                crearTareaAutomatica(
                        titulo + ": " + f.getCodigoDocumento(),
                        detalle,
                        prio,
                        ahora.plus(Duration.ofHours(24)),
                        EntidadActividad.PEDIDO,
                        f.getPedido().getId(),
                        f.getContacto(),
                        f.getEmpresa(),
                        null,
                        responsable
                );
                cont.tareasGeneradas++;
            }

            ReglaEjecucion ejec = guardarEjecucion(regla, claveIdemp, "FACTURA", f.getId(), detalle, ahora);
            cont.nuevasEjecuciones++;

            if (extraerBooleano(regla.getAcciones(), "enviarCorreo", true) && regla.getPlantilla() != null) {
                String dest = f.getEmpresa() != null && f.getEmpresa().getEmail() != null && !f.getEmpresa().getEmail().isBlank()
                        ? f.getEmpresa().getEmail()
                        : (responsable != null ? responsable.getEmail() : "cobranza@yarinal.pe");
                Map<String, String> vars = Map.of(
                        "cliente", cliente,
                        "codigo", f.getCodigoDocumento(),
                        "saldo", f.getMoneda() + " " + f.getSaldo().toPlainString(),
                        "vencimiento", f.getFechaVencimiento().toString()
                );
                registrarYEnviarCorreoIndividual(ejec, regla.getPlantilla(), dest, vars, ahora);
                cont.correosRegistrados++;
            }
        }
    }

    public EnvioCorreoLogResponse registrarYEnviarCorreoIndividual(
            ReglaEjecucion ejecucion,
            PlantillaCorreo plantilla,
            String destinatario,
            Map<String, String> variables,
            Instant marcaTiempo
    ) {
        if (destinatario == null || destinatario.isBlank()) {
            throw new SolicitudInvalidaException("El destinatario del correo es obligatorio.");
        }
        String destLimpio = destinatario.trim();
        if (destLimpio.contains(",") || destLimpio.contains(";")) {
            throw new SolicitudInvalidaException(
                    "Prohibido el envio masivo de correos: solo se permite un destinatario individual por mensaje."
            );
        }

        String asunto = renderizarPlantilla(plantilla.getAsunto(), variables);
        String cuerpo = renderizarPlantilla(plantilla.getCuerpo(), variables);

        EstadoEnvioCorreo estadoEnvio = EstadoEnvioCorreo.REGISTRADO_LOCAL;
        String detalleSmtp = "SMTP opcional deshabilitado; notificacion registrada en bitacora";

        if (smtpEnabled) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(smtpHost, smtpPort), 2500);
                socket.setSoTimeout(2500);
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
                    reader.readLine();
                    enviarComandoSmtp(writer, reader, "HELO yarinal.local");
                    enviarComandoSmtp(writer, reader, "MAIL FROM:<" + smtpFrom + ">");
                    enviarComandoSmtp(writer, reader, "RCPT TO:<" + destLimpio + ">");
                    enviarComandoSmtp(writer, reader, "DATA");
                    writer.write("Subject: " + asunto + "\r\nFrom: " + smtpFrom + "\r\nTo: " + destLimpio + "\r\n\r\n" + cuerpo + "\r\n.\r\n");
                    writer.flush();
                    String respData = reader.readLine();
                    enviarComandoSmtp(writer, reader, "QUIT");
                    estadoEnvio = EstadoEnvioCorreo.ENVIADO_SMTP;
                    detalleSmtp = "Entregado a servidor SMTP (" + (respData != null ? respData : "250 OK") + ")";
                }
            } catch (Exception ex) {
                estadoEnvio = EstadoEnvioCorreo.ERROR_SMTP;
                String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                detalleSmtp = "Fallo conexion SMTP (" + smtpHost + ":" + smtpPort + "): "
                        + (msg.length() > 380 ? msg.substring(0, 380) : msg);
            }
        }

        EnvioCorreoLog log = new EnvioCorreoLog();
        log.setReglaEjecucion(ejecucion);
        log.setPlantilla(plantilla);
        log.setDestinatario(destLimpio);
        log.setAsuntoRenderizado(asunto.length() > 250 ? asunto.substring(0, 250) : asunto);
        log.setCuerpoRenderizado(cuerpo.length() > 4000 ? cuerpo.substring(0, 4000) : cuerpo);
        log.setEstadoEnvio(estadoEnvio);
        log.setDetalleSmtp(detalleSmtp);
        log.setFechaRegistro(marcaTiempo != null ? marcaTiempo : Instant.now(clock).truncatedTo(ChronoUnit.MICROS));

        return toCorreoLogResponse(correoLogRepository.save(log));
    }

    public static String renderizarPlantilla(String textoBase, Map<String, String> variables) {
        if (textoBase == null || textoBase.isEmpty()) return "";
        Map<String, String> mapa = variables != null ? variables : Map.of();
        Matcher matcher = PATRON_VARIABLE.matcher(textoBase);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String clave = matcher.group(1);
            String reemplazo = mapa.getOrDefault(clave, "");
            matcher.appendReplacement(sb, Matcher.quoteReplacement(reemplazo != null ? reemplazo : ""));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private void enviarComandoSmtp(BufferedWriter writer, BufferedReader reader, String cmd) throws Exception {
        writer.write(cmd + "\r\n");
        writer.flush();
        reader.readLine();
    }

    private ReglaEjecucion guardarEjecucion(
            ReglaAutomatizacion regla,
            String claveIdemp,
            String entidadTipo,
            Long entidadId,
            String detalle,
            Instant ahora
    ) {
        ReglaEjecucion ej = new ReglaEjecucion();
        ej.setRegla(regla);
        ej.setClaveIdemp(claveIdemp);
        ej.setEntidadTipo(entidadTipo);
        ej.setEntidadId(entidadId);
        ej.setResultado(ResultadoEjecucionRegla.EXITOSA);
        ej.setDetalle(detalle);
        ej.setFechaEjecucion(ahora);
        return ejecucionRepository.save(ej);
    }

    private void crearTareaAutomatica(
            String titulo,
            String descripcion,
            PrioridadTarea prioridad,
            Instant vencimiento,
            EntidadActividad entidadTipo,
            Long entidadId,
            pe.yarinal.crm.entity.crm.Contacto contacto,
            pe.yarinal.crm.entity.crm.Empresa empresa,
            Oportunidad oportunidad,
            Usuario responsable
    ) {
        Tarea t = new Tarea();
        t.setTitulo(titulo.length() > 200 ? titulo.substring(0, 200) : titulo);
        t.setDescripcion(descripcion);
        t.setTipo(TipoTarea.SEGUIMIENTO);
        t.setPrioridad(prioridad);
        t.setEstado(EstadoTarea.PENDIENTE);
        t.setFechaVencimiento(vencimiento);
        t.setEntidadTipo(entidadTipo);
        t.setEntidadId(entidadId);
        t.setContacto(contacto);
        t.setEmpresa(empresa);
        t.setOportunidad(oportunidad);
        t.setResponsable(responsable);
        tareaRepository.save(t);
    }

    private Usuario resolverUsuarioPorUsernameOFallback(String username) {
        if (username != null && !username.isBlank()) {
            var encontrado = usuarioRepository.findConRolesYPermisosByUsernameIgnoreCase(username.trim());
            if (encontrado.isPresent() && encontrado.get().isActivo()) {
                return encontrado.get();
            }
        }
        return usuarioRepository.findAll().stream()
                .filter(Usuario::isActivo)
                .findFirst()
                .orElse(null);
    }

    private void aplicarCamposRegla(ReglaAutomatizacion r, ReglaAutomatizacionRequest req) {
        r.setNombre(req.nombre().trim());
        r.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(req.descripcion()));
        r.setDisparador(req.disparador());
        r.setCondiciones(req.condiciones() != null ? req.condiciones() : Map.of());
        r.setAcciones(req.acciones());
        r.setActivo(req.activo());
        if (req.plantillaId() != null) {
            PlantillaCorreo p = plantillaRepository.findById(req.plantillaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la plantilla " + req.plantillaId() + "."));
            r.setPlantilla(p);
        } else {
            r.setPlantilla(null);
        }
    }

    private static int extraerEntero(Map<String, Object> mapa, String clave, int defecto) {
        if (mapa == null || !mapa.containsKey(clave) || mapa.get(clave) == null) return defecto;
        Object val = mapa.get(clave);
        if (val instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(val.toString());
        } catch (NumberFormatException ex) {
            return defecto;
        }
    }

    private static boolean extraerBooleano(Map<String, Object> mapa, String clave, boolean defecto) {
        if (mapa == null || !mapa.containsKey(clave) || mapa.get(clave) == null) return defecto;
        Object val = mapa.get(clave);
        if (val instanceof Boolean b) return b;
        return Boolean.parseBoolean(val.toString());
    }

    private static String extraerTexto(Map<String, Object> mapa, String clave) {
        if (mapa == null || !mapa.containsKey(clave) || mapa.get(clave) == null) return null;
        String s = mapa.get(clave).toString().trim();
        return s.isEmpty() ? null : s;
    }

    private static String extraerTextoODefault(Map<String, Object> mapa, String clave, String defecto) {
        String s = extraerTexto(mapa, clave);
        return s != null ? s : defecto;
    }

    private static PrioridadTarea parsearPrioridadTarea(String valor) {
        if (valor == null) return PrioridadTarea.ALTA;
        try {
            return PrioridadTarea.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return PrioridadTarea.ALTA;
        }
    }

    private PlantillaCorreoResponse toPlantillaResponse(PlantillaCorreo p) {
        return new PlantillaCorreoResponse(
                p.getId(),
                p.getCodigo(),
                p.getNombre(),
                p.getAsunto(),
                p.getCuerpo(),
                p.getVariables(),
                p.isActivo(),
                p.getFechaActualizacion()
        );
    }

    private ReglaAutomatizacionResponse toReglaResponse(ReglaAutomatizacion r) {
        return new ReglaAutomatizacionResponse(
                r.getId(),
                r.getCodigo(),
                r.getNombre(),
                r.getDescripcion(),
                r.getDisparador(),
                r.getCondiciones(),
                r.getAcciones(),
                r.getPlantilla() != null ? r.getPlantilla().getId() : null,
                r.getPlantilla() != null ? r.getPlantilla().getCodigo() : null,
                r.isActivo(),
                r.getFechaActualizacion()
        );
    }

    private ReglaEjecucionResponse toEjecucionResponse(ReglaEjecucion e) {
        return new ReglaEjecucionResponse(
                e.getId(),
                e.getRegla().getId(),
                e.getRegla().getCodigo(),
                e.getRegla().getNombre(),
                e.getClaveIdemp(),
                e.getEntidadTipo(),
                e.getEntidadId(),
                e.getResultado(),
                e.getDetalle(),
                e.getFechaEjecucion()
        );
    }

    private EnvioCorreoLogResponse toCorreoLogResponse(EnvioCorreoLog c) {
        return new EnvioCorreoLogResponse(
                c.getId(),
                c.getReglaEjecucion() != null ? c.getReglaEjecucion().getId() : null,
                c.getPlantilla() != null ? c.getPlantilla().getId() : null,
                c.getPlantilla() != null ? c.getPlantilla().getCodigo() : null,
                c.getDestinatario(),
                c.getAsuntoRenderizado(),
                c.getCuerpoRenderizado(),
                c.getEstadoEnvio(),
                c.getDetalleSmtp(),
                c.getFechaRegistro()
        );
    }

    private static final class ContadoresCiclo {
        int reglasEvaluadas;
        int nuevasEjecuciones;
        int omitidas;
        int tareasGeneradas;
        int correosRegistrados;
    }
}
