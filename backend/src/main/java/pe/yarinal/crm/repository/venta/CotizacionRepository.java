package pe.yarinal.crm.repository.venta;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.yarinal.crm.entity.venta.Cotizacion;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {

    @EntityGraph(attributePaths = {"contacto", "empresa", "oportunidad", "listaPrecio", "propietario", "lineas", "lineas.variante"})
    Optional<Cotizacion> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"contacto", "empresa", "oportunidad", "listaPrecio", "propietario", "lineas", "lineas.variante"})
    List<Cotizacion> findAllByOrderByFechaCreacionDescIdDesc();

    int countBySerieAndNumero(String serie, Integer numero);
}
