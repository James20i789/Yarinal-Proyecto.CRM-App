package pe.yarinal.crm.service.crm;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.crm.request.SegmentoRequest;
import pe.yarinal.crm.dto.crm.request.VistaGuardadaRequest;
import pe.yarinal.crm.dto.crm.response.ContactoResponse;
import pe.yarinal.crm.dto.crm.response.EmpresaResponse;
import pe.yarinal.crm.dto.crm.response.SegmentoResponse;
import pe.yarinal.crm.dto.crm.response.VistaGuardadaResponse;
import pe.yarinal.crm.dto.filtro.FiltroRequest;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.crm.Segmento;
import pe.yarinal.crm.entity.crm.VistaGuardada;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.exception.AutenticacionException;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.CrmMapper;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.crm.SegmentoRepository;
import pe.yarinal.crm.repository.crm.VistaGuardadaRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.filtro.CrmFiltroSpecifications;
import pe.yarinal.crm.service.filtro.MotorFiltroUniversal;

@Service
public class VistaSegmentoService {

    private final VistaGuardadaRepository vistaRepository;
    private final SegmentoRepository segmentoRepository;
    private final ContactoRepository contactoRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final CatalogoCrmService catalogoCrmService;
    private final ContactoService contactoService;
    private final EmpresaService empresaService;
    private final MotorFiltroUniversal motorFiltro;
    private final CrmMapper crmMapper;
    private final AuditoriaService auditoriaService;

    public VistaSegmentoService(
            VistaGuardadaRepository vistaRepository,
            SegmentoRepository segmentoRepository,
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository,
            CatalogoCrmService catalogoCrmService,
            ContactoService contactoService,
            EmpresaService empresaService,
            MotorFiltroUniversal motorFiltro,
            CrmMapper crmMapper,
            AuditoriaService auditoriaService
    ) {
        this.vistaRepository = vistaRepository;
        this.segmentoRepository = segmentoRepository;
        this.contactoRepository = contactoRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.catalogoCrmService = catalogoCrmService;
        this.contactoService = contactoService;
        this.empresaService = empresaService;
        this.motorFiltro = motorFiltro;
        this.crmMapper = crmMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<VistaGuardadaResponse> listarVistas(EntidadPersonalizable entidad) {
        Long usuarioId = exigirPrincipal().id();
        return vistaRepository.listarAccesiblesPorEntidad(entidad, usuarioId).stream()
                .map(crmMapper::toVistaGuardadaResponse)
                .toList();
    }

    @Transactional
    public VistaGuardadaResponse crearVista(VistaGuardadaRequest request, String ipHash) {
        UsuarioPrincipal principal = exigirPrincipal();
        String nombre = request.nombre().trim();
        if (vistaRepository.existsByUsuarioIdAndEntidadAndNombreIgnoreCase(
                principal.id(), request.entidad(), nombre
        )) {
            throw new ConflictoNegocioException("Ya posee una vista guardada con el nombre '" + nombre + "'.");
        }
        validarDefinicionFiltro(request.entidad(), request.filtro());

        Usuario usuario = usuarioRepository.findById(principal.id())
                .orElseThrow(() -> new AutenticacionException("Usuario autenticado inexistente."));

        VistaGuardada vista = new VistaGuardada();
        vista.setUsuario(usuario);
        vista.setEntidad(request.entidad());
        vista.setNombre(nombre);
        vista.setFiltro(request.filtro());
        vista.setCompartida(request.compartida());

        VistaGuardada guardada = vistaRepository.save(vista);
        auditoriaService.registrar(
                "VISTA_GUARDADA",
                guardada.getId(),
                "CREAR",
                ipHash,
                Map.of("entidad", guardada.getEntidad().name(), "compartida", guardada.isCompartida())
        );
        return crmMapper.toVistaGuardadaResponse(guardada);
    }

    @Transactional
    public VistaGuardadaResponse actualizarVista(Long id, VistaGuardadaRequest request, String ipHash) {
        UsuarioPrincipal principal = exigirPrincipal();
        VistaGuardada vista = vistaRepository.findConUsuarioById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la vista guardada con id " + id + "."));
        verificarAutoriaVista(vista, principal);

        String nombre = request.nombre().trim();
        if (vistaRepository.existsByUsuarioIdAndEntidadAndNombreIgnoreCaseAndIdNot(
                vista.getUsuario().getId(), request.entidad(), nombre, id
        )) {
            throw new ConflictoNegocioException("Ya posee otra vista guardada con el nombre '" + nombre + "'.");
        }
        validarDefinicionFiltro(request.entidad(), request.filtro());

        vista.setEntidad(request.entidad());
        vista.setNombre(nombre);
        vista.setFiltro(request.filtro());
        vista.setCompartida(request.compartida());

        VistaGuardada guardada = vistaRepository.save(vista);
        auditoriaService.registrar(
                "VISTA_GUARDADA", id, "EDITAR", ipHash, Map.of("compartida", guardada.isCompartida())
        );
        return crmMapper.toVistaGuardadaResponse(guardada);
    }

    @Transactional
    public void eliminarVista(Long id, String ipHash) {
        UsuarioPrincipal principal = exigirPrincipal();
        VistaGuardada vista = vistaRepository.findConUsuarioById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la vista guardada con id " + id + "."));
        verificarAutoriaVista(vista, principal);
        vistaRepository.delete(vista);
        auditoriaService.registrar("VISTA_GUARDADA", id, "ELIMINAR", ipHash, Map.of());
    }

    @Transactional(readOnly = true)
    public List<SegmentoResponse> listarSegmentos(EntidadPersonalizable entidad) {
        List<Segmento> lista = entidad != null
                ? segmentoRepository.findByEntidadOrderByNombreAsc(entidad)
                : segmentoRepository.findAllByOrderByEntidadAscNombreAsc();
        return lista.stream().map(crmMapper::toSegmentoResponse).toList();
    }

    @Transactional
    public SegmentoResponse crearSegmento(SegmentoRequest request, String ipHash) {
        String nombre = request.nombre().trim();
        if (segmentoRepository.existsByEntidadAndNombreIgnoreCase(request.entidad(), nombre)) {
            throw new ConflictoNegocioException(
                    "Ya existe un segmento dinamico con el nombre '" + nombre + "' para " + request.entidad() + "."
            );
        }
        int miembros = contarMiembrosSegunFiltro(request.entidad(), request.filtro());

        Segmento segmento = new Segmento();
        segmento.setEntidad(request.entidad());
        segmento.setNombre(nombre);
        segmento.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(request.descripcion()));
        segmento.setFiltro(request.filtro());
        segmento.setTotalMiembros(miembros);
        segmento.setUltimoCalculo(Instant.now());
        segmento.setActivo(request.activo());

        Segmento guardado = segmentoRepository.save(segmento);
        auditoriaService.registrar(
                "SEGMENTO",
                guardado.getId(),
                "CREAR",
                ipHash,
                Map.of("entidad", guardado.getEntidad().name(), "totalMiembros", miembros)
        );
        return crmMapper.toSegmentoResponse(guardado);
    }

