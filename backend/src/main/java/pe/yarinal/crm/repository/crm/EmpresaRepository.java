package pe.yarinal.crm.repository.crm;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.crm.Empresa;

public interface EmpresaRepository extends JpaRepository<Empresa, Long>, JpaSpecificationExecutor<Empresa> {

    @EntityGraph(attributePaths = {"propietario", "matriz", "etiquetas"})
    Optional<Empresa> findConDetalleById(Long id);

    boolean existsByRucIgnoreCase(String ruc);

    boolean existsByRucIgnoreCaseAndIdNot(String ruc, Long id);

    List<Empresa> findByMatrizIdAndArchivadoFalseOrderByRazonSocialAsc(Long matrizId);

    @Query("""
            SELECT e FROM Empresa e
            WHERE e.archivado = false
              AND (:excluirId IS NULL OR e.id <> :excluirId)
              AND (
                (:ruc IS NOT NULL AND LOWER(e.ruc) = LOWER(:ruc))
                OR (:razon IS NOT NULL AND LOWER(e.razonSocial) LIKE LOWER(CONCAT('%', :razon, '%')))
              )
            ORDER BY e.id ASC
            """)
    List<Empresa> buscarPosiblesDuplicados(
            @Param("ruc") String ruc,
            @Param("razon") String razon,
            @Param("excluirId") Long excluirId
    );

    @Modifying(flushAutomatically = true)
    @Query(
            value = "UPDATE empresa SET matriz_id = :maestraId WHERE matriz_id = :secundariaId AND id <> :maestraId",
            nativeQuery = true
    )
    void reasignarSucursales(@Param("secundariaId") Long secundariaId, @Param("maestraId") Long maestraId);
}
