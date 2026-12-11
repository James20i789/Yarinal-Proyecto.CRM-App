package pe.yarinal.crm.repository.venta;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.venta.ReservaStock;

public interface ReservaStockRepository extends JpaRepository<ReservaStock, Long> {

    @EntityGraph(attributePaths = {"existencia", "existencia.ubicacion", "pedidoLinea", "pedidoLinea.variante"})
    List<ReservaStock> findByPedidoIdAndActivaTrueOrderByIdAsc(Long pedidoId);

    @EntityGraph(attributePaths = {"existencia", "existencia.ubicacion"})
    List<ReservaStock> findByPedidoLineaIdAndActivaTrueOrderByIdAsc(Long pedidoLineaId);
}
