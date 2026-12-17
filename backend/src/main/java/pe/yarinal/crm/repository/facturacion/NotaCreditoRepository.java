package pe.yarinal.crm.repository.facturacion;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.facturacion.NotaCredito;

public interface NotaCreditoRepository extends JpaRepository<NotaCredito, Long> {

    @EntityGraph(attributePaths = {"factura"})
    List<NotaCredito> findByFacturaIdOrderByFechaEmisionDescIdDesc(Long facturaId);
}
