package pe.yarinal.crm.service.compra;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.compra.CompraDtos.*;
import pe.yarinal.crm.dto.inventario.InventarioDtos.MovimientoStockRequest;
import pe.yarinal.crm.dto.inventario.InventarioDtos.MovimientoStockResponse;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;
import pe.yarinal.crm.entity.compra.*;
import pe.yarinal.crm.entity.enums.*;
import pe.yarinal.crm.entity.inventario.Almacen;
import pe.yarinal.crm.entity.inventario.Ubicacion;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.catalogo.ProductoVarianteRepository;
import pe.yarinal.crm.repository.compra.OrdenCompraRepository;
import pe.yarinal.crm.repository.compra.ProveedorRepository;
import pe.yarinal.crm.repository.compra.RecepcionCompraRepository;
import pe.yarinal.crm.repository.inventario.AlmacenRepository;
import pe.yarinal.crm.repository.inventario.UbicacionRepository;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.common.NumeracionDocumentoService;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;
import pe.yarinal.crm.service.inventario.InventarioService;
import pe.yarinal.crm.service.lead.EstadoHistorialService;

@Service
public class CompraService {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final ProveedorRepository proveedorRepository;
    private final OrdenCompraRepository ordenCompraRepository;
    private final RecepcionCompraRepository recepcionRepository;
    private final AlmacenRepository almacenRepository;
    private final UbicacionRepository ubicacionRepository;
    private final ProductoVarianteRepository varianteRepository;
    private final NumeracionDocumentoService numeracionService;
    private final InventarioService inventarioService;
    private final EstadoHistorialService estadoHistorialService;

    public CompraService(
            ProveedorRepository proveedorRepository,
            OrdenCompraRepository ordenCompraRepository,
            RecepcionCompraRepository recepcionRepository,
            AlmacenRepository almacenRepository,
            UbicacionRepository ubicacionRepository,
            ProductoVarianteRepository varianteRepository,
            NumeracionDocumentoService numeracionService,
            InventarioService inventarioService,
            EstadoHistorialService estadoHistorialService
    ) {
        this.proveedorRepository = proveedorRepository;
        this.ordenCompraRepository = ordenCompraRepository;
        this.recepcionRepository = recepcionRepository;
        this.almacenRepository = almacenRepository;
        this.ubicacionRepository = ubicacionRepository;
        this.varianteRepository = varianteRepository;
        this.numeracionService = numeracionService;
        this.inventarioService = inventarioService;
        this.estadoHistorialService = estadoHistorialService;
    }

    @Transactional(readOnly = true)
    public List<ProveedorResponse> listarProveedores() {
        return proveedorRepository.findAllByOrderByRazonSocialAsc().stream()
                .map(this::toProveedorResponse)
                .toList();
    }

    @Transactional
    public ProveedorResponse crearProveedor(ProveedorRequest req) {
        String ruc = req.ruc().trim();
        if (proveedorRepository.existsByRucIgnoreCase(ruc)) {
            throw new ConflictoNegocioException("Ya existe un proveedor registrado con RUC '" + ruc + "'.");
        }
        Proveedor p = new Proveedor();
        aplicarProveedor(p, req, ruc);
        return toProveedorResponse(proveedorRepository.save(p));
    }

    @Transactional
    public ProveedorResponse actualizarProveedor(Long id, ProveedorRequest req) {
        Proveedor p = proveedorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el proveedor con id " + id + "."));
        String ruc = req.ruc().trim();
        if (proveedorRepository.existsByRucIgnoreCaseAndIdNot(ruc, id)) {
            throw new ConflictoNegocioException("Ya existe otro proveedor con RUC '" + ruc + "'.");
        }
        aplicarProveedor(p, req, ruc);
        return toProveedorResponse(proveedorRepository.save(p));
    }

