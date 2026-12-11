package pe.yarinal.crm.controller.venta;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.config.CorsConfig;
import pe.yarinal.crm.controller.compra.CompraController;
import pe.yarinal.crm.dto.venta.VentaDtos.PedidoResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.EstadoPedido;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.compra.CompraService;
import pe.yarinal.crm.service.venta.VentaService;

@WebMvcTest(controllers = {CompraController.class, VentaController.class})
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class ComprasVentasRbacControllerTest {

    private static final Map<String, Set<String>> PERMISOS_POR_ROL = Map.of(
            "COMPRAS", Set.of("COMPRA:LEER", "COMPRA:CREAR", "COMPRA:EDITAR", "COMPRA:ELIMINAR", "VENTA:LEER"),
            "VENDEDOR", Set.of("VENTA:LEER", "VENTA:CREAR", "VENTA:EDITAR"),
            "SOLO_LECTURA", Set.of("COMPRA:LEER", "VENTA:LEER")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CompraService compraService;

    @MockitoBean
    private VentaService ventaService;

    @Test
    void respetaMatrizRbacEntreComprasVendedorYSoloLectura() throws Exception {
        String tokenCompras = emitirToken("compras", "COMPRAS");
        String tokenVendedor = emitirToken("vendedor", "VENDEDOR");
        String tokenLectura = emitirToken("lectura", "SOLO_LECTURA");

        when(compraService.listarProveedores()).thenReturn(List.of());
        when(ventaService.confirmarPedido(1L)).thenReturn(new PedidoResponse(
                1L, "PED01-000001", null, null, null, null, null, 1L, "Principal",
                EstadoPedido.CONFIRMADO, "PEN", BigDecimal.ZERO, BigDecimal.TEN, BigDecimal.ZERO,
                BigDecimal.ONE, BigDecimal.TEN, "Vendedor", null, List.of(), Instant.now()
        ));

        // SOLO_LECTURA lee proveedores (200) pero no puede confirmar pedidos (403)
        mockMvc.perform(get("/api/v1/compras/proveedores").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/ventas/pedidos/1/confirmar").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura))
                .andExpect(status().isForbidden());

        // VENDEDOR puede confirmar pedido (200), pero no cancelar pedido (403) ni crear proveedor (403)
        mockMvc.perform(post("/api/v1/ventas/pedidos/1/confirmar").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/ventas/pedidos/1/cancelar").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/compras/proveedores")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"razonSocial\":\"Demo\",\"ruc\":\"20123456789\",\"condicionPagoDias\":30,\"activo\":true}"))
                .andExpect(status().isForbidden());

        // COMPRAS puede cancelar OC pero recibe 403 al crear pedido de venta
        mockMvc.perform(post("/api/v1/ventas/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenCompras)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"almacenId\":1,\"lineas\":[{\"varianteId\":1,\"cantidad\":1}]}"))
                .andExpect(status().isForbidden());
    }

    private String emitirToken(String username, String rolCodigo) {
        Usuario u = new Usuario();
        u.setId(30L);
        u.setUsername(username);
        u.setEmail(username + "@yarinal.pe");
        u.setNombreCompleto(username);
        u.setActivo(true);

        Rol rol = new Rol();
        rol.setId(1L);
        rol.setCodigo(rolCodigo);
        rol.setNombre(rolCodigo);

        for (String pCod : PERMISOS_POR_ROL.get(rolCodigo)) {
            String[] partes = pCod.split(":");
            Permiso p = new Permiso();
            p.setCodigo(pCod);
            p.setModulo(ModuloPermiso.valueOf(partes[0]));
            p.setAccion(AccionPermiso.valueOf(partes[1]));
            rol.getPermisos().add(p);
        }
        u.getRoles().add(rol);
        return jwtService.emitirAccessToken(u).token();
    }
}
