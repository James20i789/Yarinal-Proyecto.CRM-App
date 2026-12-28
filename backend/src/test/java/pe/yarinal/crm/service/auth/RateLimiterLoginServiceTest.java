package pe.yarinal.crm.service.auth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import pe.yarinal.crm.exception.LimiteTasaExcedidoException;

class RateLimiterLoginServiceTest {

    @Test
    void bloqueaIpAlSuperarLimitePorVentanaSinAfectarOtrosOrigenes() {
        RateLimiterLoginService limiter = new RateLimiterLoginService(3, 60);

        assertThatCode(() -> limiter.verificarYRegistrar("ip-hash-a")).doesNotThrowAnyException();
        assertThatCode(() -> limiter.verificarYRegistrar("ip-hash-a")).doesNotThrowAnyException();
        assertThatCode(() -> limiter.verificarYRegistrar("ip-hash-a")).doesNotThrowAnyException();

        assertThatThrownBy(() -> limiter.verificarYRegistrar("ip-hash-a"))
                .isInstanceOf(LimiteTasaExcedidoException.class)
                .hasMessageContaining("Demasiados intentos");

        // Otra IP distinta debe poder operar normalmente
        assertThatCode(() -> limiter.verificarYRegistrar("ip-hash-b")).doesNotThrowAnyException();
    }
}
