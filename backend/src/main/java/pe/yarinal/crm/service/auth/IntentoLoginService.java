package pe.yarinal.crm.service.auth;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.repository.admin.RefreshTokenRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.service.common.AuditoriaService;

@Service
public class IntentoLoginService {

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProperties jwtProperties;
    private final AuditoriaService auditoriaService;

    public IntentoLoginService(
            UsuarioRepository usuarioRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtProperties jwtProperties,
            AuditoriaService auditoriaService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtProperties = jwtProperties;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Instant registrarIntentoFallido(Long usuarioId, String ipHash) {
        // Bloqueo pesimista: evita perder incrementos ante intentos fallidos concurrentes
        Usuario usuario = usuarioRepository.bloquearPorId(usuarioId).orElse(null);
        if (usuario == null) {
            return null;
        }

        Instant ahora = Instant.now();
        int nuevosIntentos = usuario.getIntentosFallidos() + 1;
        usuario.setIntentosFallidos(nuevosIntentos);

        Instant bloqueadoHasta = null;
        String accionAuditoria = "LOGIN_FALLIDO";
        if (nuevosIntentos >= jwtProperties.maxIntentosFallidos()) {
            bloqueadoHasta = ahora.plus(jwtProperties.bloqueoMinutos(), ChronoUnit.MINUTES);
            usuario.setBloqueadoHasta(bloqueadoHasta);
            accionAuditoria = "CUENTA_BLOQUEADA";
        }
        usuarioRepository.save(usuario);

        auditoriaService.registrarExplicito(
                "USUARIO",
                usuario.getId(),
                accionAuditoria,
                usuario.getId(),
                usuario.getUsername(),
                ipHash,
                Map.of("intentosFallidos", nuevosIntentos)
        );
        return bloqueadoHasta;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revocarSesionesPorReusoRefresh(Long usuarioId, String username, String ipHash) {
        int revocados = refreshTokenRepository.revocarActivosPorUsuario(usuarioId);
        auditoriaService.registrarExplicito(
                "REFRESH_TOKEN",
                usuarioId,
                "REFRESH_REUSO_REVOCADO",
                usuarioId,
                username,
                ipHash,
                Map.of("tokensRevocados", revocados)
        );
    }
}
