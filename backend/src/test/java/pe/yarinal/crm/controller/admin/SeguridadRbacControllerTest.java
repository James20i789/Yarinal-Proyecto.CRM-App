package pe.yarinal.crm.controller.admin;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.yarinal.crm.config.AppProperties;
import pe.yarinal.crm.config.CorsConfig;
import pe.yarinal.crm.controller.auth.AuthController;
import pe.yarinal.crm.dto.admin.response.AuditoriaResponse;
import pe.yarinal.crm.dto.admin.response.ConfiguracionEmpresaResponse;
import pe.yarinal.crm.dto.admin.response.EquipoResponse;
import pe.yarinal.crm.dto.admin.response.ImpuestoResponse;
import pe.yarinal.crm.dto.admin.response.RolResponse;
import pe.yarinal.crm.dto.admin.response.UsuarioResponse;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.auth.response.UsuarioActualResponse;
import pe.yarinal.crm.dto.common.PageResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.entity.enums.TipoImpuesto;
import pe.yarinal.crm.exception.CuentaBloqueadaException;
import pe.yarinal.crm.exception.GlobalExceptionHandler;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.service.admin.ConfiguracionAdminService;
import pe.yarinal.crm.service.admin.EquipoService;
import pe.yarinal.crm.service.admin.ParametroSistemaService;
import pe.yarinal.crm.service.admin.RolPermisoService;
import pe.yarinal.crm.service.admin.UsuarioService;
import pe.yarinal.crm.service.auth.AuthService;
import pe.yarinal.crm.service.auth.RateLimiterLoginService;
import pe.yarinal.crm.service.common.AuditoriaService;

@WebMvcTest(controllers = {
        AuthController.class,
        UsuarioController.class,
        RolPermisoController.class,
        EquipoController.class,
        ConfiguracionController.class,
        AuditoriaController.class
})
@EnableConfigurationProperties({AppProperties.class, JwtProperties.class})
@Import({SecurityConfig.class, JwtService.class, CorsConfig.class, GlobalExceptionHandler.class})
class SeguridadRbacControllerTest {

