package pe.yarinal.crm.repository.pipeline;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.enums.TipoEtapaPipeline;
import pe.yarinal.crm.entity.pipeline.EtapaPipeline;

public interface EtapaPipelineRepository extends JpaRepository<EtapaPipeline, Long> {

    List<EtapaPipeline> findByPipelineIdOrderByOrdenAsc(Long pipelineId);

    Optional<EtapaPipeline> findFirstByPipelineIdAndTipoAndActivoTrueOrderByOrdenAsc(
            Long pipelineId,
            TipoEtapaPipeline tipo
    );

    boolean existsByPipelineIdAndOrden(Long pipelineId, Integer orden);

    boolean existsByPipelineIdAndOrdenAndIdNot(Long pipelineId, Integer orden, Long id);
}