    @Transactional(readOnly = true)
    public List<OrdenCompraResponse> listarOrdenesCompra() {
        return ordenCompraRepository.findAllByOrderByFechaCreacionDescIdDesc().stream()
                .map(oc -> toOrdenResponse(ordenCompraRepository.findDetalleById(oc.getId()).orElse(oc)))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrdenCompraResponse obtenerOrdenCompra(Long id) {
        OrdenCompra oc = ordenCompraRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden de compra con id " + id + "."));
        return toOrdenResponse(oc);
    }

    @Transactional
    public OrdenCompraResponse crearOrdenCompra(OrdenCompraRequest req) {
        Proveedor proveedor = proveedorRepository.findById(req.proveedorId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el proveedor con id " + req.proveedorId() + "."));
        Almacen almacen = almacenRepository.findById(req.almacenDestinoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el almacen destino con id " + req.almacenDestinoId() + "."));

        NumeracionDocumentoService.NumeroEmitido num = numeracionService.siguienteNumero(TipoDocumentoSerie.OC, "OC01");

        OrdenCompra oc = new OrdenCompra();
        oc.setSerie(num.serie());
        oc.setNumero(num.correlativo());
        oc.setCodigoDocumento(num.codigoFormateado());
        oc.setProveedor(proveedor);
        oc.setAlmacenDestino(almacen);
        oc.setEstado(EstadoOrdenCompra.BORRADOR);
        oc.setMoneda(req.moneda() != null && !req.moneda().isBlank() ? req.moneda().trim().toUpperCase() : "PEN");
        oc.setFechaEmision(LocalDate.now());
        oc.setFechaEsperada(req.fechaEsperada());
        oc.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));

        BigDecimal sumSubtotal = BigDecimal.ZERO;
        BigDecimal sumImpuesto = BigDecimal.ZERO;
        List<OrdenCompraLinea> lineas = new ArrayList<>();

        for (OrdenCompraLineaInput li : req.lineas()) {
            ProductoVariante variante = varianteRepository.findDetalleById(li.varianteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante con id " + li.varianteId() + "."));
            BigDecimal cant = li.cantidad().setScale(4, RoundingMode.HALF_UP);
            BigDecimal costo = li.costoUnitario().setScale(4, RoundingMode.HALF_UP);
            BigDecimal tasa = variante.getProducto().getImpuesto().getTasa();

            BigDecimal subLinea = cant.multiply(costo).setScale(2, RoundingMode.HALF_UP);
            BigDecimal impLinea = subLinea.multiply(tasa).divide(CIEN, 2, RoundingMode.HALF_UP);
            BigDecimal totLinea = subLinea.add(impLinea);

            OrdenCompraLinea linea = new OrdenCompraLinea();
            linea.setOrdenCompra(oc);
            linea.setVariante(variante);
            linea.setDescripcion(variante.getNombreVariante());
            linea.setCantidad(cant);
            linea.setCantRecibida(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
            linea.setCostoUnitario(costo);
            linea.setTasaImpuesto(tasa);
            linea.setSubtotal(subLinea);
            linea.setImpuestoMonto(impLinea);
            linea.setTotalLinea(totLinea);
            lineas.add(linea);

            sumSubtotal = sumSubtotal.add(subLinea);
            sumImpuesto = sumImpuesto.add(impLinea);
        }

        oc.setLineas(lineas);
        oc.setSubtotal(sumSubtotal.setScale(2, RoundingMode.HALF_UP));
        oc.setImpuestoTotal(sumImpuesto.setScale(2, RoundingMode.HALF_UP));
        oc.setTotal(sumSubtotal.add(sumImpuesto).setScale(2, RoundingMode.HALF_UP));

        OrdenCompra guardada = ordenCompraRepository.save(oc);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.COMPRA, guardada.getId(), null, EstadoOrdenCompra.BORRADOR.name(),
                "Creacion de orden " + guardada.getCodigoDocumento()
        );
        return obtenerOrdenCompra(guardada.getId());
    }

    @Transactional
    public OrdenCompraResponse confirmarOrdenCompra(Long id) {
        OrdenCompra oc = ordenCompraRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden de compra con id " + id + "."));
        if (oc.getEstado() != EstadoOrdenCompra.BORRADOR) {
            throw new ConflictoNegocioException("Solo se pueden confirmar ordenes de compra en estado BORRADOR.");
        }
        oc.setEstado(EstadoOrdenCompra.CONFIRMADA);
        ordenCompraRepository.save(oc);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.COMPRA, oc.getId(), EstadoOrdenCompra.BORRADOR.name(),
                EstadoOrdenCompra.CONFIRMADA.name(), "Confirmacion de orden de compra"
        );
        return toOrdenResponse(oc);
    }

    @Transactional
    public OrdenCompraResponse cancelarOrdenCompra(Long id, String motivo) {
        OrdenCompra oc = ordenCompraRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden de compra con id " + id + "."));
        if (oc.getEstado() != EstadoOrdenCompra.BORRADOR && oc.getEstado() != EstadoOrdenCompra.CONFIRMADA) {
            throw new ConflictoNegocioException("No se puede cancelar una orden de compra en estado " + oc.getEstado() + ".");
        }
        EstadoOrdenCompra anterior = oc.getEstado();
        oc.setEstado(EstadoOrdenCompra.CANCELADA);
        ordenCompraRepository.save(oc);
        estadoHistorialService.registrarTransicion(
                EntidadEstadoHistorial.COMPRA, oc.getId(), anterior.name(), EstadoOrdenCompra.CANCELADA.name(),
                motivo != null && !motivo.isBlank() ? motivo : "Cancelacion de orden de compra"
        );
        return toOrdenResponse(oc);
    }

    @Transactional
    public RecepcionCompraResponse recibirMercaderia(Long ordenId, RecepcionCompraRequest req) {
        OrdenCompra oc = ordenCompraRepository.findDetalleById(ordenId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden de compra con id " + ordenId + "."));
        if (oc.getEstado() != EstadoOrdenCompra.CONFIRMADA && oc.getEstado() != EstadoOrdenCompra.RECIBIDA_PARCIAL) {
            throw new ConflictoNegocioException(
                    "Solo se puede recibir mercaderia de ordenes CONFIRMADA o RECIBIDA_PARCIAL (actual: " + oc.getEstado() + ")."
            );
        }
        Ubicacion ubicacion = ubicacionRepository.findById(req.ubicacionDestinoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la ubicacion destino con id " + req.ubicacionDestinoId() + "."));
        if (!ubicacion.getAlmacen().getId().equals(oc.getAlmacenDestino().getId())) {
            throw new SolicitudInvalidaException("La ubicacion destino debe pertenecer al almacen de la orden de compra.");
        }

        Map<Long, OrdenCompraLinea> lineasMap = oc.getLineas().stream()
                .collect(Collectors.toMap(OrdenCompraLinea::getId, Function.identity()));

        NumeracionDocumentoService.NumeroEmitido numRec = numeracionService.siguienteNumero(TipoDocumentoSerie.REC, "REC01");

        UsuarioPrincipal actual = SecurityUtils.obtenerPrincipalActual().orElse(null);
        RecepcionCompra rec = new RecepcionCompra();
        rec.setSerie(numRec.serie());
        rec.setNumero(numRec.correlativo());
        rec.setCodigoDocumento(numRec.codigoFormateado());
        rec.setOrdenCompra(oc);
        rec.setUbicacion(ubicacion);
        rec.setObservaciones(NormalizacionCrmUtils.limpiarOpcional(req.observaciones()));
        rec.setUsuarioId(actual != null ? actual.id() : null);
        rec.setUsername(actual != null ? actual.username() : "sistema");
        rec.setFechaRecepcion(Instant.now());
        RecepcionCompra guardadaRec = recepcionRepository.save(rec);

        for (RecepcionLineaInput ri : req.lineas()) {
            OrdenCompraLinea linea = lineasMap.get(ri.ordenCompraLineaId());
            if (linea == null) {
                throw new SolicitudInvalidaException("La linea " + ri.ordenCompraLineaId() + " no pertenece a la orden " + oc.getCodigoDocumento() + ".");
            }
            BigDecimal cantRecibir = ri.cantidadRecibida().setScale(4, RoundingMode.HALF_UP);
            BigDecimal pendiente = linea.getCantidad().subtract(linea.getCantRecibida());
            if (cantRecibir.compareTo(pendiente) > 0) {
                throw new SolicitudInvalidaException(
                        "La cantidad a recibir (" + cantRecibir + ") supera el saldo pendiente (" + pendiente + ") de la linea."
                );
            }

            // Genera movimiento inmutable ENTRADA y recalcula costo promedio ponderado en M7
            inventarioService.registrarMovimiento(new MovimientoStockRequest(
                    TipoMovimientoStock.ENTRADA,
                    linea.getVariante().getId(),
                    null,
                    ubicacion.getId(),
                    ri.loteId(),
                    cantRecibir,
                    linea.getCostoUnitario(),
                    "Recepcion " + guardadaRec.getCodigoDocumento() + " de OC " + oc.getCodigoDocumento(),
                    "RECEPCION_COMPRA",
                    guardadaRec.getId()
            ));

            linea.setCantRecibida(linea.getCantRecibida().add(cantRecibir));
        }

        boolean completa = oc.getLineas().stream()
                .allMatch(l -> l.getCantRecibida().compareTo(l.getCantidad()) >= 0);
        EstadoOrdenCompra estadoAnterior = oc.getEstado();
        EstadoOrdenCompra estadoNuevo = completa ? EstadoOrdenCompra.RECIBIDA : EstadoOrdenCompra.RECIBIDA_PARCIAL;
        oc.setEstado(estadoNuevo);
        ordenCompraRepository.save(oc);

        if (estadoAnterior != estadoNuevo) {
            estadoHistorialService.registrarTransicion(
                    EntidadEstadoHistorial.COMPRA, oc.getId(), estadoAnterior.name(), estadoNuevo.name(),
                    "Recepcion " + guardadaRec.getCodigoDocumento()
            );
        }

        return new RecepcionCompraResponse(
                guardadaRec.getId(),
                guardadaRec.getCodigoDocumento(),
                oc.getId(),
                oc.getCodigoDocumento(),
                estadoNuevo,
                ubicacion.getId(),
                ubicacion.getCodigo(),
                guardadaRec.getObservaciones(),
                guardadaRec.getUsername(),
                guardadaRec.getFechaRecepcion()
        );
    }

    @Transactional
    public MovimientoStockResponse registrarDevolucionProveedor(Long ordenId, DevolucionProveedorRequest req) {
        OrdenCompra oc = ordenCompraRepository.findDetalleById(ordenId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden de compra con id " + ordenId + "."));
        if (oc.getEstado() != EstadoOrdenCompra.RECIBIDA_PARCIAL && oc.getEstado() != EstadoOrdenCompra.RECIBIDA) {
            throw new ConflictoNegocioException("Solo se pueden registrar devoluciones sobre ordenes recibidas.");
        }
        return inventarioService.registrarMovimiento(new MovimientoStockRequest(
                TipoMovimientoStock.SALIDA,
                req.varianteId(),
                req.ubicacionOrigenId(),
                null,
                req.loteId(),
                req.cantidad(),
                null,
                "Devolucion a proveedor (" + oc.getCodigoDocumento() + "): " + req.motivo().trim(),
                "DEVOLUCION_COMPRA",
                oc.getId()
        ));
    }

    private void aplicarProveedor(Proveedor p, ProveedorRequest req, String ruc) {
        p.setRazonSocial(req.razonSocial().trim());
        p.setNombreComercial(NormalizacionCrmUtils.limpiarOpcional(req.nombreComercial()));
        p.setRuc(ruc);
        p.setEmail(NormalizacionCrmUtils.limpiarOpcional(req.email()));
        p.setTelefono(NormalizacionCrmUtils.limpiarOpcional(req.telefono()));
        p.setDireccion(NormalizacionCrmUtils.limpiarOpcional(req.direccion()));
        p.setContactoNombre(NormalizacionCrmUtils.limpiarOpcional(req.contactoNombre()));
        p.setCondicionPagoDias(req.condicionPagoDias() != null ? req.condicionPagoDias() : 30);
        p.setActivo(req.activo());
    }

    private ProveedorResponse toProveedorResponse(Proveedor p) {
        return new ProveedorResponse(
                p.getId(), p.getRazonSocial(), p.getNombreComercial(), p.getRuc(),
                p.getEmail(), p.getTelefono(), p.getDireccion(), p.getContactoNombre(),
                p.getCondicionPagoDias(), p.isActivo()
        );
    }

    private OrdenCompraResponse toOrdenResponse(OrdenCompra oc) {
        List<OrdenCompraLineaResponse> lineas = oc.getLineas().stream()
                .map(l -> new OrdenCompraLineaResponse(
                        l.getId(),
                        l.getVariante().getId(),
                        l.getVariante().getSku(),
                        l.getDescripcion(),
                        l.getCantidad(),
                        l.getCantRecibida(),
                        l.getCantidad().subtract(l.getCantRecibida()),
                        l.getCostoUnitario(),
                        l.getTasaImpuesto(),
                        l.getSubtotal(),
                        l.getImpuestoMonto(),
                        l.getTotalLinea()
                ))
                .toList();
        return new OrdenCompraResponse(
                oc.getId(),
                oc.getCodigoDocumento(),
                oc.getProveedor().getId(),
                oc.getProveedor().getRazonSocial(),
                oc.getAlmacenDestino().getId(),
                oc.getAlmacenDestino().getNombre(),
                oc.getEstado(),
                oc.getMoneda(),
                oc.getFechaEmision(),
                oc.getFechaEsperada(),
                oc.getSubtotal(),
                oc.getImpuestoTotal(),
                oc.getTotal(),
                oc.getObservaciones(),
                lineas,
                oc.getFechaCreacion()
        );
    }
}
