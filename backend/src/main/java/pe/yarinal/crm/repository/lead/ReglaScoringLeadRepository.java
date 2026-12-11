package pe.yarinal.crm.repository.lead;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.lead.ReglaScoringLead;

public interface ReglaScoringLeadRepository extends JpaRepository<ReglaScoringLead, Long> {

    List<ReglaScoringLead> findByActivoTrueOrderByIdAsc();

    List<ReglaScoringLead> findAllByOrderByIdAsc();

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);
}
