package pe.yarinal.crm.repository.admin;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.admin.ParametroSistema;

public interface ParametroSistemaRepository extends JpaRepository<ParametroSistema, Long> {

    Optional<ParametroSistema> findByClave(String clave);
}
