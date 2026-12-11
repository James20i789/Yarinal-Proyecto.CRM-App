package pe.yarinal.crm.repository.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.catalogo.ListaPrecioItem;

public interface ListaPrecioItemRepository extends JpaRepository<ListaPrecioItem, Long> {

    @EntityGraph(attributePaths = {"listaPrecio", "variante"})
    List<ListaPrecioItem> findByListaPrecioIdOrderByVarianteIdAscCantidadMinimaAsc(Long listaPrecioId);

    @EntityGraph(attributePaths = {"listaPrecio"})
    List<ListaPrecioItem> findByListaPrecioIdAndVarianteIdOrderByCantidadMinimaDesc(
            Long listaPrecioId,
            Long varianteId
    );
}