    @Transactional
    public SegmentoResponse actualizarSegmento(Long id, SegmentoRequest request, String ipHash) {
        Segmento segmento = segmentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el segmento con id " + id + "."));
        String nombre = request.nombre().trim();
        if (segmentoRepository.existsByEntidadAndNombreIgnoreCaseAndIdNot(request.entidad(), nombre, id)) {
            throw new ConflictoNegocioException(
                    "Ya existe otro segmento dinamico con el nombre '" + nombre + "'."
            );
        }
        int miembros = contarMiembrosSegunFiltro(request.entidad(), request.filtro());

        segmento.setEntidad(request.entidad());
        segmento.setNombre(nombre);
        segmento.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(request.descripcion()));
        segmento.setFiltro(request.filtro());
        segmento.setTotalMiembros(miembros);
        segmento.setUltimoCalculo(Instant.now());
        segmento.setActivo(request.activo());

        Segmento guardado = segmentoRepository.save(segmento);
        auditoriaService.registrar(
                "SEGMENTO", id, "EDITAR", ipHash, Map.of("totalMiembros", miembros)
        );
        return crmMapper.toSegmentoResponse(guardado);
    }

    @Transactional
    public SegmentoResponse recalcularSegmento(Long id) {
        Segmento segmento = segmentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el segmento con id " + id + "."));
        int miembros = contarMiembrosSegunFiltro(segmento.getEntidad(), segmento.getFiltro());
        segmento.setTotalMiembros(miembros);
        segmento.setUltimoCalculo(Instant.now());
        return crmMapper.toSegmentoResponse(segmentoRepository.save(segmento));
    }

    @Transactional(readOnly = true)
    public PageResponse<ContactoResponse> listarContactosDeSegmento(Long id, int page, int size, String sort) {
        Segmento segmento = segmentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el segmento con id " + id + "."));
        if (segmento.getEntidad() != EntidadPersonalizable.CONTACTO) {
            throw new SolicitudInvalidaException("El segmento #" + id + " pertenece a EMPRESA, no a CONTACTO.");
        }
        FiltroRequest f = conPaginacion(segmento.getFiltro(), page, size, sort);
        return contactoService.buscar(f);
    }

    @Transactional(readOnly = true)
    public PageResponse<EmpresaResponse> listarEmpresasDeSegmento(Long id, int page, int size, String sort) {
        Segmento segmento = segmentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el segmento con id " + id + "."));
        if (segmento.getEntidad() != EntidadPersonalizable.EMPRESA) {
            throw new SolicitudInvalidaException("El segmento #" + id + " pertenece a CONTACTO, no a EMPRESA.");
        }
        FiltroRequest f = conPaginacion(segmento.getFiltro(), page, size, sort);
        return empresaService.buscar(f);
    }

    @Transactional
    public void eliminarSegmento(Long id, String ipHash) {
        Segmento segmento = segmentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el segmento con id " + id + "."));
        segmentoRepository.delete(segmento);
        auditoriaService.registrar("SEGMENTO", id, "ELIMINAR", ipHash, Map.of());
    }

    private void validarDefinicionFiltro(EntidadPersonalizable entidad, FiltroRequest filtro) {
        CrmFiltroSpecifications.validarRangosFiltro(filtro);
        Map<String, PropiedadDef> props = catalogoCrmService.mapaDefinicionesFiltrables(entidad);
        if (entidad == EntidadPersonalizable.CONTACTO) {
            motorFiltro.validarGrupo(
                    filtro.grupoAvanzado(), CrmFiltroSpecifications.LISTA_BLANCA_CONTACTO, props
            );
        } else {
            motorFiltro.validarGrupo(
                    filtro.grupoAvanzado(), CrmFiltroSpecifications.LISTA_BLANCA_EMPRESA, props
            );
        }
    }

    private int contarMiembrosSegunFiltro(EntidadPersonalizable entidad, FiltroRequest filtro) {
        validarDefinicionFiltro(entidad, filtro);
        Map<String, PropiedadDef> props = catalogoCrmService.mapaDefinicionesFiltrables(entidad);
        Long propietarioRestringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();

        if (entidad == EntidadPersonalizable.CONTACTO) {
            Specification<Contacto> spec = CrmFiltroSpecifications.paraContactos(
                    filtro, propietarioRestringido, motorFiltro, props
            );
            return Math.toIntExact(contactoRepository.count(spec));
        }
        Specification<Empresa> spec = CrmFiltroSpecifications.paraEmpresas(
                filtro, propietarioRestringido, motorFiltro, props
        );
        return Math.toIntExact(empresaRepository.count(spec));
    }

    private FiltroRequest conPaginacion(FiltroRequest base, int page, int size, String sort) {
        String ordenEfectivo = (sort != null && !sort.isBlank()) ? sort : base.sort();
        return new FiltroRequest(
                base.q(),
                base.cicloVida(),
                base.creadoDesde(),
                base.creadoHasta(),
                base.montoMin(),
                base.montoMax(),
                base.propietarioId(),
                base.equipoId(),
                base.etiquetaIds(),
                base.segmentoRfm(),
                base.tamanoEmpresa(),
                base.archivado(),
                base.creadoUltimosDias(),
                base.sinActividadDias(),
                base.grupoAvanzado(),
                page,
                size,
                ordenEfectivo
        );
    }

    private UsuarioPrincipal exigirPrincipal() {
        return SecurityUtils.obtenerPrincipalActual()
                .orElseThrow(() -> new AutenticacionException("Se requiere sesion autenticada."));
    }

    private void verificarAutoriaVista(VistaGuardada vista, UsuarioPrincipal principal) {
        if (!vista.getUsuario().getId().equals(principal.id()) && !principal.tieneRol("ADMIN")) {
            throw new AccessDeniedException("Solo el autor de la vista o un ADMIN puede modificarla.");
        }
    }
}
