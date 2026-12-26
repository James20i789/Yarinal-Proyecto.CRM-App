package pe.yarinal.crm.service.facturacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.facturacion.FacturacionDtos.*;
import pe.yarinal.crm.dto.inventario.InventarioDtos.MovimientoStockRequest;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.entity.facturacion.Factura;
import pe.yarinal.crm.entity.facturacion.FacturaLinea;
import pe.yarinal.crm.entity.facturacion.NotaCredito;
import pe.yarinal.crm.entity.facturacion.Pago;
import pe.yarinal.crm.entity.facturacion.PagoDetalle;
import pe.yarinal.crm.entity.inventario.Ubicacion;
import pe.yarinal.crm.entity.venta.Pedido;
import pe.yarinal.crm.entity.venta.PedidoLinea;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.catalogo.ProductoVarianteRepository;
import pe.yarinal.crm.repository.facturacion.FacturaRepository;
import pe.yarinal.crm.repository.facturacion.NotaCreditoRepository;
import pe.yarinal.crm.repository.facturacion.PagoRepository;
import pe.yarinal.crm.repository.inventario.UbicacionRepository;
import pe.yarinal.crm.repository.venta.PedidoRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;
import pe.yarinal.crm.service.inventario.InventarioService;
import pe.yarinal.crm.service.lead.EstadoHistorialService;

@Service
public class FacturacionService {

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal CERO_MONEDA = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final FacturaRepository facturaRepository;
    private final PagoRepository pagoRepository;
    private final NotaCreditoRepository notaCreditoRepository;
    private final PedidoRepository pedidoRepository;
    private final ProductoVarianteRepository varianteRepository;
    private final UbicacionRepository ubicacionRepository;
    private final InventarioService inventarioService;
    private final NumeracionDocumentoService numeracionService;
    private final EstadoHistorialService estadoHistorialService;

    public FacturacionService(
            FacturaRepository facturaRepository,
            PagoRepository pagoRepository,
            NotaCreditoRepository notaCreditoRepository,
            PedidoRepository pedidoRepository,
            ProductoVarianteRepository varianteRepository,
            UbicacionRepository ubicacionRepository,
            InventarioService inventarioService,
            NumeracionDocumentoService numeracionService,
            EstadoHistorialService estadoHistorialService
    ) {
        this.facturaRepository = facturaRepository;
        this.pagoRepository = pagoRepository;
        this.notaCreditoRepository = notaCreditoRepository;
        this.pedidoRepository = pedidoRepository;
        this.varianteRepository = varianteRepository;
        this.ubicacionRepository = ubicacionRepository;
        this.inventarioService = inventarioService;
        this.numeracionService = numeracionService;
        this.estadoHistorialService = estadoHistorialService;
    }

