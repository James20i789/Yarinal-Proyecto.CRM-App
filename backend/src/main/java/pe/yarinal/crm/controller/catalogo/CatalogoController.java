package pe.yarinal.crm.controller.catalogo;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.yarinal.crm.dto.catalogo.CatalogoDtos.*;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.service.catalogo.CatalogoService;

@RestController
@RequestMapping("/api/v1/catalogo")
@Tag(name = "M6 · Catalogo y Listas de Precios")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping("/categorias")
    @PreAuthorize("hasAuthority('CATALOGO:LEER')")
    public List<CategoriaResponse> listarCategorias() {
        return catalogoService.listarCategorias();
    }

    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CATALOGO:CREAR')")
    public CategoriaResponse crearCategoria(@Valid @RequestBody CategoriaRequest req) {
        return catalogoService.crearCategoria(req);
    }

    @PostMapping("/productos/buscar")
    @PreAuthorize("hasAuthority('CATALOGO:LEER')")
    public PageResponse<ProductoResponse> buscarProductos(@RequestBody(required = false) FiltroProductoRequest filtro) {
        return catalogoService.buscarProductos(filtro);
    }

    @GetMapping("/productos/{id}")
    @PreAuthorize("hasAuthority('CATALOGO:LEER')")
    public ProductoResponse obtenerProducto(@PathVariable Long id) {
        return catalogoService.obtenerProducto(id);
    }

    @PostMapping("/productos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CATALOGO:CREAR')")
    public ProductoResponse crearProducto(@Valid @RequestBody ProductoRequest req) {
        return catalogoService.crearProducto(req);
    }

    @PostMapping("/productos/{id}/variantes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CATALOGO:CREAR')")
    public VarianteResponse agregarVariante(@PathVariable Long id, @Valid @RequestBody VarianteRequest req) {
        return catalogoService.agregarVariante(id, req);
    }

    @GetMapping("/listas-precios")
    @PreAuthorize("hasAuthority('CATALOGO:LEER')")
    public List<ListaPrecioResponse> listarListasPrecios() {
        return catalogoService.listarListasPrecios();
    }

    @PostMapping("/listas-precios")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CATALOGO:CREAR')")
    public ListaPrecioResponse crearListaPrecio(@Valid @RequestBody ListaPrecioRequest req) {
        return catalogoService.crearListaPrecio(req);
    }

    @PostMapping("/listas-precios/{id}/items")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CATALOGO:EDITAR')")
    public ListaPrecioItemResponse agregarItemLista(
            @PathVariable Long id,
            @Valid @RequestBody ListaPrecioItemRequest req
    ) {
        return catalogoService.agregarItemListaPrecio(id, req);
    }

    @GetMapping("/precio-resuelto")
    @PreAuthorize("hasAuthority('CATALOGO:LEER')")
    public PrecioResueltoResponse resolverPrecio(
            @RequestParam Long varianteId,
            @RequestParam(required = false) Long listaPrecioId,
            @RequestParam(defaultValue = "1") BigDecimal cantidad
    ) {
        return catalogoService.resolverPrecio(varianteId, listaPrecioId, cantidad);
    }
}
