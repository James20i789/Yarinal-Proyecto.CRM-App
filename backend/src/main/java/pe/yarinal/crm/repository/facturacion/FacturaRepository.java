package pe.yarinal.crm.repository.facturacion;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.enums.EstadoFactura;
import pe.yarinal.crm.entity.facturacion.Factura;

public interface FacturaRepository extends JpaRepository<Factura, Long> {

    @EntityGraph(attributePaths = {"pedido", "pedido.almacen", "pedido.propietario", "contacto", "empresa", "lineas", "lineas.variante", "lineas.pedidoLinea"})
    Optional<Factura> findDetalleById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Factura f JOIN FETCH f.pedido p JOIN FETCH p.almacen WHERE f.id = :id")
    Optional<Factura> bloquearPorId(@Param("id") Long id);

    @EntityGraph(attributePaths = {"pedido", "pedido.almacen", "pedido.propietario", "contacto", "empresa", "lineas", "lineas.variante", "lineas.pedidoLinea"})
    List<Factura> findAllByOrderByFechaCreacionDescIdDesc();

    @EntityGraph(attributePaths = {"pedido", "pedido.propietario", "contacto", "empresa"})
    List<Factura> findByEstadoInAndSaldoGreaterThanOrderByFechaVencimientoAsc(
            List<EstadoFactura> estados,
            java.math.BigDecimal saldoMin
    );
}
