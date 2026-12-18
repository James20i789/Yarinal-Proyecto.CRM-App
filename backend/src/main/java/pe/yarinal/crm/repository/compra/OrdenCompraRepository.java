package pe.yarinal.crm.repository.compra;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.compra.OrdenCompra;

public interface OrdenCompraRepository extends JpaRepository<OrdenCompra, Long> {

    @EntityGraph(attributePaths = {"proveedor", "almacenDestino", "lineas", "lineas.variante"})
    Optional<OrdenCompra> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"proveedor", "almacenDestino", "lineas", "lineas.variante"})
    List<OrdenCompra> findAllByOrderByFechaCreacionDescIdDesc();
}
