package pe.yarinal.crm.repository.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.catalogo.ListaPrecio;

public interface ListaPrecioRepository extends JpaRepository<ListaPrecio, Long> {

    List<ListaPrecio> findAllByOrderByPrioridadAscNombreAsc();

    boolean existsByCodigoIgnoreCase(String codigo);
}
