package pe.yarinal.crm.service.lead;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.yarinal.crm.exception.LimiteTasaExcedidoException;

/**
 * Limitador de tasa por IP (ventana deslizante en memoria) para el endpoint publico de captacion.
 */
@Service
public class RateLimiterPublicoService {

    private final int maxSolicitudesPorVentana;
    private final Duration ventana;
    private final ConcurrentHashMap<String, Deque<Instant>> registrosPorIp = new ConcurrentHashMap<>();

    public RateLimiterPublicoService(
            @Value("${app.public-leads.max-requests-per-minute:10}") int maxSolicitudesPorVentana,
            @Value("${app.public-leads.window-seconds:60}") long ventanaSegundos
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
                        "Demasiadas solicitudes desde este origen. Intente nuevamente en unos segundos.",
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
