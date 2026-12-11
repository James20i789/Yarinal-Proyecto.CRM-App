package pe.yarinal.crm.repository.pipeline;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.pipeline.Pipeline;

public interface PipelineRepository extends JpaRepository<Pipeline, Long> {

    @EntityGraph(attributePaths = {"etapas"})
    List<Pipeline> findAllByOrderByPorDefectoDescNombreAsc();

    @EntityGraph(attributePaths = {"etapas"})
    Optional<Pipeline> findWithEtapasById(Long id);

    @EntityGraph(attributePaths = {"etapas"})
    Optional<Pipeline> findFirstByPorDefectoTrueAndActivoTrueOrderByIdAsc();

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
