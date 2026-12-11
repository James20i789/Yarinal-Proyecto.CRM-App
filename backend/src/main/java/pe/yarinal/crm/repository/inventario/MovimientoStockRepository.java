package pe.yarinal.crm.repository.inventario;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.inventario.MovimientoStock;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {

    @EntityGraph(attributePaths = {"variante", "variante.producto", "ubicacionOrigen", "ubicacionDestino", "lote"})
    Page<MovimientoStock> findByVarianteIdOrderByFechaDescIdDesc(Long varianteId, Pageable pageable);

    @EntityGraph(attributePaths = {"variante", "variante.producto", "ubicacionOrigen", "ubicacionDestino", "lote"})
    List<MovimientoStock> findByVarianteIdOrderByFechaAscIdAsc(Long varianteId);

    @EntityGraph(attributePaths = {"variante", "variante.producto", "ubicacionOrigen", "ubicacionDestino", "lote"})
    Page<MovimientoStock> findAllByOrderByFechaDescIdDesc(Pageable pageable);
}