    @Transactional(readOnly = true)
    public List<FacturaResponse> listarFacturas() {
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        return facturaRepository.findAllByOrderByFechaCreacionDescIdDesc().stream()
                .filter(f -> restringido == null || restringido.equals(obtenerPropietarioFacturaId(f)))
                .map(this::toFacturaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FacturaResponse obtenerFactura(Long id) {
        Factura f = facturaRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la factura con id " + id + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(obtenerPropietarioFacturaId(f));
        return toFacturaResponse(f);
    }

    @Transactional
    public FacturaResponse emitirDesdePedido(EmitirFacturaRequest req) {
        Pedido pedido = pedidoRepository.findDetalleById(req.pedidoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el pedido con id " + req.pedidoId() + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(
                pedido.getPropietario() != null ? pedido.getPropietario().getId() : null
        );

        if (pedido.getEstado() == EstadoPedido.BORRADOR || pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new ConflictoNegocioException(
                    "Solo se puede emitir comprobante interno desde un pedido confirmado o entregado (estado actual: " + pedido.getEstado() + ")."
            );
        }

        LocalDate fechaEmision = req.fechaEmision() != null ? req.fechaEmision() : LocalDate.now();
        LocalDate fechaVencimiento = req.fechaVencimiento() != null ? req.fechaVencimiento() : fechaEmision.plusDays(30);
        if (fechaVencimiento.isBefore(fechaEmision)) {
            throw new SolicitudInvalidaException("La fecha de vencimiento no puede ser anterior a la fecha de emision.");
        }

        Map<Long, PedidoLinea> lineasPedidoMap = pedido.getLineas().stream()
                .collect(Collectors.toMap(PedidoLinea::getId, Function.identity()));

        Map<PedidoLinea, BigDecimal> lineasAFacturar = new LinkedHashMap<>();
        if (req.lineas() == null || req.lineas().isEmpty()) {
            for (PedidoLinea pl : pedido.getLineas()) {
                BigDecimal pendiente = pl.getCantidad().subtract(pl.getCantFacturada());
                if (pendiente.compareTo(BigDecimal.ZERO) > 0) {
                    lineasAFacturar.put(pl, pendiente.setScale(4, RoundingMode.HALF_UP));
                }
            }
            if (lineasAFacturar.isEmpty()) {
                throw new ConflictoNegocioException("El pedido ya se encuentra facturado en su totalidad.");
            }
        } else {
            for (EmitirFacturaLineaInput li : req.lineas()) {
                PedidoLinea pl = lineasPedidoMap.get(li.pedidoLineaId());
                if (pl == null) {
                    throw new RecursoNoEncontradoException(
                            "La linea " + li.pedidoLineaId() + " no pertenece al pedido " + pedido.getCodigoDocumento() + "."
                    );
                }
                BigDecimal cant = li.cantidad().setScale(4, RoundingMode.HALF_UP);
                BigDecimal acumulado = lineasAFacturar.getOrDefault(pl, BigDecimal.ZERO).add(cant);
                BigDecimal pendiente = pl.getCantidad().subtract(pl.getCantFacturada());
                if (acumulado.compareTo(pendiente) > 0) {
                    throw new ConflictoNegocioException(
                            "La cantidad a facturar (" + acumulado + ") supera el pendiente de facturacion (" + pendiente + ") de la linea."
                    );
                }
                lineasAFacturar.put(pl, acumulado);
            }
        }

        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.FAC, "B001");

        Factura factura = new Factura();
        factura.setSerie(num.serie());
        factura.setNumero(num.correlativo());
        factura.setCodigoDocumento(num.codigoFormateado());
        factura.setPedido(pedido);
        factura.setContacto(pedido.getContacto());
        factura.setEmpresa(pedido.getEmpresa());
        factura.setEstado(EstadoFactura.EMITIDA);
        factura.setMoneda(pedido.getMoneda());
        factura.setFechaEmision(fechaEmision);
        factura.setFechaVencimiento(fechaVencimiento);
        factura.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));

        BigDecimal factorGlobal = CIEN.subtract(pedido.getDescuentoGlobalPct()).divide(CIEN, 6, RoundingMode.HALF_UP);
        BigDecimal sumSubtotal = BigDecimal.ZERO;
        BigDecimal sumImpuesto = BigDecimal.ZERO;
        List<FacturaLinea> lineasFactura = new ArrayList<>();

        for (Map.Entry<PedidoLinea, BigDecimal> entry : lineasAFacturar.entrySet()) {
            PedidoLinea pl = entry.getKey();
            BigDecimal cant = entry.getValue();

            BigDecimal bruto = cant.multiply(pl.getPrecioUnitario()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal factorLinea = CIEN.subtract(pl.getDescuentoPct()).divide(CIEN, 6, RoundingMode.HALF_UP);
            BigDecimal neto = bruto.multiply(factorLinea).multiply(factorGlobal).setScale(2, RoundingMode.HALF_UP);
            BigDecimal imp = neto.multiply(pl.getTasaImpuesto()).divide(CIEN, 2, RoundingMode.HALF_UP);
            BigDecimal tot = neto.add(imp);

            FacturaLinea fl = new FacturaLinea();
            fl.setFactura(factura);
            fl.setPedidoLinea(pl);
            fl.setVariante(pl.getVariante());
            fl.setDescripcion(pl.getDescripcion());
            fl.setCantidad(cant);
            fl.setPrecioUnitario(pl.getPrecioUnitario());
            fl.setDescuentoPct(pl.getDescuentoPct());
            fl.setTasaImpuesto(pl.getTasaImpuesto());
            fl.setSubtotal(neto);
            fl.setImpuestoMonto(imp);
            fl.setTotalLinea(tot);
            lineasFactura.add(fl);

            pl.setCantFacturada(pl.getCantFacturada().add(cant));
            sumSubtotal = sumSubtotal.add(neto);
            sumImpuesto = sumImpuesto.add(imp);
        }

        BigDecimal totalFactura = sumSubtotal.add(sumImpuesto).setScale(2, RoundingMode.HALF_UP);
        factura.setLineas(lineasFactura);
        factura.setSubtotal(sumSubtotal.setScale(2, RoundingMode.HALF_UP));
        factura.setImpuestoTotal(sumImpuesto.setScale(2, RoundingMode.HALF_UP));
        factura.setTotal(totalFactura);
        factura.setSaldo(totalFactura);

        Factura guardada = facturaRepository.save(factura);

        boolean todoFacturado = pedido.getLineas().stream()
                .allMatch(l -> l.getCantFacturada().compareTo(l.getCantidad()) >= 0);
        boolean todoEntregado = pedido.getLineas().stream()
                .allMatch(l -> l.getCantEntregada().compareTo(l.getCantidad()) >= 0);
        if (todoFacturado && todoEntregado && pedido.getEstado() != EstadoPedido.FACTURADO) {
            EstadoPedido estAnterior = pedido.getEstado();
            pedido.setEstado(EstadoPedido.FACTURADO);
            estadoHistorialService.registrarTransicion(
                    EntidadEstadoHistorial.PEDIDO, pedido.getId(), estAnterior.name(), EstadoPedido.FACTURADO.name(),
                    "Facturacion completa " + guardada.getCodigoDocumento()
            );
        }
        pedidoRepository.save(pedido);

        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.FACTURA, guardada.getId(), null, EstadoFactura.EMITIDA.name(),
                "Emision de comprobante interno desde pedido " + pedido.getCodigoDocumento()
        );

