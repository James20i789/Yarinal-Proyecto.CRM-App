package pe.yarinal.crm.repository.compra;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.compra.RecepcionCompra;

public interface RecepcionCompraRepository extends JpaRepository<RecepcionCompra, Long> {

    @EntityGraph(attributePaths = {"ordenCompra", "ubicacion"})
    List<RecepcionCompra> findByOrdenCompraIdOrderByFechaRecepcionDesc(Long ordenCompraId);
}
