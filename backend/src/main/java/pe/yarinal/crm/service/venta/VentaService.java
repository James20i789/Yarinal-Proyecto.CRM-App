package pe.yarinal.crm.service.venta;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.PrecioResueltoResponse;
import pe.yarinal.crm.dto.venta.VentaDtos.*;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.catalogo.ListaPrecio;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.crm.Empresa;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.entity.inventario.Almacen;
import pe.yarinal.crm.entity.inventario.Existencia;
import pe.yarinal.crm.entity.inventario.MovimientoStock;
import pe.yarinal.crm.entity.pipeline.Oportunidad;
import pe.yarinal.crm.entity.venta.*;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.repository.catalogo.ListaPrecioRepository;
import pe.yarinal.crm.repository.catalogo.ProductoVarianteRepository;
import pe.yarinal.crm.repository.crm.ContactoRepository;
import pe.yarinal.crm.repository.crm.EmpresaRepository;
import pe.yarinal.crm.repository.inventario.AlmacenRepository;
import pe.yarinal.crm.repository.inventario.ExistenciaRepository;
import pe.yarinal.crm.repository.inventario.MovimientoStockRepository;
import pe.yarinal.crm.repository.pipeline.OportunidadRepository;
import pe.yarinal.crm.repository.venta.*;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.catalogo.CatalogoService;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;
import pe.yarinal.crm.service.lead.EstadoHistorialService;

@Service
public class VentaService {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final CotizacionRepository cotizacionRepository;
    private final PedidoRepository pedidoRepository;
    private final ReservaStockRepository reservaRepository;
    private final EntregaVentaRepository entregaRepository;
    private final ContactoRepository contactoRepository;
    private final EmpresaRepository empresaRepository;
    private final OportunidadRepository oportunidadRepository;
    private final ListaPrecioRepository listaPrecioRepository;
    private final AlmacenRepository almacenRepository;
    private final ProductoVarianteRepository varianteRepository;
    private final ExistenciaRepository existenciaRepository;
    private final MovimientoStockRepository movimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CatalogoService catalogoService;
    private final NumeracionDocumentoService numeracionService;
    private final EstadoHistorialService estadoHistorialService;

    public VentaService(
            CotizacionRepository cotizacionRepository,
            PedidoRepository pedidoRepository,
            ReservaStockRepository reservaRepository,
            EntregaVentaRepository entregaRepository,
            ContactoRepository contactoRepository,
            EmpresaRepository empresaRepository,
            OportunidadRepository oportunidadRepository,
            ListaPrecioRepository listaPrecioRepository,
            AlmacenRepository almacenRepository,
            ProductoVarianteRepository varianteRepository,
            ExistenciaRepository existenciaRepository,
            MovimientoStockRepository movimientoRepository,
            UsuarioRepository usuarioRepository,
            CatalogoService catalogoService,
            NumeracionDocumentoService numeracionService,
            EstadoHistorialService estadoHistorialService
    ) {
        this.cotizacionRepository = cotizacionRepository;
        this.pedidoRepository = pedidoRepository;
        this.reservaRepository = reservaRepository;
        this.entregaRepository = entregaRepository;
        this.contactoRepository = contactoRepository;
        this.empresaRepository = empresaRepository;
        this.oportunidadRepository = oportunidadRepository;
        this.listaPrecioRepository = listaPrecioRepository;
        this.almacenRepository = almacenRepository;
        this.varianteRepository = varianteRepository;
        this.existenciaRepository = existenciaRepository;
        this.movimientoRepository = movimientoRepository;
        this.usuarioRepository = usuarioRepository;
        this.catalogoService = catalogoService;
        this.numeracionService = numeracionService;
        this.estadoHistorialService = estadoHistorialService;
    }

    // ==================== COTIZACIONES ====================

    @Transactional(readOnly = true)
    public List<CotizacionResponse> listarCotizaciones() {
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        return cotizacionRepository.findAllByOrderByFechaCreacionDescIdDesc().stream()
                .filter(c -> restringido == null
                        || (c.getPropietario() != null && restringido.equals(c.getPropietario().getId())))
                .map(this::toCotizacionResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CotizacionResponse obtenerCotizacion(Long id) {
        Cotizacion c = cotizacionRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cotizacion con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                c.getPropietario() != null ? c.getPropietario().getId() : null
        );
        return toCotizacionResponse(c);
    }

    @Transactional
    public CotizacionResponse crearCotizacion(CotizacionRequest req) {
        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.COT, "COT01");
        return guardarCotizacionConVersion(num.serie(), num.correlativo(), 1, num.codigoFormateado(), req);
    }