    private static final Map<String, Set<String>> MATRIZ_PERMISOS_ROL = Map.of(
            "ADMIN", Set.of("ADMIN:LEER", "ADMIN:CREAR", "ADMIN:EDITAR", "ADMIN:ELIMINAR", "AUDITORIA:LEER"),
            "GERENTE_VENTAS", Set.of("ADMIN:LEER", "AUDITORIA:LEER", "CRM:LEER", "VENTA:LEER"),
            "VENDEDOR", Set.of("CRM:LEER", "LEAD:LEER", "PIPELINE:LEER", "VENTA:LEER"),
            "ALMACENERO", Set.of("CATALOGO:LEER", "INVENTARIO:LEER", "INVENTARIO:CREAR"),
            "COMPRAS", Set.of("CATALOGO:LEER", "COMPRA:LEER", "COMPRA:CREAR"),
            "SOPORTE", Set.of("CRM:LEER", "POSTVENTA:LEER", "POSTVENTA:CREAR"),
            "SOLO_LECTURA", Set.of("CRM:LEER", "INVENTARIO:LEER", "VENTA:LEER", "REPORTE:LEER")
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private RateLimiterLoginService rateLimiterLoginService;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private RolPermisoService rolPermisoService;

    @MockitoBean
    private EquipoService equipoService;

    @MockitoBean
    private ConfiguracionAdminService configuracionService;

    @MockitoBean
    private ParametroSistemaService parametroSistemaService;

    @MockitoBean
    private AuditoriaService auditoriaService;

    @Test
    void endpointsProtegidosSinTokenOTokenAdulteradoDebenRetornar401ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/v1/admin/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token.adulterado.invalido"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginRefreshYLogoutDebenGestionarCookieHttpOnlyYManejarBloqueo403() throws Exception {
        UsuarioActualResponse perfil = new UsuarioActualResponse(
                1L, "admin", "admin@yarinal.pe", "Carlos Mendoza", Set.of("ADMIN"), Set.of("ADMIN:LEER")
        );
        TokenResponse tokenResponse = new TokenResponse(
                "jwt-acceso", "Bearer", 900L, Instant.parse("2026-12-09T21:15:00Z"), "refresh-1", perfil
        );
        when(authService.login(any(), any())).thenReturn(tokenResponse);
        when(authService.refresh(any(), any())).thenReturn(tokenResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"YarinalDemo2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("yarinal_refresh_token=refresh-1")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Strict")))
                .andExpect(jsonPath("$.accessToken").value("jwt-acceso"))
                .andExpect(jsonPath("$.usuario.username").value("admin"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(AuthController.NOMBRE_COOKIE_REFRESH, "refresh-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt-acceso"));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(new Cookie(AuthController.NOMBRE_COOKIE_REFRESH, "refresh-1")))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

        Instant bloqueo = Instant.parse("2026-12-09T22:00:00Z");
        when(authService.login(any(), any()))
                .thenThrow(new CuentaBloqueadaException("Cuenta bloqueada temporalmente.", bloqueo));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"vendedor\",\"password\":\"Erronea1!\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.bloqueadoHasta").value("2026-12-09T22:00:00Z"));
    }

    @Test
    void rolAdminDebeAccederALecturaYEscrituraEnTodosLosRecursosAdministrativos() throws Exception {
        String bearerAdmin = emitirBearer(1L, "admin", "ADMIN");
        prepararMocksLecturaYEscritura();

        mockMvc.perform(get("/api/v1/admin/usuarios").header(HttpHeaders.AUTHORIZATION, bearerAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(post("/api/v1/admin/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "ejecutivo1",
                                  "email": "ejecutivo1@yarinal.pe",
                                  "password": "ClaveInicial2026!",
                                  "nombreCompleto": "Ejecutivo Comercial",
                                  "activo": true,
                                  "roles": ["VENDEDOR"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/v1/admin/usuarios/10"));

        mockMvc.perform(put("/api/v1/admin/configuracion-empresa")
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreComercial": "Yarinal CRM App",
                                  "razonSocial": "Yarinal Comercial S.A.C.",
                                  "ruc": "20601234567",
                                  "moneda": "PEN",
                                  "zonaHoraria": "America/Lima",
                                  "impuestoDefectoId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moneda").value("PEN"));

        mockMvc.perform(get("/api/v1/admin/auditoria").header(HttpHeaders.AUTHORIZATION, bearerAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].accion").value("LOGIN_EXITOSO"));
    }

    @Test
    void rolGerenteVentasDebeTenerSoloLecturaEnAdministracionYAuditoriaYRecibir403AlModificar() throws Exception {
        String bearerGerente = emitirBearer(2L, "gerente", "GERENTE_VENTAS");
        prepararMocksLecturaYEscritura();

        mockMvc.perform(get("/api/v1/admin/usuarios").header(HttpHeaders.AUTHORIZATION, bearerGerente))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/admin/roles").header(HttpHeaders.AUTHORIZATION, bearerGerente))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/admin/equipos").header(HttpHeaders.AUTHORIZATION, bearerGerente))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/admin/configuracion-empresa").header(HttpHeaders.AUTHORIZATION, bearerGerente))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/admin/auditoria").header(HttpHeaders.AUTHORIZATION, bearerGerente))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, bearerGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "intento",
                                  "email": "intento@yarinal.pe",
                                  "password": "ClaveInicial2026!",
                                  "nombreCompleto": "Sin Permiso",
                                  "activo": true,
                                  "roles": ["VENDEDOR"]
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(put("/api/v1/admin/roles/3/permisos")
                        .header(HttpHeaders.AUTHORIZATION, bearerGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permisos\":[\"CRM:LEER\"]}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/configuracion-empresa")
                        .header(HttpHeaders.AUTHORIZATION, bearerGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreComercial": "Yarinal CRM App",
                                  "razonSocial": "Yarinal Comercial S.A.C.",
                                  "ruc": "20601234567",
                                  "moneda": "PEN",
                                  "zonaHoraria": "America/Lima",
                                  "impuestoDefectoId": 1
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"VENDEDOR", "ALMACENERO", "COMPRAS", "SOPORTE", "SOLO_LECTURA"})
    void rolesOperativosYSoloLecturaDebenAccederAMePeroRecibir403EnAdministracionYAuditoria(String codigoRol)
            throws Exception {
        String bearer = emitirBearer(20L, codigoRol.toLowerCase(), codigoRol);
        when(authService.obtenerUsuarioActual(20L)).thenReturn(new UsuarioActualResponse(
                20L, codigoRol.toLowerCase(), "user@yarinal.pe", "Usuario " + codigoRol,
                Set.of(codigoRol), MATRIZ_PERMISOS_ROL.get(codigoRol)
        ));

        mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value(codigoRol));

        mockMvc.perform(get("/api/v1/admin/usuarios").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/admin/configuracion-empresa").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/auditoria").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());
    }

    @Test
    void validacionesDeEntradaYRangoDeAuditoriaDebenRetornar400ProblemDetail() throws Exception {
        String bearerAdmin = emitirBearer(1L, "admin", "ADMIN");

        mockMvc.perform(post("/api/v1/admin/login-invalido"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores").isArray());

        mockMvc.perform(get("/api/v1/admin/auditoria")
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin)
                        .param("desde", "2026-12-10T10:00:00Z")
                        .param("hasta", "2026-12-09T10:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private String emitirBearer(Long id, String username, String codigoRol) {
        Rol rol = new Rol();
        rol.setId(1L);
        rol.setCodigo(codigoRol);
        for (String permisoCod : MATRIZ_PERMISOS_ROL.get(codigoRol)) {
            String[] partes = permisoCod.split(":");
            Permiso permiso = new Permiso();
            permiso.setCodigo(permisoCod);
            permiso.setModulo(ModuloPermiso.valueOf(partes[0]));
            permiso.setAccion(AccionPermiso.valueOf(partes[1]));
            rol.getPermisos().add(permiso);
        }
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setUsername(username);
        usuario.getRoles().add(rol);
        return "Bearer " + jwtService.emitirAccessToken(usuario).token();
    }

    private void prepararMocksLecturaYEscritura() {
        UsuarioResponse usuarioDto = new UsuarioResponse(
                10L, "ejecutivo1", "ejecutivo1@yarinal.pe", "Ejecutivo Comercial", null,
                true, 0, null, null, List.of("VENDEDOR"), Instant.parse("2026-12-09T20:00:00Z")
        );
        when(usuarioService.listar(any(), any(), any(), anyInt(), anyInt(), any()))
                .thenReturn(PageResponse.from(new PageImpl<>(List.of(usuarioDto), PageRequest.of(0, 20), 1)));
        when(usuarioService.crear(any(), any())).thenReturn(usuarioDto);

        when(rolPermisoService.listarRoles()).thenReturn(List.of(
                new RolResponse(1L, "ADMIN", "Administrador General", null, true, List.of("ADMIN:LEER"))
        ));
        when(equipoService.listar(any(), any(), anyInt(), anyInt(), any())).thenReturn(PageResponse.from(
                new PageImpl<>(List.of(new EquipoResponse(
                        1L, "Equipo Comercial Lima", null, true, null, List.of(), Instant.now()
                )), PageRequest.of(0, 20), 1)
        ));

        ImpuestoResponse igv = new ImpuestoResponse(
                1L, "IGV18", "IGV 18%", new BigDecimal("18.00"), TipoImpuesto.AFECTO, true, true
        );
        ConfiguracionEmpresaResponse cfg = new ConfiguracionEmpresaResponse(
                1L, "Yarinal CRM App", "Yarinal Comercial S.A.C.", "20601234567",
                null, null, null, "PEN", "America/Lima", igv, null, Instant.now()
        );
        when(configuracionService.obtenerConfiguracion()).thenReturn(cfg);
        when(configuracionService.actualizarConfiguracion(any(), any())).thenReturn(cfg);

        AuditoriaResponse aud = new AuditoriaResponse(
                1L, "USUARIO", 1L, "LOGIN_EXITOSO", 1L, "admin", Instant.now(), Map.of()
        );
        when(auditoriaService.buscar(any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt(), any()))
                .thenReturn(PageResponse.from(new PageImpl<>(List.of(aud), PageRequest.of(0, 20), 1)));
    }
}
