package pe.yarinal.crm.repository.admin;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.admin.Impuesto;

public interface ImpuestoRepository extends JpaRepository<Impuesto, Long>, JpaSpecificationExecutor<Impuesto> {

    Optional<Impuesto> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Impuesto i SET i.porDefecto = false WHERE i.id <> :exceptoId AND i.porDefecto = true")
    void limpiarPorDefectoExcepto(@Param("exceptoId") Long exceptoId);
}
