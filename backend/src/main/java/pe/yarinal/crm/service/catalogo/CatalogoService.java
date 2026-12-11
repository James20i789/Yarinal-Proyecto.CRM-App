package pe.yarinal.crm.service.catalogo;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.*;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.admin.Impuesto;
import pe.yarinal.crm.entity.catalogo.*;
import pe.yarinal.crm.exception.ConflictoNegocioException;
import pe.yarinal.crm.exception.RecursoNoEncontradoException;
import pe.yarinal.crm.exception.SolicitudInvalidaException;
import pe.yarinal.crm.repository.admin.ImpuestoRepository;
import pe.yarinal.crm.repository.catalogo.*;
import pe.yarinal.crm.service.common.PaginacionUtils;
import pe.yarinal.crm.service.crm.NormalizacionCrmUtils;

@Service
public class CatalogoService {

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final Map<String, String> CAMPOS_ORDEN = PaginacionUtils.mapaIdentidad(
            Set.of("id", "nombre", "precioVenta", "tipo", "fechaCreacion")
    );

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final ProductoVarianteRepository varianteRepository;
    private final ProductoKitComponenteRepository kitRepository;
    private final ListaPrecioRepository listaPrecioRepository;
    private final ListaPrecioItemRepository listaPrecioItemRepository;
    private final ImpuestoRepository impuestoRepository;

    public CatalogoService(
            CategoriaRepository categoriaRepository,
            ProductoRepository productoRepository,
            ProductoVarianteRepository varianteRepository,
            ProductoKitComponenteRepository kitRepository,
            ListaPrecioRepository listaPrecioRepository,
            ListaPrecioItemRepository listaPrecioItemRepository,
            ImpuestoRepository impuestoRepository
    ) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.varianteRepository = varianteRepository;
        this.kitRepository = kitRepository;
        this.listaPrecioRepository = listaPrecioRepository;
        this.listaPrecioItemRepository = listaPrecioItemRepository;
        this.impuestoRepository = impuestoRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarCategorias() {
        return categoriaRepository.findAllByOrderByRutaAsc().stream()
                .map(c -> new CategoriaResponse(
                        c.getId(),
                        c.getNombre(),
                        c.getPadre() != null ? c.getPadre().getId() : null,
                        c.getRuta(),
                        c.isActivo()
                ))
                .toList();
    }

