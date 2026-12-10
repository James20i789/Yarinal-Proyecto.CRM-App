package pe.yarinal.crm.repository.admin;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.admin.Rol;

public interface RolRepository extends JpaRepository<Rol, Long> {

    @EntityGraph(attributePaths = "permisos")
    List<Rol> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "permisos")
    Optional<Rol> findConPermisosById(Long id);

    Optional<Rol> findByCodigo(String codigo);

    List<Rol> findByCodigoIn(Collection<String> codigos);
}
