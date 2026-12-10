package pe.yarinal.crm.repository.admin;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.admin.ConfiguracionEmpresa;

public interface ConfiguracionEmpresaRepository extends JpaRepository<ConfiguracionEmpresa, Long> {

    @EntityGraph(attributePaths = "impuestoDefecto")
    Optional<ConfiguracionEmpresa> findConImpuestoById(Long id);
}
