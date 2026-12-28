package pe.yarinal.crm.controller.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.yarinal.crm.config.OpenApiConfig;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.request.RefreshTokenRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.auth.response.UsuarioActualResponse;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.security.UsuarioPrincipal;
import pe.yarinal.crm.service.auth.AuthService;
import pe.yarinal.crm.service.auth.RateLimiterLoginService;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticacion", description = "Inicio de sesion JWT, rotacion de refresh token y perfil activo")
public class AuthController {

    public static final String NOMBRE_COOKIE_REFRESH = "yarinal_refresh_token";

    private final AuthService authService;
    private final JwtProperties jwtProperties;
    private final RateLimiterLoginService rateLimiterLoginService;

    public AuthController(
            AuthService authService,
            JwtProperties jwtProperties,
            RateLimiterLoginService rateLimiterLoginService
    ) {
        this.authService = authService;
        this.jwtProperties = jwtProperties;
        this.rateLimiterLoginService = rateLimiterLoginService;
    }

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuario y emitir JWT de acceso + refresh token rotativo")
    public ResponseEntity<TokenResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        String ipHash = SecurityUtils.extraerIpHash(servletRequest);
        rateLimiterLoginService.verificarYRegistrar(ipHash);
        TokenResponse respuesta = authService.login(request, ipHash);
        ResponseCookie cookie = construirCookieRefresh(
                respuesta.refreshToken(),
                Duration.ofDays(jwtProperties.refreshTtlDays())
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(respuesta);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotar refresh token y obtener un nuevo JWT de acceso")
    public ResponseEntity<TokenResponse> refresh(
            @Valid @RequestBody(required = false) RefreshTokenRequest body,
            HttpServletRequest servletRequest
    ) {
        String tokenEntrante = extraerRefreshToken(body, servletRequest);
        TokenResponse respuesta = authService.refresh(tokenEntrante, SecurityUtils.extraerIpHash(servletRequest));
        ResponseCookie cookie = construirCookieRefresh(
                respuesta.refreshToken(),
                Duration.ofDays(jwtProperties.refreshTtlDays())
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(respuesta);
    }

    @PostMapping("/logout")
    @Operation(summary = "Revocar refresh token activo y limpiar cookie de sesion")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody(required = false) RefreshTokenRequest body,
            HttpServletRequest servletRequest
    ) {
        String tokenEntrante = extraerRefreshToken(body, servletRequest);
        authService.logout(tokenEntrante, SecurityUtils.extraerIpHash(servletRequest));
        ResponseCookie cookieVacia = construirCookieRefresh("", Duration.ZERO);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieVacia.toString())
                .build();
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "Consultar usuario autenticado, roles y permisos vigentes",
            security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA_SEGURIDAD_BEARER)
    )
    public ResponseEntity<UsuarioActualResponse> me(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(authService.obtenerUsuarioActual(principal.id()));
    }

    private String extraerRefreshToken(RefreshTokenRequest body, HttpServletRequest request) {
        if (body != null && body.refreshToken() != null && !body.refreshToken().isBlank()) {
            return body.refreshToken();
        }
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (NOMBRE_COOKIE_REFRESH.equals(cookie.getName())
                        && cookie.getValue() != null
                        && !cookie.getValue().isBlank()) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    private ResponseCookie construirCookieRefresh(String valor, Duration maxAge) {
        return ResponseCookie.from(NOMBRE_COOKIE_REFRESH, valor != null ? valor : "")
                .httpOnly(true)
                .secure(jwtProperties.cookieSecure())
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
    }
}
