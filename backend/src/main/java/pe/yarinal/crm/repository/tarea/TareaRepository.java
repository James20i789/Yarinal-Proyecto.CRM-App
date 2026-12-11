package pe.yarinal.crm.repository.tarea;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import pe.yarinal.crm.entity.enums.EstadoTarea;
import pe.yarinal.crm.entity.tarea.Tarea;

public interface TareaRepository extends JpaRepository<Tarea, Long>, JpaSpecificationExecutor<Tarea> {

    @EntityGraph(attributePaths = {"responsable", "contacto", "empresa", "oportunidad"})
    Optional<Tarea> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"responsable", "contacto", "empresa", "oportunidad"})
    List<Tarea> findByResponsableIdAndArchivadoFalseAndEstadoInOrderByFechaVencimientoAsc(
            Long responsableId,
            List<EstadoTarea> estados
    );
}
