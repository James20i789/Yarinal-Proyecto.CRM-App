package pe.yarinal.crm.repository.crm;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.crm.VistaGuardada;
import pe.yarinal.crm.entity.enums.EntidadPersonalizable;

public interface VistaGuardadaRepository extends JpaRepository<VistaGuardada, Long> {

    @EntityGraph(attributePaths = "usuario")
    @Query("""
            SELECT v FROM VistaGuardada v
            WHERE v.entidad = :entidad
              AND (v.usuario.id = :usuarioId OR v.compartida = true)
            ORDER BY v.compartida DESC, v.nombre ASC
            """)
    List<VistaGuardada> listarAccesiblesPorEntidad(
            @Param("entidad") EntidadPersonalizable entidad,
            @Param("usuarioId") Long usuarioId
    );

    @EntityGraph(attributePaths = "usuario")
    Optional<VistaGuardada> findConUsuarioById(Long id);

    boolean existsByUsuarioIdAndEntidadAndNombreIgnoreCase(
            Long usuarioId,
            EntidadPersonalizable entidad,
            String nombre
    );

    boolean existsByUsuarioIdAndEntidadAndNombreIgnoreCaseAndIdNot(
            Long usuarioId,
            EntidadPersonalizable entidad,
            String nombre,
            Long id
    );
}