    @Transactional
    public CotizacionResponse crearNuevaVersionCotizacion(Long cotizacionOrigenId, CotizacionRequest req) {
        Cotizacion orig = cotizacionRepository.findDetalleById(cotizacionOrigenId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cotizacion con id " + cotizacionOrigenId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                orig.getPropietario() != null ? orig.getPropietario().getId() : null
        );
        int siguienteVer = cotizacionRepository.countBySerieAndNumero(orig.getSerie(), orig.getNumero()) + 1;
        String codigoBase = orig.getSerie() + "-" + String.format("%06d", orig.getNumero()) + "-v" + siguienteVer;
        return guardarCotizacionConVersion(orig.getSerie(), orig.getNumero(), siguienteVer, codigoBase, req);
    }

    @Transactional
    public CotizacionResponse cambiarEstadoCotizacion(Long id, EstadoCotizacion destino, String motivo) {
        Cotizacion c = cotizacionRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cotizacion con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                c.getPropietario() != null ? c.getPropietario().getId() : null
        );
        EstadoCotizacion actual = c.getEstado();
        boolean valida = switch (actual) {
            case BORRADOR -> destino == EstadoCotizacion.ENVIADA || destino == EstadoCotizacion.VENCIDA;
            case ENVIADA -> destino == EstadoCotizacion.ACEPTADA || destino == EstadoCotizacion.RECHAZADA || destino == EstadoCotizacion.VENCIDA;
            default -> false;
        };
        if (!valida) {
            throw new ConflictoNegocioException("Transicion de cotizacion invalida: " + actual + " -> " + destino + ".");
        }
        if (destino == EstadoCotizacion.ACEPTADA && c.getFechaVigencia().isBefore(LocalDate.now())) {
            throw new ConflictoNegocioException("No se puede aceptar una cotizacion cuya fecha de vigencia ya expiro.");
        }
        c.setEstado(destino);
        cotizacionRepository.save(c);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.COTIZACION, c.getId(), actual.name(), destino.name(), motivo
        );
        return toCotizacionResponse(c);
    }

    @Transactional
    public PedidoResponse convertirCotizacionAPedido(Long cotizacionId, ConvertirCotizacionRequest req) {
        Cotizacion cot = cotizacionRepository.findDetalleById(cotizacionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cotizacion con id " + cotizacionId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                cot.getPropietario() != null ? cot.getPropietario().getId() : null
        );
        if (cot.getEstado() != EstadoCotizacion.ACEPTADA) {
            throw new ConflictoNegocioException("Solo se pueden convertir a pedido las cotizaciones en estado ACEPTADA.");
        }
        Almacen almacen = almacenRepository.findById(req.almacenId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el almacen con id " + req.almacenId() + "."));

        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.PED, "PED01");

        Pedido pedido = new Pedido();
        pedido.setSerie(num.serie());
        pedido.setNumero(num.correlativo());
        pedido.setCodigoDocumento(num.codigoFormateado());
        pedido.setCotizacion(cot);
        pedido.setContacto(cot.getContacto());
        pedido.setEmpresa(cot.getEmpresa());
        pedido.setAlmacen(almacen);
        pedido.setEstado(EstadoPedido.BORRADOR);
        pedido.setMoneda(cot.getMoneda());
        pedido.setDescuentoGlobalPct(cot.getDescuentoGlobalPct());
        pedido.setPropietario(cot.getPropietario() != null ? cot.getPropietario() : obtenerUsuarioActual());
        pedido.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));

        // Congela los precios unitarios de la cotizacion aceptada y recalcula en servidor
        List<PedidoLinea> lineas = new ArrayList<>();
        for (CotizacionLinea cl : cot.getLineas()) {
            PedidoLinea pl = new PedidoLinea();
            pl.setPedido(pedido);
            pl.setVariante(cl.getVariante());
            pl.setDescripcion(cl.getDescripcion());
            pl.setCantidad(cl.getCantidad());
            pl.setCantEntregada(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
            pl.setCantFacturada(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
            pl.setPrecioUnitario(cl.getPrecioUnitario());
            pl.setDescuentoPct(cl.getDescuentoPct());
            pl.setTasaImpuesto(cl.getTasaImpuesto());
            lineas.add(pl);
        }
        pedido.setLineas(lineas);
        recalcularTotalesPedido(pedido);

        Pedido guardado = pedidoRepository.save(pedido);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.PEDIDO, guardado.getId(), null, EstadoPedido.BORRADOR.name(),
                "Convertido desde cotizacion " + cot.getCodigoDocumento()
        );
        return obtenerPedido(guardado.getId());
    }

    // ==================== PEDIDOS, RESERVAS Y ENTREGAS ====================

    @Transactional(readOnly = true)
    public List<PedidoResponse> listarPedidos() {
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        return pedidoRepository.findAllByOrderByFechaCreacionDescIdDesc().stream()
                .filter(p -> restringido == null
                        || (p.getPropietario() != null && restringido.equals(p.getPropietario().getId())))
                .map(this::toPedidoResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PedidoResponse obtenerPedido(Long id) {
        Pedido p = pedidoRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                p.getPropietario() != null ? p.getPropietario().getId() : null
        );
        return toPedidoResponse(p);
    }

    @Transactional
    public PedidoResponse crearPedidoDirecto(PedidoRequest req) {
        Almacen almacen = almacenRepository.findById(req.almacenId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el almacen con id " + req.almacenId() + "."));
        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.PED, "PED01");

        Pedido pedido = new Pedido();
        pedido.setSerie(num.serie());
        pedido.setNumero(num.correlativo());
        pedido.setCodigoDocumento(num.codigoFormateado());
        pedido.setAlmacen(almacen);
        pedido.setEstado(EstadoPedido.BORRADOR);
        pedido.setMoneda(req.moneda() != null && !req.moneda().isBlank() ? req.moneda().trim().toUpperCase() : "PEN");
        pedido.setDescuentoGlobalPct(req.descuentoGlobalPct() != null ? req.descuentoGlobalPct().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        pedido.setPropietario(obtenerUsuarioActual());
        pedido.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));

        if (req.contactoId() != null) {
            Contacto c = contactoRepository.findById(req.contactoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto " + req.contactoId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    c.getPropietario() != null ? c.getPropietario().getId() : null
            );
            pedido.setContacto(c);
        }
        if (req.empresaId() != null) {
            Empresa e = empresaRepository.findById(req.empresaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa " + req.empresaId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    e.getPropietario() != null ? e.getPropietario().getId() : null
            );
            pedido.setEmpresa(e);
        }

        List<PedidoLinea> lineas = new ArrayList<>();
        for (LineaVentaInput li : req.lineas()) {
            ProductoVariante var = varianteRepository.findDetalleById(li.varianteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante " + li.varianteId() + "."));
            BigDecimal cant = li.cantidad().setScale(4, RoundingMode.HALF_UP);
            BigDecimal precioUnit = resolverPrecioUnitarioLinea(var, req.listaPrecioId(), cant, li.precioUnitarioOpcional());
            BigDecimal descPct = li.descuentoPct() != null ? li.descuentoPct().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

            PedidoLinea pl = new PedidoLinea();
            pl.setPedido(pedido);
            pl.setVariante(var);
            pl.setDescripcion(var.getNombreVariante());
            pl.setCantidad(cant);
            pl.setCantEntregada(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
            pl.setCantFacturada(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
            pl.setPrecioUnitario(precioUnit);
            pl.setDescuentoPct(descPct);
            pl.setTasaImpuesto(var.getProducto().getImpuesto().getTasa());
            lineas.add(pl);
        }
        pedido.setLineas(lineas);
        recalcularTotalesPedido(pedido);

        Pedido guardado = pedidoRepository.save(pedido);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.PEDIDO, guardado.getId(), null, EstadoPedido.BORRADOR.name(),
                "Creacion directa de pedido " + guardado.getCodigoDocumento()
        );
        return obtenerPedido(guardado.getId());
    }

    /**
     * Confirma un pedido reservando stock de forma atomica con PESSIMISTIC_WRITE ordenado por varianteId/existenciaId.
     * Si alguna linea no tiene stock disponible suficiente, lanza 409 Conflict y hace rollback completo.
     */
    @Transactional
    public PedidoResponse confirmarPedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.findDetalleById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido con id " + pedidoId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                pedido.getPropietario() != null ? pedido.getPropietario().getId() : null
        );
        if (pedido.getEstado() != EstadoPedido.BORRADOR) {
            throw new ConflictoNegocioException("Solo se pueden confirmar pedidos en estado BORRADOR.");
        }

        // Ordenar lineas por varianteId ASC para evitar deadlocks entre pedidos concurrentes
        List<PedidoLinea> lineasOrdenadas = pedido.getLineas().stream()
                .sorted(Comparator.comparing(l -> l.getVariante().getId()))
                .toList();

        for (PedidoLinea linea : lineasOrdenadas) {
            ProductoVariante variante = varianteRepository.bloquearParaStock(linea.getVariante().getId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante " + linea.getVariante().getId() + "."));
            if (variante.getProducto().getTipo() != TipoProducto.ALMACENABLE) {
                continue;
            }

            List<Existencia> disponibles = existenciaRepository.bloquearDisponiblesEnAlmacenOrdenado(
                    variante.getId(), pedido.getAlmacen().getId()
            );
            BigDecimal porReservar = linea.getCantidad();
            for (Existencia ex : disponibles) {
                if (porReservar.compareTo(BigDecimal.ZERO) <= 0) {
                    break;
                }
                BigDecimal disp = ex.getCantDisponible();
                if (disp.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                BigDecimal tomar = disp.min(porReservar);
                ex.setCantReservada(ex.getCantReservada().add(tomar));
                ex.setFechaActualizacion(Instant.now());
                existenciaRepository.save(ex);

                ReservaStock res = new ReservaStock();
                res.setPedido(pedido);
                res.setPedidoLinea(linea);
                res.setExistencia(ex);
                res.setCantidadReservada(tomar);
                res.setCantidadDespachada(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
                res.setActiva(true);
                reservaRepository.save(res);

                porReservar = porReservar.subtract(tomar);
            }

            if (porReservar.compareTo(BigDecimal.ZERO) > 0) {
                throw new ConflictoNegocioException(
                        "Stock insuficiente en almacen '" + pedido.getAlmacen().getNombre()
                                + "' para reservar SKU " + variante.getSku()
                                + " (faltante: " + porReservar + ")."
                );
            }
        }

        pedido.setEstado(EstadoPedido.CONFIRMADO);
        pedidoRepository.save(pedido);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.PEDIDO, pedido.getId(), EstadoPedido.BORRADOR.name(),
                EstadoPedido.CONFIRMADO.name(), "Confirmacion y reserva atomica de stock"
        );
        return toPedidoResponse(pedido);
    }

    @Transactional
    public EntregaVentaResponse registrarEntrega(Long pedidoId, EntregaVentaRequest req) {
        Pedido pedido = pedidoRepository.findDetalleById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido con id " + pedidoId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                pedido.getPropietario() != null ? pedido.getPropietario().getId() : null
        );
        if (pedido.getEstado() != EstadoPedido.CONFIRMADO
                && pedido.getEstado() != EstadoPedido.EN_PREPARACION
                && pedido.getEstado() != EstadoPedido.ENTREGADO_PARCIAL) {
            throw new ConflictoNegocioException("No se puede registrar entrega en estado " + pedido.getEstado() + ".");
        }

        Map<Long, PedidoLinea> lineasMap = pedido.getLineas().stream()
                .collect(Collectors.toMap(PedidoLinea::getId, Function.identity()));

        NumeracionDocumentoService.NumeroEmitido numEnt = numeracionService.siguienteNumero(TipoDocumentoSerie.ENT, "ENT01");
        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);

        EntregaVenta entrega = new EntregaVenta();
        entrega.setSerie(numEnt.serie());
        entrega.setNumero(numEnt.correlativo());
        entrega.setCodigoDocumento(numEnt.codigoFormateado());
        entrega.setPedido(pedido);
        entrega.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));
        entrega.setUsuarioId(actual != null ? actual.id() : null);
        entrega.setUsername(actual != null ? actual.username() : "sistema");
        entrega.setFechaEntrega(Instant.now());
        EntregaVenta entregaGuardada = entregaRepository.save(entrega);

        for (EntregaLineaInput eli : req.lineas()) {
            PedidoLinea linea = lineasMap.get(eli.pedidoLineaId());
            if (linea == null) {
                throw new SolicitudInvalidaException("La linea " + eli.pedidoLineaId() + " no pertenece al pedido " + pedido.getCodigoDocumento() + ".");
            }
            BigDecimal cantEntregar = eli.cantidadEntregar().setScale(4, RoundingMode.HALF_UP);
            BigDecimal pendiente = linea.getCantidad().subtract(linea.getCantEntregada());
            if (cantEntregar.compareTo(pendiente) > 0) {
                throw new SolicitudInvalidaException(
                        "La cantidad a entregar (" + cantEntregar + ") supera lo pendiente (" + pendiente + ")."
                );
            }

            ProductoVariante variante = varianteRepository.bloquearParaStock(linea.getVariante().getId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante."));

            if (variante.getProducto().getTipo() == TipoProducto.ALMACENABLE) {
                List<ReservaStock> reservas = reservaRepository.findByPedidoLineaIdAndActivaTrueOrderByIdAsc(linea.getId());
                List<Long> existIds = reservas.stream().map(r -> r.getExistencia().getId()).distinct().sorted().toList();
                Map<Long, Existencia> existBloq = existenciaRepository.bloquearPorIdsOrdenado(existIds).stream()
                        .collect(Collectors.toMap(Existencia::getId, Function.identity()));

                BigDecimal porDespachar = cantEntregar;
                for (ReservaStock res : reservas) {
                    if (porDespachar.compareTo(BigDecimal.ZERO) <= 0) {
                        break;
                    }
                    BigDecimal pendRes = res.getCantidadPendiente();
                    if (pendRes.compareTo(BigDecimal.ZERO) <= 0) {
                        continue;
                    }
                    BigDecimal desp = pendRes.min(porDespachar);
                    Existencia ex = existBloq.get(res.getExistencia().getId());

                    ex.setCantFisica(ex.getCantFisica().subtract(desp));
                    ex.setCantReservada(ex.getCantReservada().subtract(desp));
                    ex.setFechaActualizacion(Instant.now());
                    existenciaRepository.save(ex);

                    res.setCantidadDespachada(res.getCantidadDespachada().add(desp));
                    if (res.getCantidadPendiente().compareTo(BigDecimal.ZERO) <= 0) {
                        res.setActiva(false);
                    }
                    reservaRepository.save(res);

                    // Movimiento inmutable SALIDA en kardex
                    MovimientoStock mov = new MovimientoStock();
                    mov.setTipo(TipoMovimientoStock.SALIDA);
                    mov.setVariante(variante);
                    mov.setUbicacionOrigen(ex.getUbicacion());
                    mov.setLote(ex.getLote());
                    mov.setCantidad(desp);
                    mov.setCostoUnitario(variante.getCostoPromedio());
                    mov.setSaldoResultante(ex.getCantFisica());
                    mov.setMotivo("Entrega " + entregaGuardada.getCodigoDocumento() + " de Pedido " + pedido.getCodigoDocumento());
                    mov.setDocOrigenTipo("ENTREGA");
                    mov.setDocOrigenId(entregaGuardada.getId());
                    mov.setUsuarioId(actual != null ? actual.id() : null);
                    mov.setUsername(actual != null ? actual.username() : "sistema");
                    mov.setFecha(Instant.now());
                    movimientoRepository.save(mov);

                    porDespachar = porDespachar.subtract(desp);
                }

                if (porDespachar.compareTo(BigDecimal.ZERO) > 0) {
                    throw new ConflictoNegocioException("Reservas insuficientes para completar la entrega del SKU " + variante.getSku() + ".");
                }
            }

            linea.setCantEntregada(linea.getCantEntregada().add(cantEntregar));
        }

        boolean completo = pedido.getLineas().stream()
                .allMatch(l -> l.getCantEntregada().compareTo(l.getCantidad()) >= 0);
        EstadoPedido anterior = pedido.getEstado();
        EstadoPedido nuevo = completo ? EstadoPedido.ENTREGADO : EstadoPedido.ENTREGADO_PARCIAL;
        pedido.setEstado(nuevo);
        pedidoRepository.save(pedido);

        if (anterior != nuevo) {
            estadoHistorialService.registrarTransicion(
                    EntidadEstadoHistorial.PEDIDO, pedido.getId(), anterior.name(), nuevo.name(),
                    "Entrega " + entregaGuardada.getCodigoDocumento()
            );
        }

        return new EntregaVentaResponse(
                entregaGuardada.getId(),
                entregaGuardada.getCodigoDocumento(),
                pedido.getId(),
                pedido.getCodigoDocumento(),
                nuevo,
                entregaGuardada.getObservaciones(),
                entregaGuardada.getUsername(),
                entregaGuardada.getFechaEntrega()
        );
    }

    @Transactional
    public PedidoResponse cancelarPedido(Long pedidoId, String motivo) {
        Pedido pedido = pedidoRepository.findDetalleById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido con id " + pedidoId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                pedido.getPropietario() != null ? pedido.getPropietario().getId() : null
        );
        if (pedido.getEstado() != EstadoPedido.BORRADOR
                && pedido.getEstado() != EstadoPedido.CONFIRMADO
                && pedido.getEstado() != EstadoPedido.EN_PREPARACION) {
            throw new ConflictoNegocioException(
                    "No se puede cancelar un pedido en estado " + pedido.getEstado() + " (ya tiene entregas o facturacion)."
            );
        }

        List<ReservaStock> reservasActivas = reservaRepository.findByPedidoIdAndActivaTrueOrderByIdAsc(pedido.getId());
        if (!reservasActivas.isEmpty()) {
            List<Long> existIds = reservasActivas.stream().map(r -> r.getExistencia().getId()).distinct().sorted().toList();
            Map<Long, Existencia> existBloq = existenciaRepository.bloquearPorIdsOrdenado(existIds).stream()
                    .collect(Collectors.toMap(Existencia::getId, Function.identity()));
            for (ReservaStock res : reservasActivas) {
                BigDecimal pendiente = res.getCantidadPendiente();
                if (pendiente.compareTo(BigDecimal.ZERO) > 0) {
                    Existencia ex = existBloq.get(res.getExistencia().getId());
                    ex.setCantReservada(ex.getCantReservada().subtract(pendiente).max(BigDecimal.ZERO));
                    ex.setFechaActualizacion(Instant.now());
                    existenciaRepository.save(ex);
                }
                res.setActiva(false);
                reservaRepository.save(res);
            }
        }

        EstadoPedido anterior = pedido.getEstado();
        pedido.setEstado(EstadoPedido.CANCELADO);
        pedidoRepository.save(pedido);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.PEDIDO, pedido.getId(), anterior.name(), EstadoPedido.CANCELADO.name(),
                motivo != null && !motivo.isBlank() ? motivo : "Cancelacion de pedido y liberacion de reservas"
        );
        return toPedidoResponse(pedido);
    }

    // ==================== HELPERS DE CALCULO EN SERVIDOR ====================

    private CotizacionResponse guardarCotizacionConVersion(
            String serie,
            int numero,
            int versionDoc,
            String codigoDoc,
            CotizacionRequest req
    ) {
        Cotizacion cot = new Cotizacion();
        cot.setSerie(serie);
        cot.setNumero(numero);
        cot.setVersionDoc(versionDoc);
        cot.setCodigoDocumento(codigoDoc);
        cot.setTokenPublico(UUID.randomUUID().toString().replace("-", ""));
        cot.setEstado(EstadoCotizacion.BORRADOR);
        cot.setMoneda(req.moneda() != null && !req.moneda().isBlank() ? req.moneda().trim().toUpperCase() : "PEN");
        cot.setFechaVigencia(req.fechaVigencia());
        cot.setDescuentoGlobalPct(req.descuentoGlobalPct() != null ? req.descuentoGlobalPct().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        cot.setPropietario(obtenerUsuarioActual());
        cot.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));

        if (req.contactoId() != null) {
            Contacto c = contactoRepository.findById(req.contactoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto " + req.contactoId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    c.getPropietario() != null ? c.getPropietario().getId() : null
            );
            cot.setContacto(c);
        }
        if (req.empresaId() != null) {
            Empresa e = empresaRepository.findById(req.empresaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la empresa " + req.empresaId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    e.getPropietario() != null ? e.getPropietario().getId() : null
            );
            cot.setEmpresa(e);
        }
        if (req.oportunidadId() != null) {
            Oportunidad op = oportunidadRepository.findById(req.oportunidadId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la oportunidad " + req.oportunidadId() + "."));
            NormalizacionCrmUtils.verificarAccesoPropietario(
                    op.getPropietario() != null ? op.getPropietario().getId() : null
            );
            cot.setOportunidad(op);
        }
        if (req.listaPrecioId() != null) {
            ListaPrecio lp = listaPrecioRepository.findById(req.listaPrecioId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la lista de precios " + req.listaPrecioId() + "."));
            cot.setListaPrecio(lp);
        }

        BigDecimal factorGlobal = CIEN.subtract(cot.getDescuentoGlobalPct()).divide(CIEN, 6, RoundingMode.HALF_UP);
        BigDecimal sumBruto = BigDecimal.ZERO;
        BigDecimal sumSubNeto = BigDecimal.ZERO;
        BigDecimal sumImpuesto = BigDecimal.ZERO;
        List<CotizacionLinea> lineas = new ArrayList<>();

        for (LineaVentaInput li : req.lineas()) {
            ProductoVariante var = varianteRepository.findDetalleById(li.varianteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante " + li.varianteId() + "."));
            BigDecimal cant = li.cantidad().setScale(4, RoundingMode.HALF_UP);
            BigDecimal precioUnit = resolverPrecioUnitarioLinea(var, req.listaPrecioId(), cant, li.precioUnitarioOpcional());
            BigDecimal descPct = li.descuentoPct() != null ? li.descuentoPct().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            BigDecimal tasa = var.getProducto().getImpuesto().getTasa();

            BigDecimal brutoLinea = cant.multiply(precioUnit).setScale(2, RoundingMode.HALF_UP);
            BigDecimal factorLinea = CIEN.subtract(descPct).divide(CIEN, 6, RoundingMode.HALF_UP);
            BigDecimal netoLinea = brutoLinea.multiply(factorLinea).multiply(factorGlobal).setScale(2, RoundingMode.HALF_UP);
            BigDecimal impLinea = netoLinea.multiply(tasa).divide(CIEN, 2, RoundingMode.HALF_UP);
            BigDecimal totLinea = netoLinea.add(impLinea);

            CotizacionLinea cl = new CotizacionLinea();
            cl.setCotizacion(cot);
            cl.setVariante(var);
            cl.setDescripcion(var.getNombreVariante());
            cl.setCantidad(cant);
            cl.setPrecioUnitario(precioUnit);
            cl.setDescuentoPct(descPct);
            cl.setTasaImpuesto(tasa);
            cl.setSubtotal(netoLinea);
            cl.setImpuestoMonto(impLinea);
            cl.setTotalLinea(totLinea);
            lineas.add(cl);

            sumBruto = sumBruto.add(brutoLinea);
            sumSubNeto = sumSubNeto.add(netoLinea);
            sumImpuesto = sumImpuesto.add(impLinea);
        }

        cot.setLineas(lineas);
        cot.setSubtotal(sumSubNeto.setScale(2, RoundingMode.HALF_UP));
        cot.setDescuentoTotal(sumBruto.subtract(sumSubNeto).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        cot.setImpuestoTotal(sumImpuesto.setScale(2, RoundingMode.HALF_UP));
        cot.setTotal(sumSubNeto.add(sumImpuesto).setScale(2, RoundingMode.HALF_UP));

        Cotizacion guardada = cotizacionRepository.save(cot);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.COTIZACION, guardada.getId(), null, EstadoCotizacion.BORRADOR.name(),
                "Creacion de cotizacion " + guardada.getCodigoDocumento()
        );
        return obtenerCotizacion(guardada.getId());
    }

    private void recalcularTotalesPedido(Pedido pedido) {
        BigDecimal factorGlobal = CIEN.subtract(pedido.getDescuentoGlobalPct()).divide(CIEN, 6, RoundingMode.HALF_UP);
        BigDecimal sumBruto = BigDecimal.ZERO;
        BigDecimal sumSubNeto = BigDecimal.ZERO;
        BigDecimal sumImpuesto = BigDecimal.ZERO;

        for (PedidoLinea pl : pedido.getLineas()) {
            BigDecimal brutoLinea = pl.getCantidad().multiply(pl.getPrecioUnitario()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal factorLinea = CIEN.subtract(pl.getDescuentoPct()).divide(CIEN, 6, RoundingMode.HALF_UP);
            BigDecimal netoLinea = brutoLinea.multiply(factorLinea).multiply(factorGlobal).setScale(2, RoundingMode.HALF_UP);
            BigDecimal impLinea = netoLinea.multiply(pl.getTasaImpuesto()).divide(CIEN, 2, RoundingMode.HALF_UP);
            pl.setSubtotal(netoLinea);
            pl.setImpuestoMonto(impLinea);
            pl.setTotalLinea(netoLinea.add(impLinea));

            sumBruto = sumBruto.add(brutoLinea);
            sumSubNeto = sumSubNeto.add(netoLinea);
            sumImpuesto = sumImpuesto.add(impLinea);
        }

        pedido.setSubtotal(sumSubNeto.setScale(2, RoundingMode.HALF_UP));
        pedido.setDescuentoTotal(sumBruto.subtract(sumSubNeto).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        pedido.setImpuestoTotal(sumImpuesto.setScale(2, RoundingMode.HALF_UP));
        pedido.setTotal(sumSubNeto.add(sumImpuesto).setScale(2, RoundingMode.HALF_UP));
    }

    private BigDecimal resolverPrecioUnitarioLinea(
            ProductoVariante variante,
            Long listaPrecioId,
            BigDecimal cantidad,
            BigDecimal precioOpcional
    ) {
        if (precioOpcional != null) {
            return precioOpcional.setScale(2, RoundingMode.HALF_UP);
        }
        PrecioResueltoResponse pr = catalogoService.resolverPrecio(variante.getId(), listaPrecioId, cantidad);
        return pr.precioUnitarioFinal();
    }

    private Usuario obtenerUsuarioActual() {
        return SecurityUtils.obtenerPrincipalActual()
                .flatMap(p -> usuarioRepository.findById(p.id()))
                .orElse(null);
    }

    private CotizacionResponse toCotizacionResponse(Cotizacion c) {
        List<CotizacionLineaResponse> lineas = c.getLineas().stream()
                .map(l -> new CotizacionLineaResponse(
                        l.getId(), l.getVariante().getId(), l.getVariante().getSku(), l.getDescripcion(),
                        l.getCantidad(), l.getPrecioUnitario(), l.getDescuentoPct(), l.getTasaImpuesto(),
                        l.getSubtotal(), l.getImpuestoMonto(), l.getTotalLinea()
                ))
                .toList();
        return new CotizacionResponse(
                c.getId(), c.getCodigoDocumento(), c.getVersionDoc(), c.getTokenPublico(),
                c.getContacto() != null ? c.getContacto().getId() : null,
                c.getContacto() != null ? c.getContacto().getNombres() + " " + c.getContacto().getApellidos() : null,
                c.getEmpresa() != null ? c.getEmpresa().getId() : null,
                c.getEmpresa() != null ? c.getEmpresa().getRazonSocial() : null,
                c.getOportunidad() != null ? c.getOportunidad().getId() : null,
                c.getListaPrecio() != null ? c.getListaPrecio().getId() : null,
                c.getEstado(), c.getMoneda(), c.getFechaVigencia(), c.getDescuentoGlobalPct(),
                c.getSubtotal(), c.getDescuentoTotal(), c.getImpuestoTotal(), c.getTotal(),
                c.getPropietario() != null ? c.getPropietario().getNombreCompleto() : null,
                c.getObservaciones(), lineas, c.getFechaCreacion()
        );
    }

    private PedidoResponse toPedidoResponse(Pedido p) {
        List<PedidoLineaResponse> lineas = p.getLineas().stream()
                .map(l -> new PedidoLineaResponse(
                        l.getId(), l.getVariante().getId(), l.getVariante().getSku(), l.getDescripcion(),
                        l.getCantidad(), l.getCantEntregada(), l.getCantidad().subtract(l.getCantEntregada()),
                        l.getPrecioUnitario(), l.getDescuentoPct(), l.getTasaImpuesto(),
                        l.getSubtotal(), l.getImpuestoMonto(), l.getTotalLinea()
                ))
                .toList();
        return new PedidoResponse(
                p.getId(), p.getCodigoDocumento(),
                p.getCotizacion() != null ? p.getCotizacion().getId() : null,
                p.getContacto() != null ? p.getContacto().getId() : null,
                p.getContacto() != null ? p.getContacto().getNombres() + " " + p.getContacto().getApellidos() : null,
                p.getEmpresa() != null ? p.getEmpresa().getId() : null,
                p.getEmpresa() != null ? p.getEmpresa().getRazonSocial() : null,
                p.getAlmacen().getId(), p.getAlmacen().getNombre(),
                p.getEstado(), p.getMoneda(), p.getDescuentoGlobalPct(),
                p.getSubtotal(), p.getDescuentoTotal(), p.getImpuestoTotal(), p.getTotal(),
                p.getPropietario() != null ? p.getPropietario().getNombreCompleto() : null,
                p.getObservaciones(), lineas, p.getFechaCreacion()
        );
    }
}
