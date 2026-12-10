package pe.yarinal.crm.repository.crm;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.crm.Segmento;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

public interface SegmentoRepository extends JpaRepository<Segmento, Long> {

    List<Segmento> findByEntidadOrderByNombreAsc(EntidadPersonalizable entidad);

    List<Segmento> findAllByOrderByEntidadAscNombreAsc();

    boolean existsByEntidadAndNombreIgnoreCase(EntidadPersonalizable entidad, String nombre);

    boolean existsByEntidadAndNombreIgnoreCaseAndIdNot(
            EntidadPersonalizable entidad,
            String nombre,
            Long id
    );
}
