package pe.yarinal.crm.repository.inventario;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.inventario.LoteSerie;

public interface LoteSerieRepository extends JpaRepository<LoteSerie, Long> {

    @EntityGraph(attributePaths = {"variante"})
    List<LoteSerie> findByVarianteIdOrderByFechaVencimientoAscCodigoAsc(Long varianteId);

    Optional<LoteSerie> findByVarianteIdAndCodigoIgnoreCase(Long varianteId, String codigo);

    boolean existsByVarianteIdAndCodigoIgnoreCase(Long varianteId, String codigo);
}
