package pe.yarinal.crm.repository.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.catalogo.ProductoKitComponente;

public interface ProductoKitComponenteRepository extends JpaRepository<ProductoKitComponente, Long> {

    @EntityGraph(attributePaths = {"componenteVariante", "componenteVariante.producto"})
    List<ProductoKitComponente> findByKitProductoIdOrderByIdAsc(Long kitProductoId);

    void deleteByKitProductoId(Long kitProductoId);
}
