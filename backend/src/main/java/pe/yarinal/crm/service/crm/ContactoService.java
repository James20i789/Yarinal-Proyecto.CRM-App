package pe.yarinal.crm.service.crm;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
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
import pe.yarinal.crm.dto.crm.request.CambioCicloVidaRequest;
import pe.yarinal.crm.dto.crm.request.ConsentimientoRequest;
import pe.yarinal.crm.dto.crm.request.ContactoEmpresaItemRequest;
import pe.yarinal.crm.dto.crm.request.ContactoRequest;
import pe.yarinal.crm.dto.crm.request.DireccionItemRequest;
import pe.yarinal.crm.dto.crm.request.EmailContactoItemRequest;
import pe.yarinal.crm.dto.crm.request.FusionRegistroRequest;
import pe.yarinal.crm.dto.crm.request.TelefonoContactoItemRequest;
import pe.yarinal.crm.dto.crm.response.ActividadTimelineResponse;
import pe.yarinal.crm.dto.crm.response.ConsentimientoResponse;
import pe.yarinal.crm.dto.crm.response.ContactoFicha360Response;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.DuplicadoCandidatoResponse;
import pe.yarinal.crm.dto.crm.response.ResumenOperativo360Dto;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Consentimiento;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.ContactoEmail;
import pe.yarinal.crm.entity.crm.ContactoEmpresa;
import pe.yarinal.crm.entity.crm.ContactoTelefono;
import pe.yarinal.crm.entity.crm.Direccion;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.enums.CanalPreferido;
import pe.yarinal.crm.entity.enums.CicloVidaCrm;
import pe.yarinal.crm.entity.enums.EntidadActividad;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.SegmentoRfm;
import pe.yarinal.crm.entity.enums.TipoActividad;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.CrmMapper;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.crm.ActividadRepository;
import pe.yarinal.crm.repository.crm.ConsentimientoRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.crm.PropiedadValorRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.common.PaginacionUtils;
import pe.yarinal.crm.service.filtro.CrmFiltroSpecifications;
import pe.yarinal.crm.service.filtro.MotorFiltroUniversal;

@Service
public class ContactoService {

    private static final int LIMITE_EXPORTACION_CSV = 5000;

    private final ContactoRepository contactoRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConsentimientoRepository consentimientoRepository;
    private final ActividadRepository actividadRepository;
    private final PropiedadValorRepository propiedadValorRepository;
    private final CatalogoCrmService catalogoCrmService;
    private final SegmentacionRfmService segmentacionRfmService;
    private final LineaTiempoCrmService lineaTiempoService;
    private final MotorFiltroUniversal motorFiltro;
    private final CrmMapper crmMapper;
    private final AuditoriaService auditoriaService;

    public ContactoService(
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository,
            ConsentimientoRepository consentimientoRepository,
            ActividadRepository actividadRepository,
            PropiedadValorRepository propiedadValorRepository,
            CatalogoCrmService catalogoCrmService,
            SegmentacionRfmService segmentacionRfmService,
            LineaTiempoCrmService lineaTiempoService,
            MotorFiltroUniversal motorFiltro,
            CrmMapper crmMapper,
            AuditoriaService auditoriaService
    ) {
        this.contactoRepository = contactoRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.consentimientoRepository = consentimientoRepository;
        this.actividadRepository = actividadRepository;
        this.propiedadValorRepository = propiedadValorRepository;
        this.catalogoCrmService = catalogoCrmService;
        this.segmentacionRfmService = segmentacionRfmService;
        this.lineaTiempoService = lineaTiempoService;
        this.motorFiltro = motorFiltro;
        this.crmMapper = crmMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public PageResponse<ContactoResponse> buscar(FiltroRequest filtro) {
        FiltroRequest efectivo = filtro != null
                ? filtro
                : new FiltroRequest(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, 0, 20, null);

        Pageable pageable = PaginacionUtils.crearPageable(
                efectivo.paginaEfectiva(),
                efectivo.tamanoEfectivo(),
                efectivo.sort(),
                CrmFiltroSpecifications.CAMPOS_ORDEN_CONTACTO,
                "apellidos",
                Sort.Direction.ASC
        );

        Map<String, PropiedadDef> propsFiltrables =
                catalogoCrmService.mapaDefinicionesFiltrables(EntidadPersonalizable.CONTACTO);
        Specification<Contacto> spec = CrmFiltroSpecifications.paraContactos(
                efectivo,
                NormalizacionCrmUtils.obtenerPropietarioRestringidoActual(),
                motorFiltro,
                propsFiltrables
        );

        Page<Contacto> paginaEntidades = contactoRepository.findAll(spec, pageable);
        List<Long> ids = paginaEntidades.getContent().stream().map(Contacto::getId).toList();
        Map<Long, Map<String, String>> propsPorContacto =
                catalogoCrmService.cargarMapaValoresPorLote(EntidadPersonalizable.CONTACTO, ids);

        Page<ContactoResponse> paginaDto = paginaEntidades.map(
                c -> crmMapper.toContactoResponse(c, propsPorContacto.getOrDefault(c.getId(), Map.of()))
        );
        return PageResponse.from(paginaDto);
    }

    @Transactional(readOnly = true)
    public ContactoResponse obtenerPorId(Long id) {
        Contacto contacto = obtenerEntidadVerificada(id);
        Map<String, String> props =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.CONTACTO, id);
        return crmMapper.toContactoResponse(contacto, props);
    }

