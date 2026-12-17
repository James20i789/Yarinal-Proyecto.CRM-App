package pe.yarinal.crm.repository.automatizacion;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.automatizacion.PlantillaCorreo;

public interface PlantillaCorreoRepository extends JpaRepository<PlantillaCorreo, Long> {

    List<PlantillaCorreo> findAllByOrderByCodigoAsc();

    Optional<PlantillaCorreo> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);
}
