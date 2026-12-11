package pe.yarinal.crm.repository.catalogo;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.catalogo.ProductoVariante;

public interface ProductoVarianteRepository extends JpaRepository<ProductoVariante, Long> {

    @EntityGraph(attributePaths = {"producto", "producto.categoria", "producto.impuesto"})
    Optional<ProductoVariante> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"producto"})
    List<ProductoVariante> findByProductoIdOrderByPorDefectoDescIdAsc(Long productoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductoVariante v JOIN FETCH v.producto WHERE v.id = :id")
    Optional<ProductoVariante> bloquearParaStock(@Param("id") Long id);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    boolean existsByCodigoBarrasIgnoreCase(String codigoBarras);

    boolean existsByCodigoBarrasIgnoreCaseAndIdNot(String codigoBarras, Long id);
}