    @Transactional(readOnly = true)
    public ContactoFicha360Response obtenerFicha360(Long id) {
        Contacto contacto = obtenerEntidadVerificada(id);
        Map<String, String> props =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.CONTACTO, id);
        ContactoResponse dto = crmMapper.toContactoResponse(contacto, props);

        List<ConsentimientoResponse> vigentes = obtenerConsentimientosVigentesPorFinalidad(id);

        List<ActividadTimelineResponse> timeline = actividadRepository
                .findByContactoIdOrderByFechaEventoDescIdDesc(id, PageRequest.of(0, 20))
                .map(crmMapper::toActividadResponse)
                .getContent();

        ResumenOperativo360Dto resumen = new ResumenOperativo360Dto(
                contacto.getTotalComprasCant(),
                contacto.getTotalComprasMonto(),
                contacto.getUltimaCompraEn(),
                0,
                BigDecimal.ZERO,
                0
        );

        return new ContactoFicha360Response(dto, vigentes, resumen, timeline);
    }

    @Transactional
    public ContactoResponse crear(ContactoRequest request, String ipHash) {
        validarYDetectarColisionesActivas(request, null);

        Contacto contacto = new Contacto();
        Instant ahora = Instant.now();
        contacto.setUltimaActividadEn(ahora);
        aplicarDatosContacto(contacto, request);

        SegmentoRfm rfm = segmentacionRfmService.calcularSegmento(
                contacto, segmentacionRfmService.cargarUmbrales(), ahora
        );
        contacto.setSegmentoRfm(rfm);

        Contacto guardado = contactoRepository.save(contacto);
        sincronizarEmpresasVinculadas(guardado, request.empresas());

        Map<String, String> props = catalogoCrmService.sincronizarValoresEntidad(
                EntidadPersonalizable.CONTACTO,
                guardado.getId(),
                request.propiedadesPersonalizadas()
        );

        lineaTiempoService.registrarEvento(
                TipoActividad.SISTEMA,
                EntidadActividad.CONTACTO,
                guardado.getId(),
                guardado.getId(),
                null,
                "Contacto registrado en CRM",
                null,
                Map.of("cicloVida", guardado.getCicloVida().name(), "segmentoRfm", guardado.getSegmentoRfm().name())
        );

        // Ningun dato personal identificable se escribe en logs ni cambios de auditoria
        auditoriaService.registrar(
                "CONTACTO",
                guardado.getId(),
                "CREAR",
                ipHash,
                Map.of("cicloVida", guardado.getCicloVida().name(), "segmentoRfm", guardado.getSegmentoRfm().name())
        );

        return crmMapper.toContactoResponse(guardado, props);
    }

    @Transactional
    public ContactoResponse actualizar(Long id, ContactoRequest request, String ipHash) {
        Contacto contacto = obtenerEntidadVerificada(id);
        asegurarEditable(contacto);
        validarYDetectarColisionesActivas(request, id);

        CicloVidaCrm cicloAnterior = contacto.getCicloVida();
        aplicarDatosContacto(contacto, request);
        sincronizarEmpresasVinculadas(contacto, request.empresas());

        SegmentoRfm rfm = segmentacionRfmService.calcularSegmento(
                contacto, segmentacionRfmService.cargarUmbrales(), Instant.now()
        );
        contacto.setSegmentoRfm(rfm);

        Contacto guardado = contactoRepository.save(contacto);
        Map<String, String> props = catalogoCrmService.sincronizarValoresEntidad(
                EntidadPersonalizable.CONTACTO,
                guardado.getId(),
                request.propiedadesPersonalizadas()
        );

        if (cicloAnterior != guardado.getCicloVida()) {
            lineaTiempoService.registrarEvento(
                    TipoActividad.CAMBIO_ETAPA,
                    EntidadActividad.CONTACTO,
                    guardado.getId(),
                    guardado.getId(),
                    null,
                    "Cambio de ciclo de vida: " + cicloAnterior + " -> " + guardado.getCicloVida(),
                    null,
                    Map.of("anterior", cicloAnterior.name(), "nuevo", guardado.getCicloVida().name())
            );
        }

        auditoriaService.registrar(
                "CONTACTO",
                guardado.getId(),
                "EDITAR",
                ipHash,
                Map.of("cicloVida", guardado.getCicloVida().name(), "segmentoRfm", guardado.getSegmentoRfm().name())
        );

        return crmMapper.toContactoResponse(guardado, props);
    }

    @Transactional
    public ContactoResponse cambiarCicloVida(Long id, CambioCicloVidaRequest request, String ipHash) {
        Contacto contacto = obtenerEntidadVerificada(id);
        asegurarEditable(contacto);

        CicloVidaCrm anterior = contacto.getCicloVida();
        contacto.setCicloVida(request.cicloVida());
        contacto.setSegmentoRfm(segmentacionRfmService.calcularSegmento(
                contacto, segmentacionRfmService.cargarUmbrales(), Instant.now()
        ));
        Contacto guardado = contactoRepository.save(contacto);

        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ETAPA,
                EntidadActividad.CONTACTO,
                id,
                id,
                null,
                "Ciclo de vida actualizado a " + request.cicloVida(),
                request.motivo(),
                Map.of("anterior", anterior.name(), "nuevo", request.cicloVida().name())
        );
        auditoriaService.registrar(
                "CONTACTO", id, "CAMBIAR_CICLO_VIDA", ipHash, Map.of("nuevo", request.cicloVida().name())
        );

        Map<String, String> props =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.CONTACTO, id);
        return crmMapper.toContactoResponse(guardado, props);
    }

    @Transactional
    public ContactoResponse cambiarArchivado(Long id, boolean archivar, String ipHash) {
        Contacto contacto = obtenerEntidadVerificada(id);
        if (contacto.isAnonimizado() && !archivar) {
            throw new ConflictoNegocioException("Un contacto anonimizado bajo Ley N. 29733 no puede restaurarse.");
        }
        contacto.setArchivado(archivar);
        Contacto guardado = contactoRepository.save(contacto);

        lineaTiempoService.registrarEvento(
                TipoActividad.CAMBIO_ESTADO,
                EntidadActividad.CONTACTO,
                id,
                id,
                null,
                archivar ? "Contacto archivado" : "Contacto restaurado",
                null,
                Map.of("archivado", archivar)
        );
        auditoriaService.registrar(
                "CONTACTO", id, archivar ? "ARCHIVAR" : "RESTAURAR", ipHash, Map.of("archivado", archivar)
        );

        Map<String, String> props =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.CONTACTO, id);
        return crmMapper.toContactoResponse(guardado, props);
    }

    @Transactional(readOnly = true)
    public List<ConsentimientoResponse> listarConsentimientos(Long contactoId) {
        obtenerEntidadVerificada(contactoId);
        return consentimientoRepository.findByContactoIdOrderByFechaDescIdDesc(contactoId).stream()
                .map(crmMapper::toConsentimientoResponse)
                .toList();
    }

    @Transactional
    public ConsentimientoResponse registrarConsentimiento(
            Long contactoId,
            ConsentimientoRequest request,
            String ipHash
    ) {
        Contacto contacto = obtenerEntidadVerificada(contactoId);
        asegurarEditable(contacto);

        String finalidadNorm = request.finalidad().trim().toUpperCase(Locale.ROOT);
        String canalNorm = request.canal().trim().toUpperCase(Locale.ROOT);

        Consentimiento consentimiento = new Consentimiento();
        consentimiento.setContacto(contacto);
        consentimiento.setFinalidad(finalidadNorm);
        consentimiento.setOtorgado(request.otorgado());
        consentimiento.setCanal(canalNorm);
        consentimiento.setEvidencia(NormalizacionCrmUtils.limpiarOpcional(request.evidencia()));
        consentimiento.setFecha(Instant.now());
        consentimiento.setRegistradoPor(SecurityUtils.obtenerUsuarioIdActual().orElse(null));

        Consentimiento guardado = consentimientoRepository.save(consentimiento);

        lineaTiempoService.registrarEvento(
                TipoActividad.CONSENTIMIENTO,
                EntidadActividad.CONTACTO,
                contactoId,
                contactoId,
                null,
                (request.otorgado() ? "Consentimiento otorgado: " : "Consentimiento revocado: ") + finalidadNorm,
                null,
                Map.of("finalidad", finalidadNorm, "otorgado", request.otorgado(), "canal", canalNorm)
        );

        auditoriaService.registrar(
                "CONSENTIMIENTO",
                guardado.getId(),
                request.otorgado() ? "OTORGAR" : "REVOCAR",
                ipHash,
                Map.of("contactoId", contactoId, "finalidad", finalidadNorm)
        );

        return crmMapper.toConsentimientoResponse(guardado);
    }

    @Transactional
    public ContactoResponse anonimizar(Long id, String ipHash) {
        Contacto contacto = obtenerEntidadVerificada(id);
        if (contacto.isAnonimizado()) {
            throw new ConflictoNegocioException("El contacto ya fue anonimizado previamente.");
        }

        // Revocar cualquier consentimiento vigente previo dejando constancia Ley N. 29733
        Instant ahora = Instant.now();
        Long actorId = SecurityUtils.obtenerUsuarioIdActual().orElse(null);
        for (ConsentimientoResponse vigente : obtenerConsentimientosVigentesPorFinalidad(id)) {
            if (vigente.otorgado()) {
                Consentimiento revocacion = new Consentimiento();
                revocacion.setContacto(contacto);
                revocacion.setFinalidad(vigente.finalidad());
                revocacion.setOtorgado(false);
                revocacion.setCanal("ANONIMIZACION_LEY_29733");
                revocacion.setEvidencia("Anonimizacion irreversible solicitada");
                revocacion.setFecha(ahora);
                revocacion.setRegistradoPor(actorId);
                consentimientoRepository.save(revocacion);
            }
        }

        propiedadValorRepository.eliminarPorEntidad(EntidadPersonalizable.CONTACTO, id);

        contacto.setNombres("ANONIMIZADO");
        contacto.setApellidos("LEY-29733-" + id);
        contacto.setTipoDoc(null);
        contacto.setNumDoc(null);
        contacto.setCargo(null);
        contacto.setFechaNacimiento(null);
        contacto.setNotas(null);
        contacto.getEmails().clear();
        contacto.getTelefonos().clear();
        contacto.getDirecciones().clear();
        contacto.getEmpresas().clear();
        contacto.getEtiquetas().clear();
        contacto.setCicloVida(CicloVidaCrm.INACTIVO);
        contacto.setSegmentoRfm(SegmentoRfm.INACTIVO);
        contacto.setAnonimizado(true);
        contacto.setArchivado(true);

        Contacto guardado = contactoRepository.save(contacto);

        lineaTiempoService.registrarEvento(
                TipoActividad.SISTEMA,
                EntidadActividad.CONTACTO,
                id,
                id,
                null,
                "Datos personales anonimizados conforme a Ley N. 29733",
                null,
                Map.of("ley", "29733")
        );
        auditoriaService.registrar(
                "CONTACTO",
                id,
                "ANONIMIZAR_LEY_29733",
                ipHash,
                Map.of("anonimizado", true)
        );

        return crmMapper.toContactoResponse(guardado, Map.of());
    }

    @Transactional(readOnly = true)
    public List<DuplicadoCandidatoResponse> detectarDuplicados(
            String email,
            String telefono,
            TipoDocumentoIdentidad tipoDoc,
            String numDoc,
            Long excluirId
    ) {
        Set<String> emailsNorm = new LinkedHashSet<>();
        if (email != null && !email.isBlank()) {
            emailsNorm.add(NormalizacionCrmUtils.normalizarEmail(email));
        }
        Set<String> telsNorm = new LinkedHashSet<>();
        if (telefono != null && !telefono.isBlank()) {
            telsNorm.add(NormalizacionCrmUtils.normalizarTelefono(telefono));
        }
        String docLimpio = NormalizacionCrmUtils.limpiarOpcional(numDoc);

        if (emailsNorm.isEmpty() && telsNorm.isEmpty() && (tipoDoc == null || docLimpio == null)) {
            return List.of();
        }

        List<Contacto> encontrados = contactoRepository.buscarPosiblesDuplicados(
                !emailsNorm.isEmpty(),
                emailsNorm.isEmpty() ? List.of("__ninguno__") : emailsNorm,
                !telsNorm.isEmpty(),
                telsNorm.isEmpty() ? List.of("__ninguno__") : telsNorm,
                tipoDoc,
                docLimpio,
                excluirId
        );

        List<DuplicadoCandidatoResponse> respuesta = new ArrayList<>();
        for (Contacto c : encontrados) {
            List<String> motivos = new ArrayList<>();
            boolean coincideEmail = c.getEmails().stream()
                    .anyMatch(e -> emailsNorm.contains(e.getEmailNorm()));
            if (coincideEmail) {
                motivos.add("EMAIL");
            }
            boolean coincideTel = c.getTelefonos().stream()
                    .anyMatch(t -> telsNorm.contains(t.getTelefonoNorm()));
            if (coincideTel) {
                motivos.add("TELEFONO");
            }
            if (tipoDoc != null && docLimpio != null
                    && c.getTipoDoc() == tipoDoc
                    && c.getNumDoc() != null
                    && c.getNumDoc().equalsIgnoreCase(docLimpio)) {
                motivos.add("DOCUMENTO");
            }
            respuesta.add(new DuplicadoCandidatoResponse(
                    c.getId(),
                    c.getNombreCompleto(),
                    crmMapper.extraerEmailPrincipal(c.getEmails()) != null
                            ? crmMapper.extraerEmailPrincipal(c.getEmails())
                            : "Contacto #" + c.getId(),
                    motivos
            ));
        }
        return respuesta;
    }

    @Transactional
    public ContactoResponse fusionar(Long maestroId, FusionRegistroRequest request, String ipHash) {
        if (maestroId.equals(request.secundarioId())) {
            throw new SolicitudInvalidaException("No se puede fusionar un contacto consigo mismo.");
        }

        Contacto maestro = obtenerEntidadVerificada(maestroId);
        Contacto secundario = obtenerEntidadVerificada(request.secundarioId());
        asegurarEditable(maestro);
        asegurarEditable(secundario);

        TipoDocumentoIdentidad docTipoSec = secundario.getTipoDoc();
        String docNumSec = secundario.getNumDoc();
        List<ContactoEmail> emailsSec = new ArrayList<>(secundario.getEmails());
        List<ContactoTelefono> telsSec = new ArrayList<>(secundario.getTelefonos());
        List<Direccion> dirsSec = new ArrayList<>(secundario.getDirecciones());
        Set<ContactoEmpresa> empsSec = new LinkedHashSet<>(secundario.getEmpresas());

        // Liberar claves unicas del secundario antes de consolidar en el maestro
        secundario.setTipoDoc(null);
        secundario.setNumDoc(null);
        secundario.getEmails().clear();
        secundario.getTelefonos().clear();
        secundario.getDirecciones().clear();
        secundario.getEmpresas().clear();
        secundario.setFusionadoEn(maestro);
        secundario.setArchivado(true);
        contactoRepository.saveAndFlush(secundario);

        if (maestro.getTipoDoc() == null && docTipoSec != null && docNumSec != null) {
            maestro.setTipoDoc(docTipoSec);
            maestro.setNumDoc(docNumSec);
        }
        if (maestro.getCargo() == null && secundario.getCargo() != null) {
            maestro.setCargo(secundario.getCargo());
        }
        if (maestro.getFechaNacimiento() == null && secundario.getFechaNacimiento() != null) {
            maestro.setFechaNacimiento(secundario.getFechaNacimiento());
        }

        Set<String> emailsExistentes = new HashSet<>();
        for (ContactoEmail em : maestro.getEmails()) {
            emailsExistentes.add(em.getEmailNorm());
        }
        for (ContactoEmail emSec : emailsSec) {
            if (emailsExistentes.add(emSec.getEmailNorm())) {
                ContactoEmail nuevo = new ContactoEmail();
                nuevo.setContacto(maestro);
                nuevo.setEmail(emSec.getEmail());
                nuevo.setEmailNorm(emSec.getEmailNorm());
                nuevo.setPrincipal(maestro.getEmails().isEmpty() && emSec.isPrincipal());
                maestro.getEmails().add(nuevo);
            }
        }

        Set<String> telsExistentes = new HashSet<>();
        for (ContactoTelefono tel : maestro.getTelefonos()) {
            telsExistentes.add(tel.getTelefonoNorm());
        }
        for (ContactoTelefono telSec : telsSec) {
            if (telsExistentes.add(telSec.getTelefonoNorm())) {
                ContactoTelefono nuevo = new ContactoTelefono();
                nuevo.setContacto(maestro);
                nuevo.setTelefono(telSec.getTelefono());
                nuevo.setTelefonoNorm(telSec.getTelefonoNorm());
                nuevo.setEtiqueta(telSec.getEtiqueta());
                nuevo.setPrincipal(maestro.getTelefonos().isEmpty() && telSec.isPrincipal());
                maestro.getTelefonos().add(nuevo);
            }
        }

        for (Direccion dirSec : dirsSec) {
            Direccion copia = new Direccion();
            copia.setContacto(maestro);
            copia.setTipo(dirSec.getTipo());
            copia.setLinea(dirSec.getLinea());
            copia.setCiudad(dirSec.getCiudad());
            copia.setRegion(dirSec.getRegion());
            copia.setPais(dirSec.getPais());
            copia.setCodigoPostal(dirSec.getCodigoPostal());
            copia.setPrincipal(false);
            maestro.getDirecciones().add(copia);
        }

        Set<Long> empresasMaestro = new HashSet<>();
        for (ContactoEmpresa ce : maestro.getEmpresas()) {
            empresasMaestro.add(ce.getEmpresa().getId());
        }
        for (ContactoEmpresa ceSec : empsSec) {
            if (empresasMaestro.add(ceSec.getEmpresa().getId())) {
                ContactoEmpresa nuevoVinculo = new ContactoEmpresa();
                nuevoVinculo.setContacto(maestro);
                nuevoVinculo.setEmpresa(ceSec.getEmpresa());
                nuevoVinculo.setRol(ceSec.getRol());
                nuevoVinculo.setPrincipal(false);
                nuevoVinculo.setFechaVinculo(ceSec.getFechaVinculo());
                maestro.getEmpresas().add(nuevoVinculo);
            }
        }

        maestro.getEtiquetas().addAll(secundario.getEtiquetas());

        // Consolidar metricas comerciales e historial RFM
        maestro.setTotalComprasCant(maestro.getTotalComprasCant() + secundario.getTotalComprasCant());
        BigDecimal montoAcumulado = maestro.getTotalComprasMonto().add(secundario.getTotalComprasMonto());
        maestro.setTotalComprasMonto(montoAcumulado);
        if (secundario.getUltimaCompraEn() != null
                && (maestro.getUltimaCompraEn() == null
                        || secundario.getUltimaCompraEn().isAfter(maestro.getUltimaCompraEn()))) {
            maestro.setUltimaCompraEn(secundario.getUltimaCompraEn());
        }
        maestro.setSegmentoRfm(segmentacionRfmService.calcularSegmento(
                maestro, segmentacionRfmService.cargarUmbrales(), Instant.now()
        ));

        // Consolidar propiedades personalizadas
        Map<String, String> propsMaestro = new LinkedHashMap<>(
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.CONTACTO, maestroId)
        );
        Map<String, String> propsSecundario =
                catalogoCrmService.cargarMapaValoresEntidad(EntidadPersonalizable.CONTACTO, secundario.getId());
        for (Map.Entry<String, String> entry : propsSecundario.entrySet()) {
            propsMaestro.putIfAbsent(entry.getKey(), entry.getValue());
        }
        propiedadValorRepository.eliminarPorEntidad(EntidadPersonalizable.CONTACTO, secundario.getId());
        Map<String, String> propsFinales = catalogoCrmService.sincronizarValoresEntidad(
                EntidadPersonalizable.CONTACTO, maestroId, propsMaestro
        );

        actividadRepository.reasignarContacto(secundario.getId(), maestroId);

        Contacto guardado = contactoRepository.save(maestro);

        lineaTiempoService.registrarEvento(
                TipoActividad.FUSION,
                EntidadActividad.CONTACTO,
                maestroId,
                maestroId,
                null,
                "Fusion de contacto #" + secundario.getId() + " en #" + maestroId,
                request.motivo(),
                Map.of("contactoAbsorbidoId", secundario.getId())
        );
        auditoriaService.registrar(
                "CONTACTO",
                maestroId,
                "FUSIONAR",
                ipHash,
                Map.of("secundarioId", secundario.getId())
        );

        return crmMapper.toContactoResponse(guardado, propsFinales);
    }

    @Transactional(readOnly = true)
    public String exportarCsv(FiltroRequest filtro) {
        Map<String, PropiedadDef> propsFiltrables =
                catalogoCrmService.mapaDefinicionesFiltrables(EntidadPersonalizable.CONTACTO);
        Specification<Contacto> spec = CrmFiltroSpecifications.paraContactos(
                filtro,
                NormalizacionCrmUtils.obtenerPropietarioRestringidoActual(),
                motorFiltro,
                propsFiltrables
        );

        Pageable pageable = PageRequest.of(0, LIMITE_EXPORTACION_CSV, Sort.by(Sort.Direction.ASC, "id"));
        List<Contacto> lista = contactoRepository.findAll(spec, pageable).getContent();

        StringBuilder sb = new StringBuilder();
        sb.append("id,nombres,apellidos,tipo_doc,num_doc,email_principal,telefono_principal,ciclo_vida,segmento_rfm,total_compras_monto,archivado\n");
        for (Contacto c : lista) {
            sb.append(NormalizacionCrmUtils.escaparCeldaCsv(c.getId())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(c.getNombres())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(c.getApellidos())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(c.getTipoDoc())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(c.getNumDoc())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(crmMapper.extraerEmailPrincipal(c.getEmails()))).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(crmMapper.extraerTelefonoPrincipal(c.getTelefonos()))).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(c.getCicloVida())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(c.getSegmentoRfm())).append(',')
                    .append(NormalizacionCrmUtils.escaparCeldaCsv(c.getTotalComprasMonto())).append(',')
                    .append(c.isArchivado())
                    .append('\n');
        }
        return sb.toString();
    }

    private Contacto obtenerEntidadVerificada(Long id) {
        Contacto contacto = contactoRepository.findConDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                contacto.getPropietario() != null ? contacto.getPropietario().getId() : null
        );
        return contacto;
    }

    private void asegurarEditable(Contacto contacto) {
        if (contacto.isAnonimizado()) {
            throw new ConflictoNegocioException("El contacto se encuentra anonimizado y no admite modificaciones.");
        }
        if (contacto.getFusionadoEn() != null) {
            throw new ConflictoNegocioException("El contacto fue absorbido en una fusion y no admite modificaciones.");
        }
    }

    private void validarYDetectarColisionesActivas(ContactoRequest request, Long excluirId) {
        String numDoc = NormalizacionCrmUtils.limpiarOpcional(request.numDoc());
        if ((request.tipoDoc() == null) != (numDoc == null)) {
            throw new SolicitudInvalidaException("Debe indicar tanto el tipo como el numero de documento.");
        }

        Set<String> emailsNorm = new LinkedHashSet<>();
        if (request.emails() != null) {
            for (EmailContactoItemRequest item : request.emails()) {
                String norm = NormalizacionCrmUtils.normalizarEmail(item.email());
                if (!emailsNorm.add(norm)) {
                    throw new SolicitudInvalidaException("El correo '" + item.email() + "' aparece repetido en la solicitud.");
                }
            }
        }

        Set<String> telsNorm = new LinkedHashSet<>();
        if (request.telefonos() != null) {
            for (TelefonoContactoItemRequest item : request.telefonos()) {
                String norm = NormalizacionCrmUtils.normalizarTelefono(item.telefono());
                if (!telsNorm.add(norm)) {
                    throw new SolicitudInvalidaException("El telefono '" + item.telefono() + "' aparece repetido en la solicitud.");
                }
            }
        }

        if (emailsNorm.isEmpty() && telsNorm.isEmpty() && numDoc == null) {
            return;
        }

        List<Contacto> duplicados = contactoRepository.buscarPosiblesDuplicados(
                !emailsNorm.isEmpty(),
                emailsNorm.isEmpty() ? List.of("__ninguno__") : emailsNorm,
                !telsNorm.isEmpty(),
                telsNorm.isEmpty() ? List.of("__ninguno__") : telsNorm,
                request.tipoDoc(),
                numDoc,
                excluirId
        );

        if (!duplicados.isEmpty()) {
            Contacto existente = duplicados.getFirst();
            throw new ConflictoNegocioException(
                    "Posible contacto duplicado detectado (id=" + existente.getId()
                            + ") con igual email, telefono normalizado o documento. Puede fusionarlos."
            );
        }
    }

    private void aplicarDatosContacto(Contacto contacto, ContactoRequest request) {
        contacto.setNombres(request.nombres().trim());
        contacto.setApellidos(request.apellidos().trim());
        contacto.setTipoDoc(request.tipoDoc());
        contacto.setNumDoc(NormalizacionCrmUtils.limpiarOpcional(request.numDoc()));
        contacto.setCargo(NormalizacionCrmUtils.limpiarOpcional(request.cargo()));
        contacto.setFechaNacimiento(request.fechaNacimiento());
        contacto.setCanalPreferido(
                request.canalPreferido() != null ? request.canalPreferido() : CanalPreferido.EMAIL
        );
        contacto.setCicloVida(request.cicloVida() != null ? request.cicloVida() : CicloVidaCrm.LEAD);
        contacto.setNotas(NormalizacionCrmUtils.limpiarOpcional(request.notas()));
        contacto.setPropietario(resolverPropietario(request.propietarioId()));
        contacto.setEtiquetas(catalogoCrmService.resolverEtiquetas(request.etiquetaIds()));

        contacto.getEmails().clear();
        if (request.emails() != null && !request.emails().isEmpty()) {
            boolean algunoPrincipal = request.emails().stream().anyMatch(EmailContactoItemRequest::principal);
            for (int i = 0; i < request.emails().size(); i++) {
                EmailContactoItemRequest item = request.emails().get(i);
                ContactoEmail ce = new ContactoEmail();
                ce.setContacto(contacto);
                ce.setEmail(item.email().trim());
                ce.setEmailNorm(NormalizacionCrmUtils.normalizarEmail(item.email()));
                ce.setPrincipal(algunoPrincipal ? item.principal() : i == 0);
                contacto.getEmails().add(ce);
            }
        }

        contacto.getTelefonos().clear();
        if (request.telefonos() != null && !request.telefonos().isEmpty()) {
            boolean algunoPrincipal = request.telefonos().stream().anyMatch(TelefonoContactoItemRequest::principal);
            for (int i = 0; i < request.telefonos().size(); i++) {
                TelefonoContactoItemRequest item = request.telefonos().get(i);
                ContactoTelefono ct = new ContactoTelefono();
                ct.setContacto(contacto);
                ct.setTelefono(item.telefono().trim());
                ct.setTelefonoNorm(NormalizacionCrmUtils.normalizarTelefono(item.telefono()));
                ct.setEtiqueta(NormalizacionCrmUtils.limpiarOpcional(item.etiqueta()));
                ct.setPrincipal(algunoPrincipal ? item.principal() : i == 0);
                contacto.getTelefonos().add(ct);
            }
        }

        contacto.getDirecciones().clear();
        if (request.direcciones() != null) {
            for (DireccionItemRequest d : request.direcciones()) {
                Direccion dir = new Direccion();
                dir.setContacto(contacto);
                dir.setTipo(d.tipo() != null && !d.tipo().isBlank() ? d.tipo().trim().toUpperCase() : "PRINCIPAL");
                dir.setLinea(d.linea().trim());
                dir.setCiudad(NormalizacionCrmUtils.limpiarOpcional(d.ciudad()));
                dir.setRegion(NormalizacionCrmUtils.limpiarOpcional(d.region()));
                dir.setPais(d.pais() != null && !d.pais().isBlank() ? d.pais().trim() : "Peru");
                dir.setCodigoPostal(NormalizacionCrmUtils.limpiarOpcional(d.codigoPostal()));
                dir.setPrincipal(d.principal());
                contacto.getDirecciones().add(dir);
            }
        }
    }

    private void sincronizarEmpresasVinculadas(
            Contacto contacto,
            List<ContactoEmpresaItemRequest> empresasSolicitadas
    ) {
        if (empresasSolicitadas == null || empresasSolicitadas.isEmpty()) {
            contacto.getEmpresas().clear();
            return;
        }

        Set<Long> idsEmpresa = new LinkedHashSet<>();
        for (ContactoEmpresaItemRequest item : empresasSolicitadas) {
            if (!idsEmpresa.add(item.empresaId())) {
                throw new SolicitudInvalidaException(
                        "La empresa con id " + item.empresaId() + " aparece repetida en la solicitud."
                );
            }
        }

        Map<Long, Empresa> empresasPorId = new HashMap<>();
        for (Empresa e : empresaRepository.findAllById(idsEmpresa)) {
            empresasPorId.put(e.getId(), e);
        }
        if (empresasPorId.size() != idsEmpresa.size()) {
            throw new RecursoNoEncontradoException("Una o mas empresas vinculadas no existen.");
        }

        contacto.getEmpresas().removeIf(actual -> !idsEmpresa.contains(actual.getEmpresa().getId()));
        Map<Long, ContactoEmpresa> existentes = new HashMap<>();
        for (ContactoEmpresa actual : contacto.getEmpresas()) {
            existentes.put(actual.getEmpresa().getId(), actual);
        }

        Instant ahora = Instant.now();
        for (ContactoEmpresaItemRequest item : empresasSolicitadas) {
            ContactoEmpresa existente = existentes.get(item.empresaId());
            if (existente != null) {
                existente.setRol(item.rol().trim());
                existente.setPrincipal(item.principal());
            } else {
                ContactoEmpresa nuevo = new ContactoEmpresa();
                nuevo.setContacto(contacto);
                nuevo.setEmpresa(empresasPorId.get(item.empresaId()));
                nuevo.setRol(item.rol().trim());
                nuevo.setPrincipal(item.principal());
                nuevo.setFechaVinculo(ahora);
                contacto.getEmpresas().add(nuevo);
            }
        }
    }

    private List<ConsentimientoResponse> obtenerConsentimientosVigentesPorFinalidad(Long contactoId) {
        Map<String, ConsentimientoResponse> porFinalidad = new LinkedHashMap<>();
        for (Consentimiento c : consentimientoRepository.findByContactoIdOrderByFechaDescIdDesc(contactoId)) {
            porFinalidad.putIfAbsent(c.getFinalidad(), crmMapper.toConsentimientoResponse(c));
        }
        return List.copyOf(porFinalidad.values());
    }

    private Usuario resolverPropietario(Long propietarioSolicitadoId) {
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        Long efectivoId = restringido != null
                ? restringido
                : (propietarioSolicitadoId != null
                        ? propietarioSolicitadoId
                        : SecurityUtils.obtenerUsuarioIdActual().orElse(null));
        if (efectivoId == null) {
            return null;
        }
        return usuarioRepository.findById(efectivoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el usuario propietario con id " + efectivoId + "."
                ));
    }
}
