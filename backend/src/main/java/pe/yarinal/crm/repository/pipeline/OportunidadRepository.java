package pe.yarinal.crm.repository.pipeline;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import pe.yarinal.crm.entity.enums.EstadoOportunidad;
import pe.yarinal.crm.entity.pipeline.Oportunidad;

public interface OportunidadRepository
        extends JpaRepository<Oportunidad, Long>, JpaSpecificationExecutor<Oportunidad> {

    @EntityGraph(attributePaths = {"pipeline", "etapa", "contacto", "empresa", "propietario", "equipo", "motivoCierre"})
    Optional<Oportunidad> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"etapa", "contacto", "empresa", "propietario", "equipo"})
    List<Oportunidad> findByPipelineIdAndArchivadoFalseOrderByFechaCreacionDesc(Long pipelineId);

    @EntityGraph(attributePaths = {"contacto", "empresa", "propietario"})
    List<Oportunidad> findByEstadoAndArchivadoFalseOrderByIdAsc(EstadoOportunidad estado);
}
