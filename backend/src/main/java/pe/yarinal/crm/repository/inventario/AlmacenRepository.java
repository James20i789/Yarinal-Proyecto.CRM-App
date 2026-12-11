package pe.yarinal.crm.repository.inventario;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.inventario.Almacen;

public interface AlmacenRepository extends JpaRepository<Almacen, Long> {

    List<Almacen> findAllByOrderByCodigoAsc();

    boolean existsByCodigoIgnoreCase(String codigo);
}
