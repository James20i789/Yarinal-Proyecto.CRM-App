package pe.yarinal.crm.repository.lead;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.enums.EntidadEstadoHistorial;
import pe.yarinal.crm.entity.lead.EstadoHistorial;

public interface EstadoHistorialRepository extends JpaRepository<EstadoHistorial, Long> {

    List<EstadoHistorial> findByEntidadTipoAndEntidadIdOrderByFechaCambioDescIdDesc(
            EntidadEstadoHistorial entidadTipo,
            Long entidadId
    );
}
