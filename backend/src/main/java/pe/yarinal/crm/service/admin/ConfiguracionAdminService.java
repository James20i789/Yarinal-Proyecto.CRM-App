package pe.yarinal.crm.service.admin;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.admin.request.ConfiguracionEmpresaRequest;
import pe.yarinal.crm.dto.admin.request.ImpuestoRequest;
import pe.yarinal.crm.dto.admin.request.SerieDocumentoRequest;
import pe.yarinal.crm.dto.admin.response.ConfiguracionEmpresaResponse;
import pe.yarinal.crm.dto.admin.response.ImpuestoResponse;
import pe.yarinal.crm.dto.admin.response.SerieDocumentoResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.admin.ConfiguracionEmpresa;
import pe.yarinal.crm.entity.admin.Impuesto;
import pe.yarinal.crm.entity.admin.SerieDocumento;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;
import pe.yarinal.crm.entity.enums.TipoImpuesto;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.ReglaNegocioException;
import pe.yarinal.crm.mapper.AdminMapper;
import pe.yarinal.crm.repository.admin.ConfiguracionEmpresaRepository;
import pe.yarinal.crm.repository.admin.ImpuestoRepository;
import pe.yarinal.crm.repository.admin.SerieDocumentoRepository;
import pe.yarinal.crm.service.common.AuditoriaService;
import pe.yarinal.crm.service.common.PaginacionUtils;

@Service
public class ConfiguracionAdminService {

    private static final Map<String, String> CAMPOS_ORDEN_IMPUESTO = PaginacionUtils.mapaIdentidad(
            Set.of("id", "codigo", "nombre", "tasa", "tipo", "activo")
    );
    private static final Map<String, String> CAMPOS_ORDEN_SERIE = PaginacionUtils.mapaIdentidad(
            Set.of("id", "tipoDocumento", "serie", "correlativoActual", "activo")
    );

    private final ConfiguracionEmpresaRepository configuracionRepository;
    private final ImpuestoRepository impuestoRepository;
    private final SerieDocumentoRepository serieRepository;
    private final AdminMapper adminMapper;
    private final AuditoriaService auditoriaService;

    public ConfiguracionAdminService(
            ConfiguracionEmpresaRepository configuracionRepository,
            ImpuestoRepository impuestoRepository,
            SerieDocumentoRepository serieRepository,
            AdminMapper adminMapper,
            AuditoriaService auditoriaService
    ) {
        this.configuracionRepository = configuracionRepository;
        this.impuestoRepository = impuestoRepository;
        this.serieRepository = serieRepository;
        this.adminMapper = adminMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public ConfiguracionEmpresaResponse obtenerConfiguracion() {
        ConfiguracionEmpresa cfg = configuracionRepository.findConImpuestoById(ConfiguracionEmpresa.ID_UNICO)
                .orElseThrow(() -> new RecursoNoEncontradoException("Configuracion de empresa no inicializada."));
        return adminMapper.toConfiguracionResponse(cfg);
    }

    @Transactional
    public ConfiguracionEmpresaResponse actualizarConfiguracion(
            ConfiguracionEmpresaRequest request,
            String ipHash
    ) {
        ConfiguracionEmpresa cfg = configuracionRepository.findConImpuestoById(ConfiguracionEmpresa.ID_UNICO)
                .orElseThrow(() -> new RecursoNoEncontradoException("Configuracion de empresa no inicializada."));

        Impuesto impuesto = impuestoRepository.findById(request.impuestoDefectoId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el impuesto con id " + request.impuestoDefectoId() + "."
                ));
        if (!impuesto.isActivo()) {
            throw new ReglaNegocioException("El impuesto por defecto seleccionado debe encontrarse activo.");
        }

        cfg.setNombreComercial(request.nombreComercial().trim());
        cfg.setRazonSocial(request.razonSocial().trim());
        cfg.setRuc(request.ruc().trim());
        cfg.setDireccionFiscal(limpiarOpcional(request.direccionFiscal()));
        cfg.setTelefono(limpiarOpcional(request.telefono()));
        cfg.setEmailContacto(limpiarOpcional(request.emailContacto()));
        cfg.setMoneda(request.moneda().trim().toUpperCase(Locale.ROOT));
        cfg.setZonaHoraria(request.zonaHoraria().trim());
        cfg.setImpuestoDefecto(impuesto);
        cfg.setLogoUrl(limpiarOpcional(request.logoUrl()));

        ConfiguracionEmpresa guardada = configuracionRepository.save(cfg);
        auditoriaService.registrar(
                "CONFIGURACION_EMPRESA",
                guardada.getId(),
                "EDITAR",
                ipHash,
                Map.of(
                        "moneda", guardada.getMoneda(),
                        "zonaHoraria", guardada.getZonaHoraria(),
                        "impuestoDefecto", impuesto.getCodigo()
                )
        );
        return adminMapper.toConfiguracionResponse(guardada);
    }

