package pe.yarinal.crm.repository.automatizacion;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.automatizacion.EnvioCorreoLog;

public interface EnvioCorreoLogRepository extends JpaRepository<EnvioCorreoLog, Long> {

    @EntityGraph(attributePaths = {"plantilla", "reglaEjecucion"})
    List<EnvioCorreoLog> findTop100ByOrderByFechaRegistroDescIdDesc();
}
