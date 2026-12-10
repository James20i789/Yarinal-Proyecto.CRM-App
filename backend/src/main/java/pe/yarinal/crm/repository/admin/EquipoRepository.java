package pe.yarinal.crm.repository.admin;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import pe.yarinal.crm.entity.admin.Equipo;

public interface EquipoRepository extends JpaRepository<Equipo, Long>, JpaSpecificationExecutor<Equipo> {

    @EntityGraph(attributePaths = {"ultimoAsignado", "miembros", "miembros.usuario"})
    Optional<Equipo> findConDetalleById(Long id);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
