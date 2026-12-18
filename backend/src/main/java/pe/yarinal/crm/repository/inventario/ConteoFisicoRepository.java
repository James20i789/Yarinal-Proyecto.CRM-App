package pe.yarinal.crm.repository.inventario;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.inventario.ConteoFisico;

public interface ConteoFisicoRepository extends JpaRepository<ConteoFisico, Long> {

    @EntityGraph(attributePaths = {"almacen", "aprobadoPor", "lineas", "lineas.variante", "lineas.ubicacion", "lineas.lote"})
    Optional<ConteoFisico> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"almacen", "aprobadoPor", "lineas", "lineas.variante", "lineas.ubicacion", "lineas.lote"})
    List<ConteoFisico> findAllByOrderByFechaCreacionDescIdDesc();
}
