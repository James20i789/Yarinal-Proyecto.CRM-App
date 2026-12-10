package pe.yarinal.crm.repository.crm;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.crm.PropiedadDef;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

public interface PropiedadDefRepository extends JpaRepository<PropiedadDef, Long> {

    List<PropiedadDef> findByEntidadTipoOrderByIdAsc(EntidadPersonalizable entidadTipo);

    List<PropiedadDef> findByEntidadTipoAndActivoTrueOrderByIdAsc(EntidadPersonalizable entidadTipo);

    Optional<PropiedadDef> findByEntidadTipoAndCodigoIgnoreCase(
            EntidadPersonalizable entidadTipo,
            String codigo
    );

    boolean existsByEntidadTipoAndCodigoIgnoreCase(EntidadPersonalizable entidadTipo, String codigo);

    boolean existsByEntidadTipoAndCodigoIgnoreCaseAndIdNot(
            EntidadPersonalizable entidadTipo,
            String codigo,
            Long id
    );
}
