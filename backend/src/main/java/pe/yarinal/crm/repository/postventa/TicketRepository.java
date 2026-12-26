package pe.yarinal.crm.repository.postventa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.enums.EstadoTicket;
import pe.yarinal.crm.entity.postventa.Ticket;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @EntityGraph(attributePaths = {"contacto", "contacto.propietario", "empresa", "empresa.propietario", "pedido", "pedido.propietario", "responsable"})
    Optional<Ticket> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"contacto", "contacto.propietario", "empresa", "empresa.propietario", "pedido", "pedido.propietario", "responsable"})
    List<Ticket> findAllByOrderByFechaCreacionDescIdDesc();

    @EntityGraph(attributePaths = {"contacto", "contacto.propietario", "empresa", "empresa.propietario", "pedido", "pedido.propietario", "responsable"})
    List<Ticket> findByEstadoOrderByLimiteResolucionAsc(EstadoTicket estado);
}
