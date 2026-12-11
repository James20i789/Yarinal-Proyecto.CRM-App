package pe.yarinal.crm.repository.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.catalogo.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    List<Categoria> findAllByOrderByRutaAsc();

    boolean existsByNombreIgnoreCaseAndPadreId(String nombre, Long padreId);

    boolean existsByNombreIgnoreCaseAndPadreIsNull(String nombre);
}
