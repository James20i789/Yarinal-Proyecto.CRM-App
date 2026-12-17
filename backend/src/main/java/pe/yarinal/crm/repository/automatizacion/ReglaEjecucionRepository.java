package pe.yarinal.crm.repository.automatizacion;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.automatizacion.ReglaEjecucion;

public interface ReglaEjecucionRepository extends JpaRepository<ReglaEjecucion, Long> {

    boolean existsByClaveIdemp(String claveIdemp);

    @EntityGraph(attributePaths = {"regla"})
    List<ReglaEjecucion> findTop100ByOrderByFechaEjecucionDescIdDesc();

    @EntityGraph(attributePaths = {"regla"})
    List<ReglaEjecucion> findByReglaIdOrderByFechaEjecucionDescIdDesc(Long reglaId);
}
