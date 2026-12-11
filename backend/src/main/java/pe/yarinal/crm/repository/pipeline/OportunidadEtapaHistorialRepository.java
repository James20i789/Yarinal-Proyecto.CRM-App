package pe.yarinal.crm.repository.pipeline;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.pipeline.OportunidadEtapaHistorial;

public interface OportunidadEtapaHistorialRepository extends JpaRepository<OportunidadEtapaHistorial, Long> {

    @EntityGraph(attributePaths = {"etapaAnterior", "etapaNueva"})
    List<OportunidadEtapaHistorial> findByOportunidadIdOrderByFechaCambioDescIdDesc(Long oportunidadId);
}
