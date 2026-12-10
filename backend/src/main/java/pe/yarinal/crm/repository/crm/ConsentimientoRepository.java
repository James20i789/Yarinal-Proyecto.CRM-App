package pe.yarinal.crm.repository.crm;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.crm.Consentimiento;

public interface ConsentimientoRepository extends JpaRepository<Consentimiento, Long> {

    List<Consentimiento> findByContactoIdOrderByFechaDescIdDesc(Long contactoId);
}
