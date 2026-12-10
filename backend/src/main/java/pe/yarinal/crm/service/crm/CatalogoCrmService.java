package pe.yarinal.crm.service.crm;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.crm.request.EtiquetaRequest;
import pe.yarinal.crm.dto.crm.request.PropiedadDefRequest;
import pe.yarinal.crm.dto.crm.response.EtiquetaResponse;
import pe.yarinal.crm.dto.crm.response.PropiedadDefResponse;
import pe.yarinal.crm.entity.crm.Etiqueta;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.crm.PropiedadValor;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;
import pe.yarinal.crm.entity.enums.TipoDatoPropiedad;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.ReglaNegocioException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.mapper.CrmMapper;
import pe.yarinal.crm.repository.crm.EtiquetaRepository;
import pe.yarinal.crm.repository.crm.PropiedadDefRepository;
import pe.yarinal.crm.repository.crm.PropiedadValorRepository;
import pe.yarinal.crm.service.common.AuditoriaService;

@Service
public class CatalogoCrmService {

    private final EtiquetaRepository etiquetaRepository;
    private final PropiedadDefRepository propiedadDefRepository;
    private final PropiedadValorRepository propiedadValorRepository;
    private final CrmMapper crmMapper;
    private final AuditoriaService auditoriaService;

    public CatalogoCrmService(
            EtiquetaRepository etiquetaRepository,
            PropiedadDefRepository propiedadDefRepository,
            PropiedadValorRepository propiedadValorRepository,
            CrmMapper crmMapper,
            AuditoriaService auditoriaService
    ) {
        this.etiquetaRepository = etiquetaRepository;
        this.propiedadDefRepository = propiedadDefRepository;
        this.propiedadValorRepository = propiedadValorRepository;
        this.crmMapper = crmMapper;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<EtiquetaResponse> listarEtiquetas() {
        return etiquetaRepository.findAllByOrderByNombreAsc().stream()
                .map(crmMapper::toEtiquetaResponse)
                .toList();
    }

    @Transactional
    public EtiquetaResponse crearEtiqueta(EtiquetaRequest request, String ipHash) {
        String nombre = request.nombre().trim();
        if (etiquetaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoNegocioException("Ya existe una etiqueta con el nombre '" + nombre + "'.");
        }
        Etiqueta etiqueta = new Etiqueta();
        etiqueta.setNombre(nombre);
        etiqueta.setColor(request.color().trim().toUpperCase(Locale.ROOT));
        Etiqueta guardada = etiquetaRepository.save(etiqueta);

        auditoriaService.registrar(
                "ETIQUETA", guardada.getId(), "CREAR", ipHash, Map.of("nombre", guardada.getNombre())
        );
        return crmMapper.toEtiquetaResponse(guardada);
    }

    @Transactional
    public EtiquetaResponse actualizarEtiqueta(Long id, EtiquetaRequest request, String ipHash) {
        Etiqueta etiqueta = etiquetaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la etiqueta con id " + id + "."));
        String nombre = request.nombre().trim();
        if (etiquetaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictoNegocioException("Ya existe otra etiqueta con el nombre '" + nombre + "'.");
        }
        etiqueta.setNombre(nombre);
        etiqueta.setColor(request.color().trim().toUpperCase(Locale.ROOT));
        Etiqueta guardada = etiquetaRepository.save(etiqueta);

        auditoriaService.registrar(
                "ETIQUETA", guardada.getId(), "EDITAR", ipHash, Map.of("nombre", guardada.getNombre())
        );
        return crmMapper.toEtiquetaResponse(guardada);
    }

    @Transactional
    public void eliminarEtiqueta(Long id, String ipHash) {
        Etiqueta etiqueta = etiquetaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la etiqueta con id " + id + "."));
        etiquetaRepository.delete(etiqueta);
        auditoriaService.registrar(
                "ETIQUETA", id, "ELIMINAR", ipHash, Map.of("nombre", etiqueta.getNombre())
        );
    }

    public Set<Etiqueta> resolverEtiquetas(Set<Long> etiquetaIds) {
        if (etiquetaIds == null || etiquetaIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Etiqueta> encontradas = etiquetaRepository.findByIdIn(etiquetaIds);
        if (encontradas.size() != etiquetaIds.size()) {
            throw new SolicitudInvalidaException("Una o mas etiquetas seleccionadas no existen.");
        }
        return new LinkedHashSet<>(encontradas);
    }

    @Transactional(readOnly = true)
    public List<PropiedadDefResponse> listarDefinicionesPropiedad(
            EntidadPersonalizable entidadTipo,
            boolean soloActivas
    ) {
        List<PropiedadDef> lista = soloActivas
                ? propiedadDefRepository.findByEntidadTipoAndActivoTrueOrderByIdAsc(entidadTipo)
                : propiedadDefRepository.findByEntidadTipoOrderByIdAsc(entidadTipo);
        return lista.stream().map(crmMapper::toPropiedadDefResponse).toList();
    }

    @Transactional
    public PropiedadDefResponse crearDefinicionPropiedad(PropiedadDefRequest request, String ipHash) {
        String codigo = request.codigo().trim().toLowerCase(Locale.ROOT);
        if (propiedadDefRepository.existsByEntidadTipoAndCodigoIgnoreCase(request.entidadTipo(), codigo)) {
            throw new ConflictoNegocioException(
                    "Ya existe la propiedad personalizada '" + codigo + "' para " + request.entidadTipo() + "."
            );
        }
        List<String> opciones = normalizarOpciones(request.tipoDato(), request.opcionesJson());

        PropiedadDef def = new PropiedadDef();
        def.setEntidadTipo(request.entidadTipo());
        def.setCodigo(codigo);
        def.setEtiqueta(request.etiqueta().trim());
        def.setTipoDato(request.tipoDato());
        def.setObligatorio(request.obligatorio());
        def.setFiltrable(request.filtrable());
        def.setOpcionesJson(opciones);
        def.setActivo(request.activo());

        PropiedadDef guardada = propiedadDefRepository.save(def);
        auditoriaService.registrar(
                "PROPIEDAD_DEF",
                guardada.getId(),
                "CREAR",
                ipHash,
                Map.of("entidad", guardada.getEntidadTipo().name(), "codigo", guardada.getCodigo())
        );
        return crmMapper.toPropiedadDefResponse(guardada);
    }

    @Transactional
    public PropiedadDefResponse actualizarDefinicionPropiedad(
            Long id,
            PropiedadDefRequest request,
            String ipHash
    ) {
        PropiedadDef def = propiedadDefRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la propiedad con id " + id + "."));

        if (def.getEntidadTipo() != request.entidadTipo() || def.getTipoDato() != request.tipoDato()) {
            throw new ReglaNegocioException(
                    "No se puede alterar la entidad ni el tipo de dato base de una propiedad ya creada."
            );
        }

        String codigo = request.codigo().trim().toLowerCase(Locale.ROOT);
        if (propiedadDefRepository.existsByEntidadTipoAndCodigoIgnoreCaseAndIdNot(
                request.entidadTipo(), codigo, id
        )) {
            throw new ConflictoNegocioException(
                    "Ya existe otra propiedad personalizada con el codigo '" + codigo + "'."
            );
        }

        def.setCodigo(codigo);
        def.setEtiqueta(request.etiqueta().trim());
        def.setObligatorio(request.obligatorio());
        def.setFiltrable(request.filtrable());
        def.setOpcionesJson(normalizarOpciones(request.tipoDato(), request.opcionesJson()));
        def.setActivo(request.activo());

        PropiedadDef guardada = propiedadDefRepository.save(def);
        auditoriaService.registrar(
                "PROPIEDAD_DEF",
                guardada.getId(),
                "EDITAR",
                ipHash,
                Map.of("codigo", guardada.getCodigo(), "activo", guardada.isActivo())
        );
        return crmMapper.toPropiedadDefResponse(guardada);
    }

    @Transactional(readOnly = true)
    public Map<String, PropiedadDef> mapaDefinicionesFiltrables(EntidadPersonalizable entidadTipo) {
        Map<String, PropiedadDef> mapa = new LinkedHashMap<>();
        for (PropiedadDef def : propiedadDefRepository.findByEntidadTipoAndActivoTrueOrderByIdAsc(entidadTipo)) {
            if (def.isFiltrable()) {
                mapa.put(def.getCodigo().toLowerCase(Locale.ROOT), def);
            }
        }
        return mapa;
    }

    @Transactional
    public Map<String, String> sincronizarValoresEntidad(
            EntidadPersonalizable entidadTipo,
            Long entidadId,
            Map<String, String> valoresSolicitados
    ) {
        List<PropiedadDef> definicionesActivas =
                propiedadDefRepository.findByEntidadTipoAndActivoTrueOrderByIdAsc(entidadTipo);
        Map<String, PropiedadDef> porCodigo = new LinkedHashMap<>();
        for (PropiedadDef def : definicionesActivas) {
            porCodigo.put(def.getCodigo().toLowerCase(Locale.ROOT), def);
        }

        Map<String, String> normalizadosEntrada = new LinkedHashMap<>();
        if (valoresSolicitados != null) {
            for (Map.Entry<String, String> entry : valoresSolicitados.entrySet()) {
                String codigo = entry.getKey().trim().toLowerCase(Locale.ROOT);
                if (!porCodigo.containsKey(codigo)) {
                    throw new SolicitudInvalidaException(
                            "La propiedad personalizada '" + codigo + "' no existe o no esta activa para " + entidadTipo + "."
                    );
                }
                String valorLimpio = NormalizacionCrmUtils.limpiarOpcional(entry.getValue());
                if (valorLimpio != null) {
                    normalizadosEntrada.put(codigo, valorLimpio);
                }
            }
        }

        for (PropiedadDef def : definicionesActivas) {
            if (def.isObligatorio() && !normalizadosEntrada.containsKey(def.getCodigo())) {
                throw new SolicitudInvalidaException(
                        "La propiedad personalizada '" + def.getEtiqueta() + "' (" + def.getCodigo() + ") es obligatoria."
                );
            }
        }

        List<PropiedadValor> existentes =
                propiedadValorRepository.findConDefinicionByEntidadTipoAndEntidadId(entidadTipo, entidadId);
        Map<Long, PropiedadValor> existentePorDefId = new HashMap<>();
        for (PropiedadValor pv : existentes) {
            existentePorDefId.put(pv.getDefinicion().getId(), pv);
        }

        Instant ahora = Instant.now();
        Map<String, String> salida = new LinkedHashMap<>();

        for (PropiedadDef def : definicionesActivas) {
            String crudo = normalizadosEntrada.get(def.getCodigo());
            PropiedadValor existente = existentePorDefId.get(def.getId());

            if (crudo == null) {
                if (existente != null) {
                    propiedadValorRepository.delete(existente);
                }
                continue;
            }

            PropiedadValor destino = existente != null ? existente : new PropiedadValor();
            destino.setDefinicion(def);
            destino.setEntidadTipo(entidadTipo);
            destino.setEntidadId(entidadId);
            destino.setFechaActualizacion(ahora);
            asignarValorTipado(def, crudo, destino);

            PropiedadValor guardado = propiedadValorRepository.save(destino);
            salida.put(def.getCodigo(), guardado.valorComoTexto());
        }

        return salida;
    }

    @Transactional(readOnly = true)
    public Map<String, String> cargarMapaValoresEntidad(EntidadPersonalizable entidadTipo, Long entidadId) {
        Map<String, String> resultado = new LinkedHashMap<>();
        for (PropiedadValor pv : propiedadValorRepository.findConDefinicionByEntidadTipoAndEntidadId(entidadTipo, entidadId)) {
            if (pv.getDefinicion().isActivo()) {
                resultado.put(pv.getDefinicion().getCodigo(), pv.valorComoTexto());
            }
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public Map<Long, Map<String, String>> cargarMapaValoresPorLote(
            EntidadPersonalizable entidadTipo,
            Collection<Long> entidadIds
    ) {
        if (entidadIds == null || entidadIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Map<String, String>> porEntidad = new HashMap<>();
        for (PropiedadValor pv : propiedadValorRepository.findConDefinicionByEntidadTipoAndEntidadIdIn(
                entidadTipo, entidadIds
        )) {
            if (pv.getDefinicion().isActivo()) {
                porEntidad
                        .computeIfAbsent(pv.getEntidadId(), k -> new LinkedHashMap<>())
                        .put(pv.getDefinicion().getCodigo(), pv.valorComoTexto());
            }
        }
        return porEntidad;
    }

    private List<String> normalizarOpciones(TipoDatoPropiedad tipoDato, List<String> opcionesJson) {
        if (tipoDato != TipoDatoPropiedad.LISTA) {
            return null;
        }
        if (opcionesJson == null || opcionesJson.isEmpty()) {
            throw new SolicitudInvalidaException(
                    "Las propiedades personalizadas de tipo LISTA requieren al menos una opcion valida."
            );
        }
        return opcionesJson.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    private void asignarValorTipado(PropiedadDef def, String crudo, PropiedadValor destino) {
        destino.setValorTexto(null);
        destino.setValorNumero(null);
        destino.setValorFecha(null);
        destino.setValorBooleano(null);

        switch (def.getTipoDato()) {
            case TEXTO -> destino.setValorTexto(crudo);
            case LISTA -> {
                List<String> opciones = def.getOpcionesJson();
                String coincidencia = (opciones == null ? List.<String>of() : opciones).stream()
                        .filter(op -> op.equalsIgnoreCase(crudo))
                        .findFirst()
                        .orElseThrow(() -> new SolicitudInvalidaException(
                                "El valor '" + crudo + "' no es valido para la lista '" + def.getCodigo() + "'."
                        ));
                destino.setValorTexto(coincidencia);
            }
            case NUMERO -> {
                try {
                    destino.setValorNumero(new BigDecimal(crudo).setScale(4, RoundingMode.HALF_UP));
                } catch (NumberFormatException ex) {
                    throw new SolicitudInvalidaException(
                            "La propiedad '" + def.getCodigo() + "' requiere un numero valido."
                    );
                }
            }
            case FECHA -> {
                try {
                    destino.setValorFecha(LocalDate.parse(crudo));
                } catch (DateTimeParseException ex) {
                    throw new SolicitudInvalidaException(
                            "La propiedad '" + def.getCodigo() + "' requiere una fecha ISO (YYYY-MM-DD)."
                    );
                }
            }
            case BOOLEANO -> {
                String norm = crudo.toLowerCase(Locale.ROOT);
                if (!"true".equals(norm) && !"false".equals(norm)) {
                    throw new SolicitudInvalidaException(
                            "La propiedad '" + def.getCodigo() + "' requiere 'true' o 'false'."
                    );
                }
                destino.setValorBooleano(Boolean.parseBoolean(norm));
            }
        }
    }
}
