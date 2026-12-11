package pe.yarinal.crm.repository.inventario;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.inventario.ReglaReabastecimiento;

public interface ReglaReabastecimientoRepository extends JpaRepository<ReglaReabastecimiento, Long> {

    @EntityGraph(attributePaths = {"variante", "variante.producto", "almacen"})
    List<ReglaReabastecimiento> findByActivoTrueOrderByAlmacenIdAscVarianteIdAsc();

    boolean existsByVarianteIdAndAlmacenId(Long varianteId, Long almacenId);
}
