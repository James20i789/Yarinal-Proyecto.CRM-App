package pe.yarinal.crm.repository.crm;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.crm.PropiedadValor;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

public interface PropiedadValorRepository extends JpaRepository<PropiedadValor, Long> {

    @EntityGraph(attributePaths = "definicion")
    List<PropiedadValor> findConDefinicionByEntidadTipoAndEntidadId(
            EntidadPersonalizable entidadTipo,
            Long entidadId
    );

    @EntityGraph(attributePaths = "definicion")
    List<PropiedadValor> findConDefinicionByEntidadTipoAndEntidadIdIn(
            EntidadPersonalizable entidadTipo,
            Collection<Long> entidadIds
    );

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM PropiedadValor pv WHERE pv.entidadTipo = :tipo AND pv.entidadId = :entidadId")
    void eliminarPorEntidad(
            @Param("tipo") EntidadPersonalizable tipo,
            @Param("entidadId") Long entidadId
    );
}
