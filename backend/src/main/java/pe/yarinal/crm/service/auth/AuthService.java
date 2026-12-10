package pe.yarinal.crm.service.auth;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.dto.auth.request.LoginRequest;
import pe.yarinal.crm.dto.auth.response.TokenResponse;
import pe.yarinal.crm.dto.auth.response.UsuarioActualResponse;
import pe.yarinal.crm.entity.admin.Permiso;
import pe.yarinal.crm.entity.admin.RefreshToken;
import pe.yarinal.crm.entity.admin.Rol;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.exception.AutenticacionException;
import pe.yarinal.crm.exception.CuentaBloqueadaException;
import pe.yarinal.crm.repository.admin.RefreshTokenRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.security.JwtService;
import pe.yarinal.crm.security.SecurityUtils;
import pe.yarinal.crm.service.common.AuditoriaService;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String MENSAJE_CREDENCIALES_INVALIDAS = "Credenciales de acceso invalidas.";

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final IntentoLoginService intentoLoginService;
    private final AuditoriaService auditoriaService;
    /** Hash de referencia generado al arranque para ecualizar tiempos ante usernames inexistentes. */
    private final String hashReferenciaTiempo;

    public AuthService(
            UsuarioRepository usuarioRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            JwtProperties jwtProperties,
            IntentoLoginService intentoLoginService,
            AuditoriaService auditoriaService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.intentoLoginService = intentoLoginService;
        this.auditoriaService = auditoriaService;
        byte[] semilla = new byte[24];
        SECURE_RANDOM.nextBytes(semilla);
        this.hashReferenciaTiempo = passwordEncoder.encode(Base64.getEncoder().encodeToString(semilla));
    }

    @Transactional
    public TokenResponse login(LoginRequest request, String ipHash) {
        String username = request.username().trim();
        Usuario usuario = usuarioRepository.findConRolesYPermisosByUsernameIgnoreCase(username).orElse(null);
        if (usuario == null) {
            // Ecualiza el tiempo de respuesta para no revelar si el username existe
            passwordEncoder.matches(request.password(), hashReferenciaTiempo);
            throw new AutenticacionException(MENSAJE_CREDENCIALES_INVALIDAS);
        }

        Instant ahora = Instant.now();
        if (usuario.estaBloqueadoEn(ahora)) {
            throw new CuentaBloqueadaException(
                    "La cuenta se encuentra bloqueada temporalmente por intentos fallidos.",
                    usuario.getBloqueadoHasta()
            );
        }

        if (!passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            Instant bloqueadoHasta = intentoLoginService.registrarIntentoFallido(usuario.getId(), ipHash);
            if (bloqueadoHasta != null) {
                throw new CuentaBloqueadaException(
                        "La cuenta ha sido bloqueada temporalmente tras superar los intentos permitidos.",
                        bloqueadoHasta
                );
            }
            throw new AutenticacionException(MENSAJE_CREDENCIALES_INVALIDAS);
        }

        if (!usuario.isActivo()) {
            throw new AutenticacionException("La cuenta de usuario se encuentra desactivada.");
        }

        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuario.setUltimoAcceso(ahora);
        usuarioRepository.save(usuario);

        String refreshPlano = emitirYGuardarRefreshToken(usuario, ahora);
        JwtService.TokenEmitido access = jwtService.emitirAccessToken(usuario);

        auditoriaService.registrarExplicito(
                "USUARIO",
                usuario.getId(),
                "LOGIN_EXITOSO",
                usuario.getId(),
                usuario.getUsername(),
                ipHash,
                Map.of("roles", access.roles())
        );

        return construirTokenResponse(usuario, access, refreshPlano);
    }

    @Transactional
    public TokenResponse refresh(String refreshTokenPlano, String ipHash) {
        if (refreshTokenPlano == null || refreshTokenPlano.isBlank()) {
            throw new AutenticacionException("No se proporciono un refresh token.");
        }

        String hashActual = SecurityUtils.sha256Hex(refreshTokenPlano.trim());
        RefreshToken tokenActual = refreshTokenRepository.findConUsuarioByTokenHash(hashActual)
                .orElseThrow(() -> new AutenticacionException("Refresh token invalido o no registrado."));

        Usuario usuario = tokenActual.getUsuario();
        if (tokenActual.isRevocado()) {
            intentoLoginService.revocarSesionesPorReusoRefresh(usuario.getId(), usuario.getUsername(), ipHash);
            throw new AutenticacionException("Refresh token revocado. Inicie sesion nuevamente.");
        }

        Instant ahora = Instant.now();
        if (tokenActual.getExpiraEn().isBefore(ahora)) {
            tokenActual.setRevocado(true);
            refreshTokenRepository.save(tokenActual);
            throw new AutenticacionException("El refresh token ha expirado.");
        }

        if (!usuario.isActivo()) {
            throw new AutenticacionException("La cuenta de usuario se encuentra desactivada.");
        }
        if (usuario.estaBloqueadoEn(ahora)) {
            throw new CuentaBloqueadaException(
                    "La cuenta se encuentra bloqueada temporalmente.",
                    usuario.getBloqueadoHasta()
            );
        }

        String nuevoRefreshPlano = generarTokenAleatorio();
        String nuevoHash = SecurityUtils.sha256Hex(nuevoRefreshPlano);

        tokenActual.setRevocado(true);
        tokenActual.setReemplazadoPorHash(nuevoHash);
        refreshTokenRepository.save(tokenActual);

        guardarRefreshTokenConHash(usuario, nuevoHash, ahora);
        JwtService.TokenEmitido nuevoAccess = jwtService.emitirAccessToken(usuario);

        return construirTokenResponse(usuario, nuevoAccess, nuevoRefreshPlano);
    }

    @Transactional
    public void logout(String refreshTokenPlano, String ipHash) {
        if (refreshTokenPlano == null || refreshTokenPlano.isBlank()) {
            return;
        }
        String hash = SecurityUtils.sha256Hex(refreshTokenPlano.trim());
        refreshTokenRepository.findConUsuarioByTokenHash(hash).ifPresent(token -> {
            if (!token.isRevocado()) {
                token.setRevocado(true);
                refreshTokenRepository.save(token);
            }
            Usuario usuario = token.getUsuario();
            auditoriaService.registrarExplicito(
                    "USUARIO",
                    usuario.getId(),
                    "LOGOUT",
                    usuario.getId(),
                    usuario.getUsername(),
                    ipHash,
                    Map.of()
            );
        });
    }

    @Transactional(readOnly = true)
    public UsuarioActualResponse obtenerUsuarioActual(Long usuarioId) {
        Usuario usuario = usuarioRepository.findConRolesYPermisosById(usuarioId)
                .orElseThrow(() -> new AutenticacionException("Sesion invalida o usuario inexistente."));
        if (!usuario.isActivo()) {
            throw new AutenticacionException("La cuenta de usuario se encuentra desactivada.");
        }

        Set<String> roles = new TreeSet<>();
        Set<String> permisos = new TreeSet<>();
        for (Rol rol : usuario.getRoles()) {
            roles.add(rol.getCodigo());
            for (Permiso permiso : rol.getPermisos()) {
                permisos.add(permiso.getCodigo());
            }
        }

        return new UsuarioActualResponse(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getEmail(),
                usuario.getNombreCompleto(),
                Set.copyOf(roles),
                Set.copyOf(permisos)
        );
    }

    private String emitirYGuardarRefreshToken(Usuario usuario, Instant ahora) {
        String plano = generarTokenAleatorio();
        String hash = SecurityUtils.sha256Hex(plano);
        guardarRefreshTokenConHash(usuario, hash, ahora);
        return plano;
    }

    private void guardarRefreshTokenConHash(Usuario usuario, String hash, Instant ahora) {
        RefreshToken entidad = new RefreshToken();
        entidad.setUsuario(usuario);
        entidad.setTokenHash(hash);
        entidad.setExpiraEn(ahora.plus(jwtProperties.refreshTtlDays(), ChronoUnit.DAYS));
        entidad.setRevocado(false);
        entidad.setFechaCreacion(ahora);
        refreshTokenRepository.save(entidad);
    }

    private String generarTokenAleatorio() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private TokenResponse construirTokenResponse(
            Usuario usuario,
            JwtService.TokenEmitido access,
            String refreshPlano
    ) {
        UsuarioActualResponse perfil = new UsuarioActualResponse(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getEmail(),
                usuario.getNombreCompleto(),
                access.roles(),
                access.permisos()
        );
        return new TokenResponse(
                access.token(),
                "Bearer",
                access.expiraEnSegundos(),
                access.expiraEn(),
                refreshPlano,
                perfil
        );
    }
}
