package pe.yarinal.crm.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.auth.response.UsuarioActualResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.RefreshToken;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.entity.enums.AccionPermiso;
import pe.yarinal.crm.entity.enums.ModuloPermiso;
import pe.yarinal.crm.exception.AutenticacionException;
import pe.yarinal.crm.exception.CuentaBloqueadaException;
import pe.yarinal.crm.repository.admin.RefreshTokenRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityConfig;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.common.AuditoriaService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String HASH_DEMO_SEMILLA =
            "$2a$10$kxuyQN/YWO1VCCPeK/vk3OmXQfZ8ddB8TJPYWD3/Nghu1lF97PZpW";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private IntentoLoginService intentoLoginService;

    @Mock
    private AuditoriaService auditoriaService;

    private PasswordEncoder passwordEncoder;
    private JwtDecoder jwtDecoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        SecurityConfig securityConfig = new SecurityConfig();
        JwtProperties props = new JwtProperties(
                "clave-hmac-sha256-prueba-unitaria-segura-2026-yarinal",
                15,
                7,
                5,
                15,
                false
        );
        passwordEncoder = securityConfig.passwordEncoder();
        JwtEncoder jwtEncoder = securityConfig.jwtEncoder(props);
        jwtDecoder = securityConfig.jwtDecoder(props);
        JwtService jwtService = new JwtService(jwtEncoder, props);

        authService = new AuthService(
                usuarioRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtService,
                props,
                intentoLoginService,
                auditoriaService
        );
    }

    @Test
    void hashSemillaDemoDebeCorresponderAClaveDocumentada() {
        assertThat(passwordEncoder.matches("YarinalDemo2026!", HASH_DEMO_SEMILLA)).isTrue();
    }

    @Test
    void loginExitosoDebeEmitirJwtValidoGuardarHashRefreshYReiniciarIntentos() {
        Usuario admin = crearUsuarioActivo(1L, "admin", "ADMIN", Set.of("ADMIN:LEER", "AUDITORIA:LEER"));
        admin.setIntentosFallidos(3);
        admin.setBloqueadoHasta(Instant.now().minus(5, ChronoUnit.MINUTES));

        when(usuarioRepository.findConRolesYPermisosByUsernameIgnoreCase("admin"))
                .thenReturn(Optional.of(admin));

        TokenResponse respuesta = authService.login(
                new LoginRequest("admin", "YarinalDemo2026!"),
                "iphash123"
        );

        assertThat(respuesta.tokenType()).isEqualTo("Bearer");
        assertThat(respuesta.accessToken()).isNotBlank();
        assertThat(respuesta.refreshToken()).isNotBlank();
        assertThat(respuesta.usuario().username()).isEqualTo("admin");
        assertThat(respuesta.usuario().roles()).containsExactly("ADMIN");
        assertThat(respuesta.usuario().permisos()).containsExactlyInAnyOrder("ADMIN:LEER", "AUDITORIA:LEER");

        Jwt decodificado = jwtDecoder.decode(respuesta.accessToken());
        assertThat(decodificado.getSubject()).isEqualTo("admin");
        assertThat(decodificado.<Number>getClaim("uid").longValue()).isEqualTo(1L);

        assertThat(admin.getIntentosFallidos()).isZero();
        assertThat(admin.getBloqueadoHasta()).isNull();
        assertThat(admin.getUltimoAcceso()).isNotNull();

        ArgumentCaptor<RefreshToken> captorRefresh = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captorRefresh.capture());
        RefreshToken guardado = captorRefresh.getValue();
        assertThat(guardado.getTokenHash())
                .isNotEqualTo(respuesta.refreshToken())
                .isEqualTo(SecurityUtils.sha256Hex(respuesta.refreshToken()));

        verify(auditoriaService).registrarExplicito(
                eq("USUARIO"),
                eq(1L),
                eq("LOGIN_EXITOSO"),
                eq(1L),
                eq("admin"),
                eq("iphash123"),
                any()
        );
    }

    @Test
    void loginConUsernameInexistenteDebeLanzarAutenticacionExceptionSinFiltrarExistencia() {
        when(usuarioRepository.findConRolesYPermisosByUsernameIgnoreCase("desconocido"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("desconocido", "ClaveIncorrecta1!"), "ip1"))
                .isInstanceOf(AutenticacionException.class)
                .hasMessage("Credenciales de acceso invalidas.");

        verify(intentoLoginService, never()).registrarIntentoFallido(any(), any());
    }

    @Test
    void loginFallidoQueAlcanzaUmbralDebeLanzarCuentaBloqueadaException() {
        Usuario vendedor = crearUsuarioActivo(3L, "vendedor", "VENDEDOR", Set.of("CRM:LEER"));
        Instant bloqueo = Instant.now().plus(15, ChronoUnit.MINUTES);

        when(usuarioRepository.findConRolesYPermisosByUsernameIgnoreCase("vendedor"))
                .thenReturn(Optional.of(vendedor));
        when(intentoLoginService.registrarIntentoFallido(3L, "ip2")).thenReturn(bloqueo);

        assertThatThrownBy(() -> authService.login(new LoginRequest("vendedor", "ClaveErronea!"), "ip2"))
                .isInstanceOf(CuentaBloqueadaException.class)
                .satisfies(ex -> assertThat(((CuentaBloqueadaException) ex).getBloqueadoHasta()).isEqualTo(bloqueo));
    }

    @Test
    void loginConCuentaYaBloqueadaDebeRechazarInclusoConClaveCorrecta() {
        Usuario vendedor = crearUsuarioActivo(3L, "vendedor", "VENDEDOR", Set.of("CRM:LEER"));
        vendedor.setBloqueadoHasta(Instant.now().plus(10, ChronoUnit.MINUTES));

        when(usuarioRepository.findConRolesYPermisosByUsernameIgnoreCase("vendedor"))
                .thenReturn(Optional.of(vendedor));

        assertThatThrownBy(() -> authService.login(new LoginRequest("vendedor", "YarinalDemo2026!"), "ip3"))
                .isInstanceOf(CuentaBloqueadaException.class);

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void refreshValidoDebeRotarTokenYRevocarAnterior() {
        Usuario gerente = crearUsuarioActivo(2L, "gerente", "GERENTE_VENTAS", Set.of("ADMIN:LEER"));
        String tokenEntrante = "refresh-token-original-seguro";
        String hashEntrante = SecurityUtils.sha256Hex(tokenEntrante);

        RefreshToken registroActual = new RefreshToken();
        registroActual.setId(10L);
        registroActual.setUsuario(gerente);
        registroActual.setTokenHash(hashEntrante);
        registroActual.setExpiraEn(Instant.now().plus(5, ChronoUnit.DAYS));
        registroActual.setRevocado(false);

        when(refreshTokenRepository.findConUsuarioByTokenHash(hashEntrante))
                .thenReturn(Optional.of(registroActual));

        TokenResponse nuevo = authService.refresh(tokenEntrante, "ip4");

        assertThat(nuevo.refreshToken()).isNotBlank().isNotEqualTo(tokenEntrante);
        assertThat(registroActual.isRevocado()).isTrue();
        assertThat(registroActual.getReemplazadoPorHash())
                .isEqualTo(SecurityUtils.sha256Hex(nuevo.refreshToken()));
    }

    @Test
    void reusoDeRefreshTokenRevocadoDebeRevocarTodasLasSesionesDelUsuario() {
        Usuario gerente = crearUsuarioActivo(2L, "gerente", "GERENTE_VENTAS", Set.of("ADMIN:LEER"));
        String tokenReusado = "refresh-token-ya-usado";
        String hashReusado = SecurityUtils.sha256Hex(tokenReusado);

        RefreshToken registroRevocado = new RefreshToken();
        registroRevocado.setId(11L);
        registroRevocado.setUsuario(gerente);
        registroRevocado.setTokenHash(hashReusado);
        registroRevocado.setExpiraEn(Instant.now().plus(5, ChronoUnit.DAYS));
        registroRevocado.setRevocado(true);

        when(refreshTokenRepository.findConUsuarioByTokenHash(hashReusado))
                .thenReturn(Optional.of(registroRevocado));

        assertThatThrownBy(() -> authService.refresh(tokenReusado, "ip5"))
                .isInstanceOf(AutenticacionException.class)
                .hasMessageContaining("revocado");

        verify(intentoLoginService).revocarSesionesPorReusoRefresh(2L, "gerente", "ip5");
    }

    @Test
    void logoutDebeRevocarTokenYRegistrarAuditoria() {
        Usuario soporte = crearUsuarioActivo(6L, "soporte", "SOPORTE", Set.of("POSTVENTA:LEER"));
        String tokenPlano = "token-sesion-activa";
        String hash = SecurityUtils.sha256Hex(tokenPlano);

        RefreshToken activo = new RefreshToken();
        activo.setUsuario(soporte);
        activo.setTokenHash(hash);
        activo.setRevocado(false);
        activo.setExpiraEn(Instant.now().plus(2, ChronoUnit.DAYS));

        when(refreshTokenRepository.findConUsuarioByTokenHash(hash)).thenReturn(Optional.of(activo));

        authService.logout(tokenPlano, "ip6");

        assertThat(activo.isRevocado()).isTrue();
        verify(refreshTokenRepository).save(activo);
        verify(auditoriaService).registrarExplicito(
                eq("USUARIO"),
                eq(6L),
                eq("LOGOUT"),
                eq(6L),
                eq("soporte"),
                eq("ip6"),
                any()
        );
    }

    @Test
    void obtenerUsuarioActualDebeRetornarRolesYPermisosVigentes() {
        Usuario lectura = crearUsuarioActivo(7L, "lectura", "SOLO_LECTURA", Set.of("CRM:LEER", "REPORTE:LEER"));
        when(usuarioRepository.findConRolesYPermisosById(7L)).thenReturn(Optional.of(lectura));

        UsuarioActualResponse perfil = authService.obtenerUsuarioActual(7L);

        assertThat(perfil.id()).isEqualTo(7L);
        assertThat(perfil.roles()).containsExactly("SOLO_LECTURA");
        assertThat(perfil.permisos()).containsExactlyInAnyOrder("CRM:LEER", "REPORTE:LEER");
    }

    private Usuario crearUsuarioActivo(Long id, String username, String codigoRol, Set<String> codigosPermiso) {
        Rol rol = new Rol();
        rol.setId(1L);
        rol.setCodigo(codigoRol);
        rol.setNombre(codigoRol);
        for (String cod : codigosPermiso) {
            String[] partes = cod.split(":");
            Permiso p = new Permiso();
            p.setCodigo(cod);
            p.setModulo(ModuloPermiso.valueOf(partes[0]));
            p.setAccion(AccionPermiso.valueOf(partes[1]));
            rol.getPermisos().add(p);
        }

        Usuario u = new Usuario();
        u.setId(id);
        u.setUsername(username);
        u.setEmail(username + "@yarinal.pe");
        u.setNombreCompleto("Usuario " + username);
        u.setPasswordHash(HASH_DEMO_SEMILLA);
        u.setActivo(true);
        u.getRoles().add(rol);
        return u;
    }
}
