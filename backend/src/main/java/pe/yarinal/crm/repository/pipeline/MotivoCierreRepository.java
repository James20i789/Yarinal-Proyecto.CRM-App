package pe.yarinal.crm.repository.pipeline;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.enums.TipoMotivoCierre;
import pe.yarinal.crm.entity.pipeline.MotivoCierre;

public interface MotivoCierreRepository extends JpaRepository<MotivoCierre, Long> {

    List<MotivoCierre> findAllByOrderByTipoAscNombreAsc();

    List<MotivoCierre> findByTipoAndActivoTrueOrderByNombreAsc(TipoMotivoCierre tipo);

    boolean existsByCodigoIgnoreCase(String codigo);
}
