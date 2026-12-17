package pe.yarinal.crm.repository.automatizacion;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.automatizacion.ReglaAutomatizacion;
import pe.yarinal.crm.entity.enums.DisparadorAutomatizacion;

public interface ReglaAutomatizacionRepository extends JpaRepository<ReglaAutomatizacion, Long> {

    @EntityGraph(attributePaths = {"plantilla"})
    List<ReglaAutomatizacion> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"plantilla"})
    Optional<ReglaAutomatizacion> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"plantilla"})
    List<ReglaAutomatizacion> findByDisparadorAndActivoTrueOrderByIdAsc(DisparadorAutomatizacion disparador);

    @EntityGraph(attributePaths = {"plantilla"})
    List<ReglaAutomatizacion> findByActivoTrueOrderByIdAsc();

    boolean existsByCodigoIgnoreCase(String codigo);
}
