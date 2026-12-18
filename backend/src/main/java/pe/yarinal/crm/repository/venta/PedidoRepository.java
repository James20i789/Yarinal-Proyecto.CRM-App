package pe.yarinal.crm.repository.venta;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.venta.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @EntityGraph(attributePaths = {"cotizacion", "contacto", "empresa", "almacen", "propietario", "lineas", "lineas.variante"})
    Optional<Pedido> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"cotizacion", "contacto", "empresa", "almacen", "propietario", "lineas", "lineas.variante"})
    List<Pedido> findAllByOrderByFechaCreacionDescIdDesc();
}
