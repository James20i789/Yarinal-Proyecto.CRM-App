package pe.yarinal.crm.repository.inventario;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.inventario.Ubicacion;

public interface UbicacionRepository extends JpaRepository<Ubicacion, Long> {

    @EntityGraph(attributePaths = {"almacen"})
    List<Ubicacion> findByAlmacenIdOrderByCodigoAsc(Long almacenId);

    @EntityGraph(attributePaths = {"almacen"})
    List<Ubicacion> findAllByOrderByAlmacenIdAscCodigoAsc();

    boolean existsByAlmacenIdAndCodigoIgnoreCase(Long almacenId, String codigo);
}
