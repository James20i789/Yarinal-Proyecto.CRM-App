package pe.yarinal.crm.service.automatizacion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pe.yarinal.crm.dto.automatizacion.AutomatizacionDtos.ResumenCicloAutomatizacionResponse;

@Component
public class AutomatizacionScheduler {

    private static final Logger log = LoggerFactory.getLogger(AutomatizacionScheduler.class);

    private final AutomatizacionService automatizacionService;

    public AutomatizacionScheduler(AutomatizacionService automatizacionService) {
        this.automatizacionService = automatizacionService;
    }

    @Scheduled(
            initialDelayString = "${app.automatizacion.initial-delay-ms:60000}",
            fixedDelayString = "${app.automatizacion.interval-ms:300000}"
    )
    public void ejecutarRevisionPeriodicaIdempotente() {
        ResumenCicloAutomatizacionResponse res = automatizacionService.ejecutarCicloProgramado();
        if (res.nuevasEjecuciones() > 0) {
            log.info(
                    "Ciclo automatizacion M5 ejecutado: reglas={}, nuevas={}, omitidasIdemp={}",
                    res.reglasEvaluadas(),
                    res.nuevasEjecuciones(),
                    res.ejecucionesOmitidasPorIdempotencia()
            );
        }
    }
}
