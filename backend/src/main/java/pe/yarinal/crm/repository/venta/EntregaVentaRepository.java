package pe.yarinal.crm.repository.venta;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.venta.EntregaVenta;

public interface EntregaVentaRepository extends JpaRepository<EntregaVenta, Long> {

    @EntityGraph(attributePaths = {"pedido"})
    List<EntregaVenta> findByPedidoIdOrderByFechaEntregaDesc(Long pedidoId);
}