    @Transactional
    public CategoriaResponse crearCategoria(CategoriaRequest req) {
        String nombre = req.nombre().trim();
        Categoria padre = null;
        String ruta;
        if (req.padreId() != null) {
            padre = categoriaRepository.findById(req.padreId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoria padre con id " + req.padreId() + "."));
            if (categoriaRepository.existsByNombreIgnoreCaseAndPadreId(nombre, padre.getId())) {
                throw new ConflictoNegocioException("Ya existe una subcategoria '" + nombre + "' bajo '" + padre.getNombre() + "'.");
            }
            ruta = padre.getRuta() + "/" + nombre;
        } else {
            if (categoriaRepository.existsByNombreIgnoreCaseAndPadreIsNull(nombre)) {
                throw new ConflictoNegocioException("Ya existe una categoria raiz '" + nombre + "'.");
            }
            ruta = "/" + nombre;
        }

        Categoria cat = new Categoria();
        cat.setNombre(nombre);
        cat.setPadre(padre);
        cat.setRuta(ruta);
        cat.setActivo(req.activo());
        Categoria guardada = categoriaRepository.save(cat);
        return new CategoriaResponse(
                guardada.getId(),
                guardada.getNombre(),
                padre != null ? padre.getId() : null,
                guardada.getRuta(),
                guardada.isActivo()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductoResponse> buscarProductos(FiltroProductoRequest filtro) {
        FiltroProductoRequest f = filtro != null
                ? filtro
                : new FiltroProductoRequest(null, null, null, null, true, 0, 20, null);
        Pageable pageable = PaginacionUtils.crearPageable(
                f.page() != null ? f.page() : 0,
                f.size() != null ? f.size() : 20,
                f.sort(),
                CAMPOS_ORDEN,
                "nombre",
                Sort.Direction.ASC
        );
        Page<Producto> pagina = productoRepository.findAll(construirSpec(f), pageable);
        return PageResponse.from(pagina.map(this::toProductoResponse));
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtenerProducto(Long id) {
        Producto p = productoRepository.findDetalleById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el producto con id " + id + "."));
        return toProductoResponse(p);
    }

    @Transactional
    public ProductoResponse crearProducto(ProductoRequest req) {
        Categoria categoria = categoriaRepository.findById(req.categoriaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoria con id " + req.categoriaId() + "."));
        Impuesto impuesto = impuestoRepository.findById(req.impuestoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el impuesto con id " + req.impuestoId() + "."));

        Producto prod = new Producto();
        prod.setNombre(req.nombre().trim());
        prod.setDescripcion(NormalizacionCrmUtils.limpiarOpcional(req.descripcion()));
        prod.setCategoria(categoria);
        prod.setUnidadMedida(req.unidadMedida().trim().toUpperCase());
        prod.setTipo(req.tipo());
        prod.setEsKit(req.esKit());
        prod.setImpuesto(impuesto);
        prod.setPrecioVenta(req.precioVenta().setScale(2, RoundingMode.HALF_UP));
        prod.setCtrlLote(req.ctrlLote());
        prod.setCtrlSerie(req.ctrlSerie());
        prod.setActivo(req.activo());

        Producto guardado = productoRepository.save(prod);

        if (req.variantes() != null && !req.variantes().isEmpty()) {
            for (VarianteRequest vr : req.variantes()) {
                crearVarianteInterna(guardado, vr);
            }
        } else {
            String skuAuto = "SKU-" + guardado.getId();
            crearVarianteInterna(guardado, new VarianteRequest(
                    skuAuto, null, guardado.getNombre(), null, guardado.getPrecioVenta(), BigDecimal.ZERO, true, true
            ));
        }

        if (req.esKit() && req.componentesKit() != null) {
            guardarComponentesKit(guardado, req.componentesKit());
        }

        return obtenerProducto(guardado.getId());
    }

    @Transactional
    public VarianteResponse agregarVariante(Long productoId, VarianteRequest req) {
        Producto prod = productoRepository.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el producto con id " + productoId + "."));
        ProductoVariante v = crearVarianteInterna(prod, req);
        return toVarianteResponse(v);
    }

    @Transactional(readOnly = true)
    public List<ListaPrecioResponse> listarListasPrecios() {
        return listaPrecioRepository.findAllByOrderByPrioridadAscNombreAsc().stream()
                .map(lp -> new ListaPrecioResponse(
                        lp.getId(),
                        lp.getCodigo(),
                        lp.getNombre(),
                        lp.getSegmento(),
                        lp.getMoneda(),
                        lp.getVigenteDesde(),
                        lp.getVigenteHasta(),
                        lp.getPrioridad(),
                        lp.isActivo(),
                        listaPrecioItemRepository.findByListaPrecioIdOrderByVarianteIdAscCantidadMinimaAsc(lp.getId())
                                .stream()
                                .map(this::toListaItemResponse)
                                .toList()
                ))
                .toList();
    }

    @Transactional
    public ListaPrecioResponse crearListaPrecio(ListaPrecioRequest req) {
        String codigo = req.codigo().trim().toUpperCase();
        if (listaPrecioRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictoNegocioException("Ya existe una lista de precios con codigo '" + codigo + "'.");
        }
        ListaPrecio lp = new ListaPrecio();
        lp.setCodigo(codigo);
        lp.setNombre(req.nombre().trim());
        lp.setSegmento(req.segmento().trim().toUpperCase());
        lp.setMoneda(req.moneda() != null && !req.moneda().isBlank() ? req.moneda().trim().toUpperCase() : "PEN");
        lp.setVigenteDesde(req.vigenteDesde());
        lp.setVigenteHasta(req.vigenteHasta());
        lp.setPrioridad(req.prioridad() != null ? req.prioridad() : 10);
        lp.setActivo(req.activo());
        ListaPrecio guardada = listaPrecioRepository.save(lp);
        return new ListaPrecioResponse(
                guardada.getId(), guardada.getCodigo(), guardada.getNombre(), guardada.getSegmento(),
                guardada.getMoneda(), guardada.getVigenteDesde(), guardada.getVigenteHasta(),
                guardada.getPrioridad(), guardada.isActivo(), List.of()
        );
    }

    @Transactional
    public ListaPrecioItemResponse agregarItemListaPrecio(Long listaPrecioId, ListaPrecioItemRequest req) {
        ListaPrecio lp = listaPrecioRepository.findById(listaPrecioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la lista de precios con id " + listaPrecioId + "."));
        ProductoVariante variante = varianteRepository.findDetalleById(req.varianteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante con id " + req.varianteId() + "."));
        if (req.precioFijo() == null && req.descuentoPorcentaje() == null) {
            throw new SolicitudInvalidaException("Debe indicar precioFijo o descuentoPorcentaje en el item de lista.");
        }
        ListaPrecioItem item = new ListaPrecioItem();
        item.setListaPrecio(lp);
        item.setVariante(variante);
        item.setCantidadMinima(req.cantidadMinima().setScale(4, RoundingMode.HALF_UP));
        item.setPrecioFijo(req.precioFijo() != null ? req.precioFijo().setScale(2, RoundingMode.HALF_UP) : null);
        item.setDescuentoPorcentaje(req.descuentoPorcentaje() != null ? req.descuentoPorcentaje().setScale(2, RoundingMode.HALF_UP) : null);
        return toListaItemResponse(listaPrecioItemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public PrecioResueltoResponse resolverPrecio(Long varianteId, Long listaPrecioId, BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SolicitudInvalidaException("La cantidad para resolver precio debe ser mayor a 0.");
        }
        ProductoVariante variante = varianteRepository.findDetalleById(varianteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante con id " + varianteId + "."));
        BigDecimal precioBase = variante.getPrecioVenta().setScale(2, RoundingMode.HALF_UP);
        BigDecimal precioFinal = precioBase;
        BigDecimal descAplicado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        String lpCodigo = null;

        if (listaPrecioId != null) {
            ListaPrecio lp = listaPrecioRepository.findById(listaPrecioId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la lista de precios con id " + listaPrecioId + "."));
            lpCodigo = lp.getCodigo();
            List<ListaPrecioItem> tramos = listaPrecioItemRepository
                    .findByListaPrecioIdAndVarianteIdOrderByCantidadMinimaDesc(listaPrecioId, varianteId);
            for (ListaPrecioItem tramo : tramos) {
                if (cantidad.compareTo(tramo.getCantidadMinima()) >= 0) {
                    if (tramo.getPrecioFijo() != null) {
                        precioFinal = tramo.getPrecioFijo().setScale(2, RoundingMode.HALF_UP);
                    } else if (tramo.getDescuentoPorcentaje() != null) {
                        descAplicado = tramo.getDescuentoPorcentaje().setScale(2, RoundingMode.HALF_UP);
                        BigDecimal factor = CIEN.subtract(descAplicado).divide(CIEN, 6, RoundingMode.HALF_UP);
                        precioFinal = precioBase.multiply(factor).setScale(2, RoundingMode.HALF_UP);
                    }
                    break;
                }
            }
        }

        BigDecimal subtotal = precioFinal.multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
        return new PrecioResueltoResponse(
                variante.getId(),
                variante.getSku(),
                listaPrecioId,
                lpCodigo,
                cantidad.setScale(4, RoundingMode.HALF_UP),
                precioBase,
                descAplicado,
                precioFinal,
                subtotal
        );
    }

    private ProductoVariante crearVarianteInterna(Producto prod, VarianteRequest vr) {
        String sku = vr.sku().trim().toUpperCase();
        if (varianteRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictoNegocioException("El SKU '" + sku + "' ya se encuentra registrado.");
        }
        String barras = NormalizacionCrmUtils.limpiarOpcional(vr.codigoBarras());
        if (barras != null && varianteRepository.existsByCodigoBarrasIgnoreCase(barras)) {
            throw new ConflictoNegocioException("El codigo de barras '" + barras + "' ya se encuentra registrado.");
        }
        ProductoVariante v = new ProductoVariante();
        v.setProducto(prod);
        v.setSku(sku);
        v.setCodigoBarras(barras);
        v.setNombreVariante(vr.nombreVariante().trim());
        v.setAtributos(vr.atributos());
        v.setPrecioVenta(vr.precioVenta().setScale(2, RoundingMode.HALF_UP));
        v.setCostoPromedio(vr.costoPromedio() != null ? vr.costoPromedio().setScale(4, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
        v.setPorDefecto(vr.porDefecto());
        v.setActivo(vr.activo());
        return varianteRepository.save(v);
    }

    private void guardarComponentesKit(Producto kit, List<KitComponenteRequest> componentes) {
        for (KitComponenteRequest cr : componentes) {
            ProductoVariante comp = varianteRepository.findById(cr.componenteVarianteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la variante componente con id " + cr.componenteVarianteId() + "."));
            ProductoKitComponente kc = new ProductoKitComponente();
            kc.setKitProducto(kit);
            kc.setComponenteVariante(comp);
            kc.setCantidad(cr.cantidad().setScale(4, RoundingMode.HALF_UP));
            kitRepository.save(kc);
        }
    }

    private Specification<Producto> construirSpec(FiltroProductoRequest f) {
        return (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (f.activo() != null) {
                preds.add(cb.equal(root.get("activo"), f.activo()));
            }
            if (f.q() != null && !f.q().isBlank()) {
                String p = "%" + f.q().trim().toLowerCase() + "%";
                preds.add(cb.like(cb.lower(root.get("nombre")), p));
            }
            if (f.categoriaId() != null) {
                preds.add(cb.equal(root.get("categoria").get("id"), f.categoriaId()));
            }
            if (f.tipo() != null) {
                preds.add(cb.equal(root.get("tipo"), f.tipo()));
            }
            if (f.esKit() != null) {
                preds.add(cb.equal(root.get("esKit"), f.esKit()));
            }
            return cb.and(preds.toArray(Predicate[]::new));
        };
    }

    private ProductoResponse toProductoResponse(Producto p) {
        List<VarianteResponse> vars = varianteRepository.findByProductoIdOrderByPorDefectoDescIdAsc(p.getId()).stream()
                .map(this::toVarianteResponse)
                .toList();
        List<KitComponenteResponse> kits = p.isEsKit()
                ? kitRepository.findByKitProductoIdOrderByIdAsc(p.getId()).stream()
                        .map(k -> new KitComponenteResponse(
                                k.getId(),
                                k.getComponenteVariante().getId(),
                                k.getComponenteVariante().getSku(),
                                k.getComponenteVariante().getNombreVariante(),
                                k.getCantidad()
                        ))
                        .toList()
                : List.of();
        return new ProductoResponse(
                p.getId(),
                p.getNombre(),
                p.getDescripcion(),
                p.getCategoria().getId(),
                p.getCategoria().getRuta(),
                p.getUnidadMedida(),
                p.getTipo(),
                p.isEsKit(),
                p.getImpuesto().getId(),
                p.getImpuesto().getCodigo(),
                p.getImpuesto().getTasa(),
                p.getPrecioVenta(),
                p.isCtrlLote(),
                p.isCtrlSerie(),
                p.isActivo(),
                vars,
                kits,
                p.getFechaActualizacion()
        );
    }

    private VarianteResponse toVarianteResponse(ProductoVariante v) {
        return new VarianteResponse(
                v.getId(),
                v.getProducto().getId(),
                v.getProducto().getNombre(),
                v.getSku(),
                v.getCodigoBarras(),
                v.getNombreVariante(),
                v.getAtributos(),
                v.getPrecioVenta(),
                v.getCostoPromedio(),
                v.isPorDefecto(),
                v.isActivo()
        );
    }

    private ListaPrecioItemResponse toListaItemResponse(ListaPrecioItem i) {
        return new ListaPrecioItemResponse(
                i.getId(),
                i.getListaPrecio().getId(),
                i.getVariante().getId(),
                i.getVariante().getSku(),
                i.getVariante().getNombreVariante(),
                i.getCantidadMinima(),
                i.getPrecioFijo(),
                i.getDescuentoPorcentaje()
        );
    }
}