        return obtenerFactura(guardada.getId());
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarPagosFactura(Long facturaId) {
        Factura f = facturaRepository.findDetalleById(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la factura con id " + facturaId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(obtenerPropietarioFacturaId(f));
        return pagoRepository.findByFacturaIdOrderByFechaPagoDescIdDesc(facturaId).stream()
                .map(p -> toPagoResponse(p, f))
                .toList();
    }

    @Transactional
    public PagoResponse registrarPago(Long facturaId, RegistrarPagoRequest req) {
        Factura factura = facturaRepository.bloquearPorId(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la factura con id " + facturaId + "."));

        if (factura.getEstado() == EstadoFactura.ANULADA || factura.getEstado() == EstadoFactura.PAGADA) {
            throw new ConflictoNegocioException(
                    "No se pueden registrar pagos sobre una factura en estado " + factura.getEstado() + "."
            );
        }

        BigDecimal montoRecibido = CERO_MONEDA;
        BigDecimal montoEfectivo = CERO_MONEDA;
        BigDecimal montoNoEfectivo = CERO_MONEDA;

        for (PagoDetalleInput det : req.detalles()) {
            BigDecimal m = det.monto().setScale(2, RoundingMode.HALF_UP);
            montoRecibido = montoRecibido.add(m);
            if (det.metodo() == MetodoPago.EFECTIVO) {
                montoEfectivo = montoEfectivo.add(m);
            } else {
                montoNoEfectivo = montoNoEfectivo.add(m);
            }
        }

        BigDecimal montoAplicado;
        if (req.montoAplicar() != null) {
            montoAplicado = req.montoAplicar().setScale(2, RoundingMode.HALF_UP);
            if (montoAplicado.compareTo(factura.getSaldo()) > 0) {
                throw new ConflictoNegocioException(
                        "El monto a aplicar (" + montoAplicado + ") supera el saldo pendiente (" + factura.getSaldo() + ")."
                );
            }
            if (montoRecibido.compareTo(montoAplicado) < 0) {
                throw new SolicitudInvalidaException(
                        "El monto total recibido (" + montoRecibido + ") es menor al monto a aplicar (" + montoAplicado + ")."
                );
            }
        } else {
            montoAplicado = montoRecibido.min(factura.getSaldo()).setScale(2, RoundingMode.HALF_UP);
        }

        if (montoNoEfectivo.compareTo(montoAplicado) > 0) {
            throw new SolicitudInvalidaException(
                    "Los medios de pago electronicos no pueden exceder el monto aplicado para generar vuelto en efectivo."
            );
        }

        BigDecimal vuelto = montoRecibido.subtract(montoAplicado).setScale(2, RoundingMode.HALF_UP);
        if (vuelto.compareTo(montoEfectivo) > 0) {
            throw new SolicitudInvalidaException("El vuelto calculado excede el efectivo recibido.");
        }

        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.PAG, "PAG01");
        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);

        Pago pago = new Pago();
        pago.setSerie(num.serie());
        pago.setNumero(num.correlativo());
        pago.setCodigoDocumento(num.codigoFormateado());
        pago.setFactura(factura);
        pago.setMoneda(factura.getMoneda());
        pago.setMontoAplicado(montoAplicado);
        pago.setMontoRecibido(montoRecibido);
        pago.setVuelto(vuelto);
        pago.setRevertido(false);
        pago.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));
        pago.setUsuarioId(actual != null ? actual.id() : null);
        pago.setUsername(actual != null ? actual.username() : null);
        pago.setFechaPago(Instant.now());

        List<PagoDetalle> detalles = new ArrayList<>();
        for (PagoDetalleInput di : req.detalles()) {
            PagoDetalle pd = new PagoDetalle();
            pd.setPago(pago);
            pd.setMetodo(di.metodo());
            pd.setMonto(di.monto().setScale(2, RoundingMode.HALF_UP));
            pd.setReferencia(NormalizacionCrmUtils.limpiarOpcional(di.referencia()));
            detalles.add(pd);
        }
        pago.setDetalles(detalles);
        Pago pagoGuardado = pagoRepository.save(pago);

        BigDecimal nuevoSaldo = factura.getSaldo().subtract(montoAplicado).setScale(2, RoundingMode.HALF_UP);
        EstadoFactura estadoAnterior = factura.getEstado();
        EstadoFactura nuevoEstado = nuevoSaldo.compareTo(BigDecimal.ZERO) == 0
                ? EstadoFactura.PAGADA
                : (estadoAnterior == EstadoFactura.VENCIDA ? EstadoFactura.VENCIDA : EstadoFactura.PAGADA_PARCIAL);

        factura.setSaldo(nuevoSaldo);
        factura.setEstado(nuevoEstado);
        facturaRepository.save(factura);

        if (estadoAnterior != nuevoEstado) {
            estadoHistorialService.registrarTransicion(
                    EntidadEstadoHistorial.FACTURA, factura.getId(), estadoAnterior.name(), nuevoEstado.name(),
                    "Registro de pago " + pagoGuardado.getCodigoDocumento()
            );
        }

        return toPagoResponse(pagoGuardado, factura);
    }

    @Transactional(readOnly = true)
    public List<NotaCreditoResponse> listarNotasCreditoFactura(Long facturaId) {
        Factura f = facturaRepository.findDetalleById(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la factura con id " + facturaId + "."));
        NormalizacionCrmUtils.verificarAccesoPropietario(obtenerPropietarioFacturaId(f));
        return notaCreditoRepository.findByFacturaIdOrderByFechaEmisionDescIdDesc(facturaId).stream()
                .map(nc -> toNotaCreditoResponse(nc, f))
                .toList();
    }

    @Transactional
    public NotaCreditoResponse emitirNotaCredito(Long facturaId, NotaCreditoRequest req) {
        Factura factura = facturaRepository.bloquearPorId(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la factura con id " + facturaId + "."));

        if (factura.getEstado() == EstadoFactura.ANULADA || factura.getEstado() == EstadoFactura.PAGADA) {
            throw new ConflictoNegocioException(
                    "No se puede emitir nota de credito sobre una factura en estado " + factura.getEstado() + "."
            );
        }

        BigDecimal monto = req.monto().setScale(2, RoundingMode.HALF_UP);
        if (monto.compareTo(factura.getSaldo()) > 0) {
            throw new ConflictoNegocioException(
                    "El monto de la nota de credito (" + monto + ") supera el saldo pendiente de la factura (" + factura.getSaldo() + ")."
            );
        }

        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.NC, "NC01");
        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);

        NotaCredito nc = new NotaCredito();
        nc.setSerie(num.serie());
        nc.setNumero(num.correlativo());
        nc.setCodigoDocumento(num.codigoFormateado());
        nc.setFactura(factura);
        nc.setMotivo(req.motivo().trim());
        nc.setMonto(monto);
        nc.setMoneda(factura.getMoneda());
        nc.setUsuarioId(actual != null ? actual.id() : null);
        nc.setUsername(actual != null ? actual.username() : null);
        nc.setFechaEmision(Instant.now());
        NotaCredito guardada = notaCreditoRepository.save(nc);

        BigDecimal nuevoSaldo = factura.getSaldo().subtract(monto).setScale(2, RoundingMode.HALF_UP);
        EstadoFactura estadoAnterior = factura.getEstado();
        EstadoFactura nuevoEstado = nuevoSaldo.compareTo(BigDecimal.ZERO) == 0
                ? EstadoFactura.PAGADA
                : (estadoAnterior == EstadoFactura.VENCIDA ? EstadoFactura.VENCIDA : EstadoFactura.PAGADA_PARCIAL);

        factura.setSaldo(nuevoSaldo);
        factura.setEstado(nuevoEstado);
        facturaRepository.save(factura);

        if (estadoAnterior != nuevoEstado) {
            estadoHistorialService.registrarTransicion(
                    EntidadEstadoHistorial.FACTURA, factura.getId(), estadoAnterior.name(), nuevoEstado.name(),
                    "Nota de credito " + guardada.getCodigoDocumento()
            );
        }

        return toNotaCreditoResponse(guardada, factura);
    }

    @Transactional
    public FacturaResponse anularFactura(Long facturaId, AnularFacturaRequest req) {
        Factura factura = facturaRepository.bloquearPorId(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la factura con id " + facturaId + "."));
        facturaRepository.findDetalleById(facturaId);

        if (factura.getEstado() == EstadoFactura.ANULADA) {
            throw new ConflictoNegocioException("La factura " + factura.getCodigoDocumento() + " ya se encuentra anulada.");
        }

        // 1. Revertir todos los pagos activos asociados a la factura
        List<Pago> pagosActivos = pagoRepository.findByFacturaIdAndRevertidoFalseOrderByIdAsc(factura.getId());
        for (Pago pago : pagosActivos) {
            pago.setRevertido(true);
            pagoRepository.save(pago);
        }

        Pedido pedido = pedidoRepository.findDetalleById(factura.getPedido().getId()).orElse(factura.getPedido());
        Ubicacion ubicacionDevolucion = null;
        if (req.revertirStock()) {
            ubicacionDevolucion = resolverUbicacionDevolucion(pedido.getAlmacen().getId(), req.ubicacionDevolucionId());
        }

        // 2. Revertir cantidades facturadas y, cuando aplique, devolver stock fisico al almacen con movimiento inmutable DEVOLUCION
        for (FacturaLinea fl : factura.getLineas()) {
            PedidoLinea pl = fl.getPedidoLinea();
            pl.setCantFacturada(pl.getCantFacturada().subtract(fl.getCantidad()).max(BigDecimal.ZERO));

            if (req.revertirStock() && ubicacionDevolucion != null) {
                ProductoVariante var = varianteRepository.findDetalleById(fl.getVariante().getId())
                        .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante " + fl.getVariante().getId() + "."));
                if (var.getProducto().getTipo() == TipoProducto.ALMACENABLE) {
                    BigDecimal cantARevertir = fl.getCantidad().min(pl.getCantEntregada());
                    if (cantARevertir.compareTo(BigDecimal.ZERO) > 0) {
                        inventarioService.registrarMovimiento(new MovimientoStockRequest(
                                TipoMovimientoStock.DEVOLUCION,
                                var.getId(),
                                null,
                                ubicacionDevolucion.getId(),
                                null,
                                cantARevertir,
                                var.getCostoPromedio(),
                                "Reversion de stock por anulacion de factura " + factura.getCodigoDocumento(),
                                "ANULACION_FACTURA",
                                factura.getId()
                        ));
                        pl.setCantEntregada(pl.getCantEntregada().subtract(cantARevertir).max(BigDecimal.ZERO));
                    }
                }
            }
        }

        // 3. Actualizar estado del pedido tras revertir facturacion/entregas
        EstadoPedido estadoPedidoAnt = pedido.getEstado();
        if (estadoPedidoAnt == EstadoPedido.FACTURADO || req.revertirStock()) {
            boolean todoEntregado = pedido.getLineas().stream()
                    .allMatch(l -> l.getCantEntregada().compareTo(l.getCantidad()) >= 0);
            boolean algoEntregado = pedido.getLineas().stream()
                    .anyMatch(l -> l.getCantEntregada().compareTo(BigDecimal.ZERO) > 0);
            EstadoPedido nuevoEstPedido = todoEntregado
                    ? EstadoPedido.ENTREGADO
                    : (algoEntregado ? EstadoPedido.ENTREGADO_PARCIAL : EstadoPedido.CONFIRMADO);
            if (nuevoEstPedido != estadoPedidoAnt) {
                pedido.setEstado(nuevoEstPedido);
                estadoHistorialService.registrarTransicion(
                        EntidadEstadoHistorial.PEDIDO, pedido.getId(), estadoPedidoAnt.name(), nuevoEstPedido.name(),
                        "Anulacion de factura " + factura.getCodigoDocumento()
                );
            }
        }
        pedidoRepository.save(pedido);

        // 4. Cerrar factura como ANULADA con saldo 0.00
        EstadoFactura estadoAnterior = factura.getEstado();
        factura.setEstado(EstadoFactura.ANULADA);
        factura.setSaldo(CERO_MONEDA);
        factura.setMotivoAnulacion(req.motivo().trim());
        factura.setFechaAnulacion(Instant.now());
        facturaRepository.save(factura);

        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.FACTURA, factura.getId(), estadoAnterior.name(), EstadoFactura.ANULADA.name(),
                req.motivo().trim()
        );

        return obtenerFactura(factura.getId());
    }

    @Transactional
    public int actualizarFacturasVencidas(LocalDate fechaCorteOpcional) {
        LocalDate fechaCorte = fechaCorteOpcional != null ? fechaCorteOpcional : LocalDate.now();
        List<Factura> abiertas = facturaRepository.findByEstadoInAndSaldoGreaterThanOrderByFechaVencimientoAsc(
                List.of(EstadoFactura.EMITIDA, EstadoFactura.PAGADA_PARCIAL),
                BigDecimal.ZERO
        );
        int actualizadas = 0;
        for (Factura f : abiertas) {
            if (f.getFechaVencimiento().isBefore(fechaCorte)) {
                EstadoFactura anterior = f.getEstado();
                f.setEstado(EstadoFactura.VENCIDA);
                facturaRepository.save(f);
                estadoHistorialService.registrarTransicion(
                        EntidadEstadoHistorial.FACTURA, f.getId(), anterior.name(), EstadoFactura.VENCIDA.name(),
                        "Vencimiento automatico al corte " + fechaCorte
                );
                actualizadas++;
            }
        }
        return actualizadas;
    }

    @Transactional(readOnly = true)
    public AntiguedadSaldosResponse obtenerAntiguedadSaldos(LocalDate fechaCorteOpcional) {
        LocalDate fechaCorte = fechaCorteOpcional != null ? fechaCorteOpcional : LocalDate.now();
        Long restringido = NormalizacionCrmUtils.obtenerPropietarioRestringidoActual();
        List<Factura> abiertas = facturaRepository.findByEstadoInAndSaldoGreaterThanOrderByFechaVencimientoAsc(
                List.of(EstadoFactura.EMITIDA, EstadoFactura.PAGADA_PARCIAL, EstadoFactura.VENCIDA),
                BigDecimal.ZERO
        ).stream()
                .filter(f -> restringido == null || restringido.equals(obtenerPropietarioFacturaId(f)))
                .toList();

        BigDecimal total = CERO_MONEDA;
        BigDecimal tramo0a30 = CERO_MONEDA;
        BigDecimal tramo31a60 = CERO_MONEDA;
        BigDecimal tramo61a90 = CERO_MONEDA;
        BigDecimal tramoMas90 = CERO_MONEDA;
        List<ItemAntiguedadResponse> items = new ArrayList<>();

        for (Factura f : abiertas) {
            long diasVencidos = Math.max(0L, ChronoUnit.DAYS.between(f.getFechaVencimiento(), fechaCorte));
            BigDecimal saldo = f.getSaldo().setScale(2, RoundingMode.HALF_UP);
            String tramo;
            if (diasVencidos <= 30) {
                tramo = "0-30";
                tramo0a30 = tramo0a30.add(saldo);
            } else if (diasVencidos <= 60) {
                tramo = "31-60";
                tramo31a60 = tramo31a60.add(saldo);
            } else if (diasVencidos <= 90) {
                tramo = "61-90";
                tramo61a90 = tramo61a90.add(saldo);
            } else {
                tramo = "+90";
                tramoMas90 = tramoMas90.add(saldo);
            }
            total = total.add(saldo);

            String cliente = f.getEmpresa() != null
                    ? f.getEmpresa().getRazonSocial()
                    : (f.getContacto() != null
                            ? (f.getContacto().getNombres() + " " + f.getContacto().getApellidos()).trim()
                            : "Sin cliente");

            items.add(new ItemAntiguedadResponse(
                    f.getId(),
                    f.getCodigoDocumento(),
                    cliente,
                    f.getFechaEmision(),
                    f.getFechaVencimiento(),
                    diasVencidos,
                    tramo,
                    f.getMoneda(),
                    f.getTotal(),
                    saldo
            ));
        }

        return new AntiguedadSaldosResponse(
                fechaCorte,
                total,
                tramo0a30,
                tramo31a60,
                tramo61a90,
                tramoMas90,
                items
        );
    }

    private Ubicacion resolverUbicacionDevolucion(Long almacenId, Long ubicacionIdOpcional) {
        if (ubicacionIdOpcional != null) {
            Ubicacion u = ubicacionRepository.findById(ubicacionIdOpcional)
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la ubicacion de devolucion " + ubicacionIdOpcional + "."));
            if (!u.isActivo()) {
                throw new ConflictoNegocioException("La ubicacion de devolucion '" + u.getCodigo() + "' esta inactiva.");
            }
            return u;
        }
        return ubicacionRepository.findByAlmacenIdOrderByCodigoAsc(almacenId).stream()
                .filter(u -> u.isActivo() && u.getTipo() == TipoUbicacion.INTERNA)
                .findFirst()
                .orElseThrow(() -> new ConflictoNegocioException(
                        "No existe una ubicacion interna activa en el almacen del pedido para revertir el stock."
                ));
    }

    private FacturaResponse toFacturaResponse(Factura f) {
        List<FacturaLineaResponse> lineas = f.getLineas().stream()
                .map(l -> new FacturaLineaResponse(
                        l.getId(),
                        l.getPedidoLinea().getId(),
                        l.getVariante().getId(),
                        l.getVariante().getSku(),
                        l.getDescripcion(),
                        l.getCantidad(),
                        l.getPrecioUnitario(),
                        l.getDescuentoPct(),
                        l.getTasaImpuesto(),
                        l.getSubtotal(),
                        l.getImpuestoMonto(),
                        l.getTotalLinea()
                ))
                .toList();

        return new FacturaResponse(
                f.getId(),
                f.getCodigoDocumento(),
                f.getPedido().getId(),
                f.getPedido().getCodigoDocumento(),
                f.getContacto() != null ? f.getContacto().getId() : null,
                f.getContacto() != null ? (f.getContacto().getNombres() + " " + f.getContacto().getApellidos()).trim() : null,
                f.getEmpresa() != null ? f.getEmpresa().getId() : null,
                f.getEmpresa() != null ? f.getEmpresa().getRazonSocial() : null,
                f.getEstado(),
                f.getMoneda(),
                f.getFechaEmision(),
                f.getFechaVencimiento(),
                f.getSubtotal(),
                f.getImpuestoTotal(),
                f.getTotal(),
                f.getSaldo(),
                f.getObservaciones(),
                f.getMotivoAnulacion(),
                f.getFechaAnulacion(),
                lineas,
                f.getFechaCreacion()
        );
    }

    private PagoResponse toPagoResponse(Pago p, Factura f) {
        List<PagoDetalleResponse> dets = p.getDetalles().stream()
                .map(d -> new PagoDetalleResponse(d.getId(), d.getMetodo(), d.getMonto(), d.getReferencia()))
                .toList();
        return new PagoResponse(
                p.getId(),
                p.getCodigoDocumento(),
                f.getId(),
                f.getCodigoDocumento(),
                f.getEstado(),
                p.getMoneda(),
                p.getMontoAplicado(),
                p.getMontoRecibido(),
                p.getVuelto(),
                f.getSaldo(),
                p.isRevertido(),
                p.getObservaciones(),
                p.getUsername(),
                p.getFechaPago(),
                dets
        );
    }

    private Long obtenerPropietarioFacturaId(Factura f) {
        if (f == null || f.getPedido() == null || f.getPedido().getPropietario() == null) {
            return null;
        }
        return f.getPedido().getPropietario().getId();
    }

    private NotaCreditoResponse toNotaCreditoResponse(NotaCredito nc, Factura f) {
        return new NotaCreditoResponse(
                nc.getId(),
                nc.getCodigoDocumento(),
                f.getId(),
                f.getCodigoDocumento(),
                f.getEstado(),
                nc.getMotivo(),
                nc.getMonto(),
                f.getSaldo(),
                nc.getMoneda(),
                nc.getUsername(),
                nc.getFechaEmision()
        );
    }
}
