package pe.yarinal.crm.repository.admin;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.admin.Permiso;

public interface PermisoRepository extends JpaRepository<Permiso, Long> {

    List<Permiso> findAllByOrderByModuloAscAccionAsc();

    List<Permiso> findByCodigoIn(Collection<String> codigos);
}
