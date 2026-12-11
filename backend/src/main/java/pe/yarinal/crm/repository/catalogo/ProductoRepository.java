package pe.yarinal.crm.repository.catalogo;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import pe.yarinal.crm.entity.catalogo.Producto;

public interface ProductoRepository
        extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> {

    @EntityGraph(attributePaths = {"categoria", "impuesto", "variantes"})
    Optional<Producto> findDetalleById(Long id);
}
