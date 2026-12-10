package pe.yarinal.crm.repository.crm;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.crm.ContactoEmpresa;
import pe.yarinal.crm.entity.crm.ContactoEmpresaId;

public interface ContactoEmpresaRepository extends JpaRepository<ContactoEmpresa, ContactoEmpresaId> {

    @EntityGraph(attributePaths = {"contacto"})
    List<ContactoEmpresa> findConContactoByEmpresaIdOrderByPrincipalDescFechaVinculoAsc(Long empresaId);
}
