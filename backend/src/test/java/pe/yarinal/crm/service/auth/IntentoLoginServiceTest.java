package pe.yarinal.crm.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.yarinal.crm.entity.admin.Usuario;
import pe.yarinal.crm.repository.admin.RefreshTokenRepository;
import pe.yarinal.crm.repository.admin.UsuarioRepository;
import pe.yarinal.crm.security.JwtProperties;
import pe.yarinal.crm.service.common.AuditoriaService;

@ExtendWith(MockitoExtension.class)
class IntentoLoginServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private AuditoriaService auditoriaService;

    private IntentoLoginService service;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties(
                "clave-hmac-sha256-prueba-unitaria-segura-2026-yarinal",
                15,
                7,
                5,
                15,
                false
        );
        service = new IntentoLoginService(usuarioRepository, refreshTokenRepository, props, auditoriaService);
    }

    @Test
    void intentoBajoUmbralDebeIncrementarContadorConBloqueoPesimistaSinBloquearCuenta() {
        Usuario usuario = new Usuario();
        usuario.setId(3L);
        usuario.setUsername("vendedor");
        usuario.setIntentosFallidos(2);

        when(usuarioRepository.bloquearPorId(3L)).thenReturn(Optional.of(usuario));

        Instant bloqueadoHasta = service.registrarIntentoFallido(3L, "ip-a");

        assertThat(bloqueadoHasta).isNull();
        assertThat(usuario.getIntentosFallidos()).isEqualTo(3);
        assertThat(usuario.getBloqueadoHasta()).isNull();
        verify(usuarioRepository).save(usuario);
        verify(auditoriaService).registrarExplicito(
                eq("USUARIO"), eq(3L), eq("LOGIN_FALLIDO"), eq(3L), eq("vendedor"), eq("ip-a"), any()
        );
    }

    @Test
    void quintoIntentoFallidoDebeBloquearCuentaTemporalmenteYAuditarEvento() {
        Usuario usuario = new Usuario();
        usuario.setId(3L);
        usuario.setUsername("vendedor");
        usuario.setIntentosFallidos(4);

        when(usuarioRepository.bloquearPorId(3L)).thenReturn(Optional.of(usuario));

        Instant bloqueadoHasta = service.registrarIntentoFallido(3L, "ip-b");

        assertThat(bloqueadoHasta).isNotNull().isAfter(Instant.now());
        assertThat(usuario.getIntentosFallidos()).isEqualTo(5);
        assertThat(usuario.getBloqueadoHasta()).isEqualTo(bloqueadoHasta);
        verify(auditoriaService).registrarExplicito(
                eq("USUARIO"), eq(3L), eq("CUENTA_BLOQUEADA"), eq(3L), eq("vendedor"), eq("ip-b"), any()
        );
    }
}