    @Transactional(readOnly = true)
    public PageResponse<ImpuestoResponse> listarImpuestos(Boolean activo, int page, int size, String sort) {
        Pageable pageable = PaginacionUtils.crearPageable(
                page, size, sort, CAMPOS_ORDEN_IMPUESTO, "id", Sort.Direction.ASC
        );
        Specification<Impuesto> spec = (root, query, cb) -> activo == null
                ? cb.conjunction()
                : cb.equal(root.get("activo"), activo);
        Page<ImpuestoResponse> pagina = impuestoRepository.findAll(spec, pageable)
                .map(adminMapper::toImpuestoResponse);
        return PageResponse.from(pagina);
    }

    @Transactional
    public ImpuestoResponse crearImpuesto(ImpuestoRequest request, String ipHash) {
        String codigo = request.codigo().trim().toUpperCase(Locale.ROOT);
        if (impuestoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictoNegocioException("Ya existe un impuesto con el codigo '" + codigo + "'.");
        }
        validarCoherenciaTasaTipo(request.tasa(), request.tipo());

        Impuesto impuesto = new Impuesto();
        impuesto.setCodigo(codigo);
        impuesto.setNombre(request.nombre().trim());
        impuesto.setTasa(request.tasa());
        impuesto.setTipo(request.tipo());
        impuesto.setPorDefecto(request.porDefecto());
        impuesto.setActivo(request.activo());

        Impuesto guardado = impuestoRepository.save(impuesto);
        if (guardado.isPorDefecto()) {
            impuestoRepository.limpiarPorDefectoExcepto(guardado.getId());
        }

        auditoriaService.registrar(
                "IMPUESTO",
                guardado.getId(),
                "CREAR",
                ipHash,
                Map.of("codigo", guardado.getCodigo(), "tasa", guardado.getTasa())
        );
        return adminMapper.toImpuestoResponse(guardado);
    }

    @Transactional
    public ImpuestoResponse actualizarImpuesto(Long id, ImpuestoRequest request, String ipHash) {
        Impuesto impuesto = impuestoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el impuesto con id " + id + "."));

        String codigo = request.codigo().trim().toUpperCase(Locale.ROOT);
        if (impuestoRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ConflictoNegocioException("Ya existe otro impuesto con el codigo '" + codigo + "'.");
        }
        validarCoherenciaTasaTipo(request.tasa(), request.tipo());

        impuesto.setCodigo(codigo);
        impuesto.setNombre(request.nombre().trim());
        impuesto.setTasa(request.tasa());
        impuesto.setTipo(request.tipo());
        impuesto.setPorDefecto(request.porDefecto());
        impuesto.setActivo(request.activo());

        Impuesto guardado = impuestoRepository.save(impuesto);
        if (guardado.isPorDefecto()) {
            impuestoRepository.limpiarPorDefectoExcepto(guardado.getId());
        }

        auditoriaService.registrar(
                "IMPUESTO",
                guardado.getId(),
                "EDITAR",
                ipHash,
                Map.of("codigo", guardado.getCodigo(), "tasa", guardado.getTasa(), "activo", guardado.isActivo())
        );
        return adminMapper.toImpuestoResponse(guardado);
    }

