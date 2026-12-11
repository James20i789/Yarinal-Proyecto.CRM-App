package pe.yarinal.crm.controller.inventario;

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
import pe.yarinal.crm.controller.catalogo.CatalogoController;
import pe.yarinal.crm.dto.inventario.InventarioDtos.ConteoFisicoResponse;
import pe.yarinal.crm.dto.inventario.InventarioDtos.MovimientoStockResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.EstadoConteoFisico;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.entity.enums.TipoMovimientoStock;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.catalogo.CatalogoService;
import pe.yarinal.crm.service.inventario.InventarioService;

@WebMvcTest(controllers = {CatalogoController.class, InventarioController.class})
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class CatalogoInventarioRbacControllerTest {

    private static final Map<String, Set<String>> PERMISOS_POR_ROL = Map.of(
            "ADMIN", Set.of("CATALOGO:LEER", "CATALOGO:CREAR", "INVENTARIO:LEER", "INVENTARIO:CREAR", "INVENTARIO:APROBAR"),
            "ALMACENERO", Set.of("CATALOGO:LEER", "CATALOGO:CREAR", "INVENTARIO:LEER", "INVENTARIO:CREAR", "INVENTARIO:EDITAR"),
            "SOLO_LECTURA", Set.of("CATALOGO:LEER", "INVENTARIO:LEER")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CatalogoService catalogoService;

    @MockitoBean
    private InventarioService inventarioService;

    @Test
    void almaceneroPuedeRegistrarMovimientosPeroSoloAdminPuedeAprobarConteo() throws Exception {
        String tokenAlm = emitirToken("almacenero", "ALMACENERO");
        String tokenAdmin = emitirToken("admin", "ADMIN");
        String tokenLectura = emitirToken("lectura", "SOLO_LECTURA");

        when(inventarioService.listarExistencias(any(), any())).thenReturn(List.of());
        when(inventarioService.registrarMovimiento(any())).thenReturn(new MovimientoStockResponse(
                1L, TipoMovimientoStock.ENTRADA, 1L, "SKU-1", "Var 1",
                null, null, 1L, "A1-STOCK", null, null,
                BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN, "Ingreso", null, null, "almacenero", Instant.now()
        ));
        when(inventarioService.aprobarConteo(1L)).thenReturn(new ConteoFisicoResponse(
                1L, "CNT01-000001", 1L, "Almacen Principal", EstadoConteoFisico.APROBADO,
                null, "Admin", Instant.now(), List.of(), Instant.now()
        ));

        // SOLO_LECTURA consulta existencias (200) pero no crea movimientos (403)
        mockMvc.perform(get("/api/v1/inventario/existencias").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/inventario/movimientos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenLectura)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"varianteId\":1,\"ubicacionDestinoId\":1,\"cantidad\":5,\"motivo\":\"Test\"}"))
                .andExpect(status().isForbidden());

        // ALMACENERO crea movimientos (201) pero no aprueba conteos (403)
        mockMvc.perform(post("/api/v1/inventario/movimientos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAlm)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"varianteId\":1,\"ubicacionDestinoId\":1,\"cantidad\":5,\"motivo\":\"Ingreso\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/inventario/conteos/1/aprobar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAlm))
                .andExpect(status().isForbidden());

        // ADMIN tiene INVENTARIO:APROBAR -> 200
        mockMvc.perform(post("/api/v1/inventario/conteos/1/aprobar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isOk());
    }

    private String emitirToken(String username, String rolCodigo) {
        Usuario u = new Usuario();
        u.setId(20L);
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
