package pe.yarinal.crm.repository.facturacion;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.facturacion.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    @EntityGraph(attributePaths = {"factura", "detalles"})
    List<Pago> findByFacturaIdOrderByFechaPagoDescIdDesc(Long facturaId);

    @EntityGraph(attributePaths = {"detalles"})
    List<Pago> findByFacturaIdAndRevertidoFalseOrderByIdAsc(Long facturaId);
}