    @Transactional(readOnly = true)
    public PageResponse<SerieDocumentoResponse> listarSeries(
            TipoDocumentoSerie tipoDocumento,
            Boolean activo,
            int page,
            int size,
            String sort
    ) {
        Pageable pageable = PaginacionUtils.crearPageable(
                page, size, sort, CAMPOS_ORDEN_SERIE, "id", Sort.Direction.ASC
        );
        Specification<SerieDocumento> spec = (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (tipoDocumento != null) {
                predicados.add(cb.equal(root.get("tipoDocumento"), tipoDocumento));
            }
            if (activo != null) {
                predicados.add(cb.equal(root.get("activo"), activo));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };
        Page<SerieDocumentoResponse> pagina = serieRepository.findAll(spec, pageable)
                .map(adminMapper::toSerieResponse);
        return PageResponse.from(pagina);
    }

    @Transactional
    public SerieDocumentoResponse crearSerie(SerieDocumentoRequest request, String ipHash) {
        String codigoSerie = request.serie().trim().toUpperCase(Locale.ROOT);
        if (serieRepository.existsByTipoDocumentoAndSerieIgnoreCase(request.tipoDocumento(), codigoSerie)) {
            throw new ConflictoNegocioException(
                    "Ya existe la serie '" + codigoSerie + "' para el tipo " + request.tipoDocumento() + "."
            );
        }

        SerieDocumento serie = new SerieDocumento();
        serie.setTipoDocumento(request.tipoDocumento());
        serie.setSerie(codigoSerie);
        serie.setCorrelativoActual(0);
        serie.setLongitudCorrelativo(request.longitudCorrelativo());
        serie.setActivo(request.activo());

        SerieDocumento guardada = serieRepository.save(serie);
        auditoriaService.registrar(
                "SERIE_DOCUMENTO",
                guardada.getId(),
                "CREAR",
                ipHash,
                Map.of("tipo", guardada.getTipoDocumento().name(), "serie", guardada.getSerie())
        );
        return adminMapper.toSerieResponse(guardada);
    }

    @Transactional
    public SerieDocumentoResponse actualizarSerie(Long id, SerieDocumentoRequest request, String ipHash) {
        SerieDocumento serie = serieRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la serie con id " + id + "."));

        String codigoSerie = request.serie().trim().toUpperCase(Locale.ROOT);
        if (serieRepository.existsByTipoDocumentoAndSerieIgnoreCaseAndIdNot(
                request.tipoDocumento(), codigoSerie, id
        )) {
            throw new ConflictoNegocioException(
                    "Ya existe otra serie '" + codigoSerie + "' para el tipo " + request.tipoDocumento() + "."
            );
        }

        if (serie.getCorrelativoActual() > 0 && serie.getTipoDocumento() != request.tipoDocumento()) {
            throw new ReglaNegocioException(
                    "No se puede cambiar el tipo de documento de una serie que ya ha emitido correlativos."
            );
        }

        serie.setTipoDocumento(request.tipoDocumento());
        serie.setSerie(codigoSerie);
        serie.setLongitudCorrelativo(request.longitudCorrelativo());
        serie.setActivo(request.activo());

        SerieDocumento guardada = serieRepository.save(serie);
        auditoriaService.registrar(
                "SERIE_DOCUMENTO",
                guardada.getId(),
                "EDITAR",
                ipHash,
                Map.of("serie", guardada.getSerie(), "activo", guardada.isActivo())
        );
        return adminMapper.toSerieResponse(guardada);
    }

    private void validarCoherenciaTasaTipo(BigDecimal tasa, TipoImpuesto tipo) {
        if ((tipo == TipoImpuesto.EXONERADO || tipo == TipoImpuesto.INAFECTO)
                && tasa.compareTo(BigDecimal.ZERO) != 0) {
            throw new ReglaNegocioException(
                    "Los impuestos de tipo EXONERADO o INAFECTO deben tener tasa 0.00%."
            );
        }
    }

    private String limpiarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
