package pe.yarinal.crm.repository.inventario;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.inventario.Existencia;

public interface ExistenciaRepository extends JpaRepository<Existencia, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e FROM Existencia e
            WHERE e.variante.id = :varianteId
              AND e.ubicacion.id = :ubicacionId
              AND e.loteKey = :loteKey
            ORDER BY e.id ASC
            """)
    Optional<Existencia> bloquearExistencia(
            @Param("varianteId") Long varianteId,
            @Param("ubicacionId") Long ubicacionId,
            @Param("loteKey") Long loteKey
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Existencia e WHERE e.id IN :ids ORDER BY e.id ASC")
    List<Existencia> bloquearPorIdsOrdenado(@Param("ids") List<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e FROM Existencia e
            JOIN FETCH e.ubicacion u
            WHERE e.variante.id = :varianteId
              AND u.almacen.id = :almacenId
              AND e.cantFisica > e.cantReservada
            ORDER BY e.id ASC
            """)
    List<Existencia> bloquearDisponiblesEnAlmacenOrdenado(
            @Param("varianteId") Long varianteId,
            @Param("almacenId") Long almacenId
    );

    @Query("SELECT COALESCE(SUM(e.cantFisica), 0) FROM Existencia e WHERE e.variante.id = :varianteId")
    BigDecimal sumarFisicoGlobalPorVariante(@Param("varianteId") Long varianteId);

    @Query("""
            SELECT COALESCE(SUM(e.cantFisica - e.cantReservada), 0)
            FROM Existencia e
            WHERE e.variante.id = :varianteId AND e.ubicacion.almacen.id = :almacenId
            """)
    BigDecimal sumarDisponiblePorVarianteYAlmacen(
            @Param("varianteId") Long varianteId,
            @Param("almacenId") Long almacenId
    );

    @EntityGraph(attributePaths = {"variante", "variante.producto", "ubicacion", "ubicacion.almacen", "lote"})
    List<Existencia> findByVarianteIdOrderByUbicacionIdAscIdAsc(Long varianteId);

    @EntityGraph(attributePaths = {"variante", "variante.producto", "ubicacion", "ubicacion.almacen", "lote"})
    List<Existencia> findByUbicacionAlmacenIdOrderByVarianteIdAscUbicacionIdAsc(Long almacenId);

    @EntityGraph(attributePaths = {"variante", "variante.producto", "ubicacion", "ubicacion.almacen", "lote"})
    List<Existencia> findAllByOrderByVarianteIdAscUbicacionIdAsc();
}
