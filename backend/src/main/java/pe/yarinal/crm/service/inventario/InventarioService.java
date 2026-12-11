package pe.yarinal.crm.service.inventario;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.dto.inventario.InventarioDtos.*;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;
import pe.yarinal.crm.entity.enums.EstadoConteoFisico;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;
import pe.yarinal.crm.entity.enums.TipoMovimientoStock;
import pe.yarinal.crm.entity.enums.TipoProducto;
import pe.yarinal.crm.entity.inventario.*;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.catalogo.ProductoVarianteRepository;
import pe.yarinal.crm.repository.inventario.*;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;

@Service
public class InventarioService {

    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);

    private final AlmacenRepository almacenRepository;
    private final UbicacionRepository ubicacionRepository;
    private final LoteSerieRepository loteSerieRepository;
    private final ExistenciaRepository existenciaRepository;
    private final MovimientoStockRepository movimientoRepository;
    private final ReglaReabastecimientoRepository reglaRepository;
    private final ConteoFisicoRepository conteoRepository;
    private final ProductoVarianteRepository varianteRepository;
    private final UsuarioRepository usuarioRepository;
    private final NumeracionDocumentoService numeracionService;

    public InventarioService(
            AlmacenRepository almacenRepository,
            UbicacionRepository ubicacionRepository,
            LoteSerieRepository loteSerieRepository,
            ExistenciaRepository existenciaRepository,
            MovimientoStockRepository movimientoRepository,
            ReglaReabastecimientoRepository reglaRepository,
            ConteoFisicoRepository conteoRepository,
            ProductoVarianteRepository varianteRepository,
            UsuarioRepository usuarioRepository,
            NumeracionDocumentoService numeracionService
    ) {
        this.almacenRepository = almacenRepository;
        this.ubicacionRepository = ubicacionRepository;
        this.loteSerieRepository = loteSerieRepository;
        this.existenciaRepository = existenciaRepository;
        this.movimientoRepository = movimientoRepository;
        this.reglaRepository = reglaRepository;
        this.conteoRepository = conteoRepository;
        this.varianteRepository = varianteRepository;
        this.usuarioRepository = usuarioRepository;
        this.numeracionService = numeracionService;
    }

    @Transactional(readOnly = true)
    public List<AlmacenResponse> listarAlmacenes() {
        return almacenRepository.findAllByOrderByCodigoAsc().stream()
                .map(a -> new AlmacenResponse(a.getId(), a.getCodigo(), a.getNombre(), a.getDireccion(), a.getTipo(), a.isActivo()))
                .toList();
    }

    @Transactional
    public AlmacenResponse crearAlmacen(AlmacenRequest req) {
        String cod = req.codigo().trim().toUpperCase();
        if (almacenRepository.existsByCodigoIgnoreCase(cod)) {
            throw new ConflictoNegocioException("Ya existe un almacen con codigo '" + cod + "'.");
        }
        Almacen a = new Almacen();
        a.setCodigo(cod);
        a.setNombre(req.nombre().trim());
        a.setDireccion(NormalizacionCrmUtils.limpiarOpcional(req.direccion()));
        a.setTipo(req.tipo());
        a.setActivo(req.activo());
        Almacen g = almacenRepository.save(a);
        return new AlmacenResponse(g.getId(), g.getCodigo(), g.getNombre(), g.getDireccion(), g.getTipo(), g.isActivo());
    }

    @Transactional(readOnly = true)
    public List<UbicacionResponse> listarUbicaciones(Long almacenId) {
        List<Ubicacion> lista = almacenId != null
                ? ubicacionRepository.findByAlmacenIdOrderByCodigoAsc(almacenId)
                : ubicacionRepository.findAllByOrderByAlmacenIdAscCodigoAsc();
        return lista.stream()
                .map(u -> new UbicacionResponse(u.getId(), u.getAlmacen().getId(), u.getAlmacen().getCodigo(), u.getCodigo(), u.getNombre(), u.getTipo(), u.isActivo()))
                .toList();
    }

    @Transactional
    public UbicacionResponse crearUbicacion(UbicacionRequest req) {
        Almacen almacen = almacenRepository.findById(req.almacenId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el almacen con id " + req.almacenId() + "."));
        String cod = req.codigo().trim().toUpperCase();
        if (ubicacionRepository.existsByAlmacenIdAndCodigoIgnoreCase(almacen.getId(), cod)) {
            throw new ConflictoNegocioException("Ya existe la ubicacion '" + cod + "' en el almacen '" + almacen.getCodigo() + "'.");
        }
        Ubicacion u = new Ubicacion();
        u.setAlmacen(almacen);
        u.setCodigo(cod);
        u.setNombre(req.nombre().trim());
        u.setTipo(req.tipo());
        u.setActivo(req.activo());
        Ubicacion g = ubicacionRepository.save(u);
        return new UbicacionResponse(g.getId(), almacen.getId(), almacen.getCodigo(), g.getCodigo(), g.getNombre(), g.getTipo(), g.isActivo());
    }

    @Transactional(readOnly = true)
    public List<LoteSerieResponse> listarLotes(Long varianteId) {
        return loteSerieRepository.findByVarianteIdOrderByFechaVencimientoAscCodigoAsc(varianteId).stream()
                .map(l -> new LoteSerieResponse(
                        l.getId(), l.getVariante().getId(), l.getVariante().getSku(),
                        l.getCodigo(), l.getTipo(), l.getFechaFabricacion(), l.getFechaVencimiento(), l.isActivo()
                ))
                .toList();
    }

    @Transactional
    public LoteSerieResponse crearLote(LoteSerieRequest req) {
        ProductoVariante v = varianteRepository.findDetalleById(req.varianteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante con id " + req.varianteId() + "."));
        String cod = req.codigo().trim().toUpperCase();
        if (loteSerieRepository.existsByVarianteIdAndCodigoIgnoreCase(v.getId(), cod)) {
            throw new ConflictoNegocioException("Ya existe el lote/serie '" + cod + "' para el SKU '" + v.getSku() + "'.");
        }
        LoteSerie l = new LoteSerie();
        l.setVariante(v);
        l.setCodigo(cod);
        l.setTipo(req.tipo());
        l.setFechaFabricacion(req.fechaFabricacion());
        l.setFechaVencimiento(req.fechaVencimiento());
        l.setActivo(req.activo());
        LoteSerie g = loteSerieRepository.save(l);
        return new LoteSerieResponse(g.getId(), v.getId(), v.getSku(), g.getCodigo(), g.getTipo(), g.getFechaFabricacion(), g.getFechaVencimiento(), g.isActivo());
    }

    @Transactional(readOnly = true)
    public List<ExistenciaResponse> listarExistencias(Long almacenId, Long varianteId) {
        List<Existencia> lista;
        if (varianteId != null) {
            lista = existenciaRepository.findByVarianteIdOrderByUbicacionIdAscIdAsc(varianteId);
        } else if (almacenId != null) {
            lista = existenciaRepository.findByUbicacionAlmacenIdOrderByVarianteIdAscUbicacionIdAsc(almacenId);
        } else {
            lista = existenciaRepository.findAllByOrderByVarianteIdAscUbicacionIdAsc();
        }
        return lista.stream().map(this::toExistenciaResponse).toList();
    }

    /**
     * Registra un movimiento de stock INMUTABLE con bloqueo pesimista PESSIMISTIC_WRITE.
     * Ordena los locks de existencias por ID para prevenir deadlocks y rechaza cualquier stock negativo.
     */
    @Transactional
    public MovimientoStockResponse registrarMovimiento(MovimientoStockRequest req) {
        if (req.cantidad() == null || req.cantidad().compareTo(BigDecimal.ZERO) <= 0) {
            throw new SolicitudInvalidaException("La cantidad del movimiento debe ser mayor a 0.");
        }
        BigDecimal cantidad = req.cantidad().setScale(4, RoundingMode.HALF_UP);

        // Lock pesimista consistente a nivel de variante (serializa costo promedio y evita race conditions en insert)
        ProductoVariante variante = varianteRepository.bloquearParaStock(req.varianteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante con id " + req.varianteId() + "."));

        if (variante.getProducto().getTipo() == TipoProducto.SERVICIO) {
            throw new SolicitudInvalidaException("Los productos de tipo SERVICIO no controlan movimientos de inventario.");
        }

        LoteSerie lote = null;
        if (req.loteId() != null) {
            lote = loteSerieRepository.findById(req.loteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el lote/serie con id " + req.loteId() + "."));
            if (!lote.getVariante().getId().equals(variante.getId())) {
                throw new SolicitudInvalidaException("El lote indicado no corresponde a la variante " + variante.getSku() + ".");
            }
        }
        Long loteKey = lote != null ? lote.getId() : 0L;

        Ubicacion origen = req.ubicacionOrigenId() != null
                ? ubicacionRepository.findById(req.ubicacionOrigenId())
                        .orElseThrow(() -> new RecursoNoEncontradoException("No existe la ubicacion origen " + req.ubicacionOrigenId() + "."))
                : null;
        Ubicacion destino = req.ubicacionDestinoId() != null
                ? ubicacionRepository.findById(req.ubicacionDestinoId())
                        .orElseThrow(() -> new RecursoNoEncontradoException("No existe la ubicacion destino " + req.ubicacionDestinoId() + "."))
                : null;

        BigDecimal costoUnitario = req.costoUnitario() != null
                ? req.costoUnitario().setScale(4, RoundingMode.HALF_UP)
                : variante.getCostoPromedio();
        BigDecimal saldoResultante;

        switch (req.tipo()) {
            case ENTRADA, DEVOLUCION -> {
                if (destino == null) {
                    throw new SolicitudInvalidaException("El movimiento " + req.tipo() + " requiere ubicacionDestinoId.");
                }
                BigDecimal stockGlobalPrevio = existenciaRepository.sumarFisicoGlobalPorVariante(variante.getId());
                if (req.costoUnitario() != null && req.costoUnitario().compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal nuevoCosto = calcularCostoPromedioPonderado(
                            stockGlobalPrevio, variante.getCostoPromedio(), cantidad, costoUnitario
                    );
                    variante.setCostoPromedio(nuevoCosto);
                    varianteRepository.save(variante);
                }
                Existencia exDest = obtenerOBloquearOCrearExistencia(variante, destino, lote, loteKey);
                exDest.setCantFisica(exDest.getCantFisica().add(cantidad));
                exDest.setFechaActualizacion(Instant.now());
                existenciaRepository.save(exDest);
                saldoResultante = exDest.getCantFisica();
            }
            case SALIDA -> {
                if (origen == null) {
                    throw new SolicitudInvalidaException("El movimiento SALIDA requiere ubicacionOrigenId.");
                }
                Existencia exOrig = existenciaRepository.bloquearExistencia(variante.getId(), origen.getId(), loteKey)
                        .orElseThrow(() -> new ConflictoNegocioException(
                                "Stock insuficiente para SKU " + variante.getSku() + " en ubicacion " + origen.getCodigo() + " (disponible: 0)."
                        ));
                validarDisponibilidad(exOrig, cantidad, variante.getSku(), origen.getCodigo());
                exOrig.setCantFisica(exOrig.getCantFisica().subtract(cantidad));
                exOrig.setFechaActualizacion(Instant.now());
                existenciaRepository.save(exOrig);
                saldoResultante = exOrig.getCantFisica();
            }
            case TRANSFERENCIA -> {
                if (origen == null || destino == null) {
                    throw new SolicitudInvalidaException("TRANSFERENCIA requiere ubicacionOrigenId y ubicacionDestinoId.");
                }
                if (origen.getId().equals(destino.getId())) {
                    throw new SolicitudInvalidaException("La ubicacion origen y destino deben ser distintas.");
                }
                // Bloqueo ordenado por ID para prevenir deadlocks entre transferencias cruzadas
                Existencia exOrig = existenciaRepository.bloquearExistencia(variante.getId(), origen.getId(), loteKey)
                        .orElseThrow(() -> new ConflictoNegocioException(
                                "Stock insuficiente para transferir SKU " + variante.getSku() + " desde " + origen.getCodigo() + "."
                        ));
                Existencia exDest = obtenerOBloquearOCrearExistencia(variante, destino, lote, loteKey);
                List<Long> idsOrdenados = List.of(exOrig.getId(), exDest.getId()).stream()
                        .sorted(Comparator.naturalOrder())
                        .toList();
                existenciaRepository.bloquearPorIdsOrdenado(idsOrdenados);

                validarDisponibilidad(exOrig, cantidad, variante.getSku(), origen.getCodigo());
                exOrig.setCantFisica(exOrig.getCantFisica().subtract(cantidad));
                exOrig.setFechaActualizacion(Instant.now());
                exDest.setCantFisica(exDest.getCantFisica().add(cantidad));
                exDest.setFechaActualizacion(Instant.now());
                existenciaRepository.save(exOrig);
                existenciaRepository.save(exDest);
                saldoResultante = exDest.getCantFisica();
            }
            case AJUSTE -> {
                if (origen == null && destino == null) {
                    throw new SolicitudInvalidaException("AJUSTE requiere ubicacionDestinoId (sobrante) o ubicacionOrigenId (faltante).");
                }
                if (destino != null && origen == null) {
                    Existencia exDest = obtenerOBloquearOCrearExistencia(variante, destino, lote, loteKey);
                    exDest.setCantFisica(exDest.getCantFisica().add(cantidad));
                    exDest.setFechaActualizacion(Instant.now());
                    existenciaRepository.save(exDest);
                    saldoResultante = exDest.getCantFisica();
                } else if (origen != null && destino == null) {
                    Existencia exOrig = existenciaRepository.bloquearExistencia(variante.getId(), origen.getId(), loteKey)
                            .orElseThrow(() -> new ConflictoNegocioException(
                                    "Stock insuficiente para ajuste negativo de SKU " + variante.getSku() + "."
                            ));
                    validarDisponibilidad(exOrig, cantidad, variante.getSku(), origen.getCodigo());
                    exOrig.setCantFisica(exOrig.getCantFisica().subtract(cantidad));
                    exOrig.setFechaActualizacion(Instant.now());
                    existenciaRepository.save(exOrig);
                    saldoResultante = exOrig.getCantFisica();
                } else {
                    throw new SolicitudInvalidaException("AJUSTE no puede tener origen y destino simultaneamente; use TRANSFERENCIA.");
                }
            }
            default -> throw new SolicitudInvalidaException("Tipo de movimiento no soportado.");
        }

        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);
        MovimientoStock mov = new MovimientoStock();
        mov.setTipo(req.tipo());
        mov.setVariante(variante);
        mov.setUbicacionOrigen(origen);
        mov.setUbicacionDestino(destino);
        mov.setLote(lote);
        mov.setCantidad(cantidad);
        mov.setCostoUnitario(costoUnitario);
        mov.setSaldoResultante(saldoResultante.setScale(4, RoundingMode.HALF_UP));
        mov.setMotivo(req.motivo().trim());
        mov.setDocOrigenTipo(NormalizacionCrmUtils.limpiarOpcional(req.docOrigenTipo()));
        mov.setDocOrigenId(req.docOrigenId());
        mov.setUsuarioId(actual != null ? actual.id() : null);
        mov.setUsername(actual != null ? actual.username() : "sistema");
        mov.setFecha(Instant.now());

        return toMovimientoResponse(movimientoRepository.save(mov));
    }

    @Transactional(readOnly = true)
    public PageResponse<MovimientoStockResponse> consultarKardex(Long varianteId, int page, int size) {
        int tam = Math.min(Math.max(size, 1), 100);
        Page<MovimientoStock> pagina = varianteId != null
                ? movimientoRepository.findByVarianteIdOrderByFechaDescIdDesc(varianteId, PageRequest.of(Math.max(page, 0), tam))
                : movimientoRepository.findAllByOrderByFechaDescIdDesc(PageRequest.of(Math.max(page, 0), tam));
        return PageResponse.from(pagina.map(this::toMovimientoResponse));
    }

    @Transactional(readOnly = true)
    public ConciliacionKardexResponse conciliarKardex(Long varianteId) {
        ProductoVariante variante = varianteRepository.findDetalleById(varianteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante con id " + varianteId + "."));
        List<MovimientoStock> movs = movimientoRepository.findByVarianteIdOrderByFechaAscIdAsc(varianteId);
        BigDecimal suma = CERO;
        for (MovimientoStock m : movs) {
            switch (m.getTipo()) {
                case ENTRADA, DEVOLUCION -> suma = suma.add(m.getCantidad());
                case SALIDA -> suma = suma.subtract(m.getCantidad());
                case TRANSFERENCIA -> {
                    // Neutra a nivel de existencia global de la variante
                }
                case AJUSTE -> {
                    if (m.getUbicacionDestino() != null) {
                        suma = suma.add(m.getCantidad());
                    } else if (m.getUbicacionOrigen() != null) {
                        suma = suma.subtract(m.getCantidad());
                    }
                }
            }
        }
        BigDecimal existenciaTotal = existenciaRepository.sumarFisicoGlobalPorVariante(varianteId).setScale(4, RoundingMode.HALF_UP);
        suma = suma.setScale(4, RoundingMode.HALF_UP);
        return new ConciliacionKardexResponse(
                variante.getId(),
                variante.getSku(),
                suma,
                existenciaTotal,
                suma.compareTo(existenciaTotal) == 0
        );
    }

    @Transactional
    public AlertaReabastecimientoResponse crearReglaReabastecimiento(ReglaReabastecimientoRequest req) {
        if (req.stockMaximo().compareTo(req.stockMinimo()) < 0) {
            throw new SolicitudInvalidaException("El stock maximo debe ser mayor o igual al stock minimo.");
        }
        if (reglaRepository.existsByVarianteIdAndAlmacenId(req.varianteId(), req.almacenId())) {
            throw new ConflictoNegocioException("Ya existe una regla de reabastecimiento para esa variante y almacen.");
        }
        ProductoVariante v = varianteRepository.findDetalleById(req.varianteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante con id " + req.varianteId() + "."));
        Almacen a = almacenRepository.findById(req.almacenId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el almacen con id " + req.almacenId() + "."));

        ReglaReabastecimiento r = new ReglaReabastecimiento();
        r.setVariante(v);
        r.setAlmacen(a);
        r.setStockMinimo(req.stockMinimo().setScale(4, RoundingMode.HALF_UP));
        r.setStockMaximo(req.stockMaximo().setScale(4, RoundingMode.HALF_UP));
        r.setCantidadReorden(req.cantidadReorden().setScale(4, RoundingMode.HALF_UP));
        r.setActivo(req.activo());
        return toAlertaResponse(reglaRepository.save(r));
    }

    @Transactional(readOnly = true)
    public List<AlertaReabastecimientoResponse> listarAlertasReabastecimiento(boolean soloBajoStock) {
        return reglaRepository.findByActivoTrueOrderByAlmacenIdAscVarianteIdAsc().stream()
                .map(this::toAlertaResponse)
                .filter(a -> !soloBajoStock || a.alertaStockBajo())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConteoFisicoResponse> listarConteos() {
        return conteoRepository.findAllByOrderByFechaCreacionDescIdDesc().stream()
                .map(c -> toConteoResponse(conteoRepository.findDetalleById(c.getId()).orElse(c)))
                .toList();
    }

    @Transactional
    public ConteoFisicoResponse crearConteo(ConteoFisicoRequest req) {
        Almacen almacen = almacenRepository.findById(req.almacenId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el almacen con id " + req.almacenId() + "."));
        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.CNT, "CNT01");

        ConteoFisico conteo = new ConteoFisico();
        conteo.setSerie(num.serie());
        conteo.setNumero(num.correlativo());
        conteo.setCodigoDocumento(num.codigoFormateado());
        conteo.setAlmacen(almacen);
        conteo.setEstado(EstadoConteoFisico.EN_CONTEO);
        conteo.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));

        List<ConteoFisicoLinea> lineas = new ArrayList<>();
        for (ConteoLineaInput li : req.lineas()) {
            ProductoVariante v = varianteRepository.findDetalleById(li.varianteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante " + li.varianteId() + "."));
            Ubicacion u = ubicacionRepository.findById(li.ubicacionId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la ubicacion " + li.ubicacionId() + "."));
            if (!u.getAlmacen().getId().equals(almacen.getId())) {
                throw new SolicitudInvalidaException("La ubicacion " + u.getCodigo() + " no pertenece al almacen " + almacen.getCodigo() + ".");
            }
            LoteSerie lote = li.loteId() != null
                    ? loteSerieRepository.findById(li.loteId())
                            .orElseThrow(() -> new RecursoNoEncontradoException("No existe el lote " + li.loteId() + "."))
                    : null;
            Long loteKey = lote != null ? lote.getId() : 0L;
            BigDecimal cantSistema = existenciaRepository.bloquearExistencia(v.getId(), u.getId(), loteKey)
                    .map(Existencia::getCantFisica)
                    .orElse(CERO);
            BigDecimal cantContada = li.cantContada().setScale(4, RoundingMode.HALF_UP);

            ConteoFisicoLinea linea = new ConteoFisicoLinea();
            linea.setConteo(conteo);
            linea.setVariante(v);
            linea.setUbicacion(u);
            linea.setLote(lote);
            linea.setCantSistema(cantSistema);
            linea.setCantContada(cantContada);
            linea.setDiferencia(cantContada.subtract(cantSistema));
            lineas.add(linea);
        }
        conteo.setLineas(lineas);
        ConteoFisico guardado = conteoRepository.save(conteo);
        return toConteoResponse(conteoRepository.findDetalleById(guardado.getId()).orElse(guardado));
    }

    @Transactional
    public ConteoFisicoResponse aprobarConteo(Long conteoId) {
        ConteoFisico conteo = conteoRepository.findDetalleById(conteoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el conteo fisico con id " + conteoId + "."));
        if (conteo.getEstado() != EstadoConteoFisico.EN_CONTEO && conteo.getEstado() != EstadoConteoFisico.BORRADOR) {
            throw new ConflictoNegocioException("El conteo " + conteo.getCodigoDocumento() + " ya se encuentra en estado " + conteo.getEstado() + ".");
        }

        for (ConteoFisicoLinea linea : conteo.getLineas()) {
            BigDecimal diff = linea.getDiferencia();
            if (diff.compareTo(BigDecimal.ZERO) > 0) {
                registrarMovimiento(new MovimientoStockRequest(
                        TipoMovimientoStock.AJUSTE,
                        linea.getVariante().getId(),
                        null,
                        linea.getUbicacion().getId(),
                        linea.getLote() != null ? linea.getLote().getId() : null,
                        diff,
                        linea.getVariante().getCostoPromedio(),
                        "Ajuste positivo por aprobacion de conteo " + conteo.getCodigoDocumento(),
                        "CONTEO",
                        conteo.getId()
                ));
            } else if (diff.compareTo(BigDecimal.ZERO) < 0) {
                registrarMovimiento(new MovimientoStockRequest(
                        TipoMovimientoStock.AJUSTE,
                        linea.getVariante().getId(),
                        linea.getUbicacion().getId(),
                        null,
                        linea.getLote() != null ? linea.getLote().getId() : null,
                        diff.abs(),
                        linea.getVariante().getCostoPromedio(),
                        "Ajuste negativo por aprobacion de conteo " + conteo.getCodigoDocumento(),
                        "CONTEO",
                        conteo.getId()
                ));
            }
        }

        Usuario aprobador = SecurityUtils.obtenerPrincipalActual()
                .flatMap(p -> usuarioRepository.findById(p.id()))
                .orElse(null);
        conteo.setEstado(EstadoConteoFisico.APROBADO);
        conteo.setAprobadoPor(aprobador);
        conteo.setFechaAprobacion(Instant.now());
        conteoRepository.save(conteo);
        return toConteoResponse(conteoRepository.findDetalleById(conteoId).orElse(conteo));
    }

    public static BigDecimal calcularCostoPromedioPonderado(
            BigDecimal stockActual,
            BigDecimal costoActual,
            BigDecimal cantidadEntrada,
            BigDecimal costoEntrada
    ) {
        BigDecimal totalCantidad = stockActual.add(cantidadEntrada);
        if (totalCantidad.compareTo(BigDecimal.ZERO) <= 0) {
            return costoEntrada.setScale(4, RoundingMode.HALF_UP);
        }
        BigDecimal valorActual = stockActual.multiply(costoActual);
        BigDecimal valorEntrada = cantidadEntrada.multiply(costoEntrada);
        return valorActual.add(valorEntrada).divide(totalCantidad, 4, RoundingMode.HALF_UP);
    }

    private Existencia obtenerOBloquearOCrearExistencia(
            ProductoVariante variante,
            Ubicacion ubicacion,
            LoteSerie lote,
            Long loteKey
    ) {
        return existenciaRepository.bloquearExistencia(variante.getId(), ubicacion.getId(), loteKey)
                .orElseGet(() -> {
                    Existencia nueva = new Existencia();
                    nueva.setVariante(variante);
                    nueva.setUbicacion(ubicacion);
                    nueva.setLote(lote);
                    nueva.setLoteKey(loteKey);
                    nueva.setCantFisica(CERO);
                    nueva.setCantReservada(CERO);
                    nueva.setFechaActualizacion(Instant.now());
                    return existenciaRepository.saveAndFlush(nueva);
                });
    }

    private void validarDisponibilidad(Existencia ex, BigDecimal cantidad, String sku, String ubicCod) {
        BigDecimal disponible = ex.getCantDisponible();
        if (disponible.compareTo(cantidad) < 0) {
            throw new ConflictoNegocioException(
                    "Stock insuficiente para SKU " + sku + " en ubicacion " + ubicCod
                            + ": disponible " + disponible + ", solicitado " + cantidad + "."
            );
        }
    }

    private ExistenciaResponse toExistenciaResponse(Existencia e) {
        BigDecimal disponible = e.getCantDisponible().setScale(4, RoundingMode.HALF_UP);
        BigDecimal valorizado = e.getCantFisica().multiply(e.getVariante().getCostoPromedio()).setScale(2, RoundingMode.HALF_UP);
        return new ExistenciaResponse(
                e.getId(),
                e.getVariante().getId(),
                e.getVariante().getSku(),
                e.getVariante().getProducto().getNombre(),
                e.getVariante().getNombreVariante(),
                e.getUbicacion().getAlmacen().getId(),
                e.getUbicacion().getAlmacen().getNombre(),
                e.getUbicacion().getId(),
                e.getUbicacion().getCodigo(),
                e.getLote() != null ? e.getLote().getId() : null,
                e.getLote() != null ? e.getLote().getCodigo() : null,
                e.getLote() != null ? e.getLote().getFechaVencimiento() : null,
                e.getCantFisica(),
                e.getCantReservada(),
                disponible,
                e.getVariante().getCostoPromedio(),
                valorizado
        );
    }

    private MovimientoStockResponse toMovimientoResponse(MovimientoStock m) {
        return new MovimientoStockResponse(
                m.getId(),
                m.getTipo(),
                m.getVariante().getId(),
                m.getVariante().getSku(),
                m.getVariante().getNombreVariante(),
                m.getUbicacionOrigen() != null ? m.getUbicacionOrigen().getId() : null,
                m.getUbicacionOrigen() != null ? m.getUbicacionOrigen().getCodigo() : null,
                m.getUbicacionDestino() != null ? m.getUbicacionDestino().getId() : null,
                m.getUbicacionDestino() != null ? m.getUbicacionDestino().getCodigo() : null,
                m.getLote() != null ? m.getLote().getId() : null,
                m.getLote() != null ? m.getLote().getCodigo() : null,
                m.getCantidad(),
                m.getCostoUnitario(),
                m.getSaldoResultante(),
                m.getMotivo(),
                m.getDocOrigenTipo(),
                m.getDocOrigenId(),
                m.getUsername(),
                m.getFecha()
        );
    }

    private AlertaReabastecimientoResponse toAlertaResponse(ReglaReabastecimiento r) {
        BigDecimal disponible = existenciaRepository
                .sumarDisponiblePorVarianteYAlmacen(r.getVariante().getId(), r.getAlmacen().getId())
                .setScale(4, RoundingMode.HALF_UP);
        boolean bajo = disponible.compareTo(r.getStockMinimo()) < 0;
        return new AlertaReabastecimientoResponse(
                r.getId(),
                r.getVariante().getId(),
                r.getVariante().getSku(),
                r.getVariante().getNombreVariante(),
                r.getAlmacen().getId(),
                r.getAlmacen().getNombre(),
                disponible,
                r.getStockMinimo(),
                r.getStockMaximo(),
                r.getCantidadReorden(),
                bajo
        );
    }

    private ConteoFisicoResponse toConteoResponse(ConteoFisico c) {
        List<ConteoFisicoLineaResponse> lineas = c.getLineas().stream()
                .map(l -> new ConteoFisicoLineaResponse(
                        l.getId(),
                        l.getVariante().getId(),
                        l.getVariante().getSku(),
                        l.getUbicacion().getId(),
                        l.getUbicacion().getCodigo(),
                        l.getLote() != null ? l.getLote().getId() : null,
                        l.getCantSistema(),
                        l.getCantContada(),
                        l.getDiferencia()
                ))
                .toList();
        return new ConteoFisicoResponse(
                c.getId(),
                c.getCodigoDocumento(),
                c.getAlmacen().getId(),
                c.getAlmacen().getNombre(),
                c.getEstado(),
                c.getObservaciones(),
                c.getAprobadoPor() != null ? c.getAprobadoPor().getNombreCompleto() : null,
                c.getFechaAprobacion(),
                lineas,
                c.getFechaCreacion()
        );
    }
}
