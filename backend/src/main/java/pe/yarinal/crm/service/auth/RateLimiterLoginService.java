package pe.yarinal.crm.service.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.yarinal.crm.exception.LimiteTasaExcedidoException;

/**
 * Limitador de tasa por IP (ventana deslizante en memoria) para /api/v1/auth/login,
 * mitigando ataques de fuerza bruta y password spraying multiusuario (SEC-04).
 */
@Service
public class RateLimiterLoginService {

    private final int maxSolicitudesPorVentana;
    private final Duration ventana;
    private final ConcurrentHashMap<String, Deque<Instant>> registrosPorIp = new ConcurrentHashMap<>();

    public RateLimiterLoginService(
            @Value("${app.auth.login-max-requests-per-minute:60}") int maxSolicitudesPorVentana,
            @Value("${app.auth.login-window-seconds:60}") long ventanaSegundos
    ) {
        this.maxSolicitudesPorVentana = Math.max(1, maxSolicitudesPorVentana);
        this.ventana = Duration.ofSeconds(Math.max(1, ventanaSegundos));
    }

    public void verificarYRegistrar(String claveIp) {
        String clave = (claveIp == null || claveIp.isBlank()) ? "desconocida" : claveIp.trim();
        Instant ahora = Instant.now();
        Instant corte = ahora.minus(ventana);

        Deque<Instant> cola = registrosPorIp.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (cola) {
            while (!cola.isEmpty() && cola.peekFirst().isBefore(corte)) {
                cola.pollFirst();
            }
            if (cola.size() >= maxSolicitudesPorVentana) {
                Instant masAntigua = cola.peekFirst();
                long esperarSeg = masAntigua != null
                        ? Math.max(1L, Duration.between(ahora, masAntigua.plus(ventana)).toSeconds() + 1L)
                        : ventana.toSeconds();
                throw new LimiteTasaExcedidoException(
                        "Demasiados intentos de inicio de sesion desde este origen. Intente nuevamente en unos segundos.",
                        esperarSeg
                );
            }
            cola.addLast(ahora);
        }
    }

    public void limpiar() {
        registrosPorIp.clear();
    }
}
