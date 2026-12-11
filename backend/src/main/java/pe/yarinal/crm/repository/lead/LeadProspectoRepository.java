package pe.yarinal.crm.repository.lead;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.lead.LeadProspecto;

public interface LeadProspectoRepository
        extends JpaRepository<LeadProspecto, Long>, JpaSpecificationExecutor<LeadProspecto> {

    @EntityGraph(attributePaths = {"propietario", "equipo", "contactoConvertido", "empresaConvertida"})
    Optional<LeadProspecto> findConDetalleById(Long id);

    List<LeadProspecto> findByArchivadoFalseAndFusionadoEnIsNull();

    @Query("""
            SELECT l FROM LeadProspecto l
            WHERE l.archivado = false
              AND l.fusionadoEn IS NULL
              AND (:excluirId IS NULL OR l.id <> :excluirId)
              AND (
                (:emailNorm IS NOT NULL AND l.emailNorm = :emailNorm)
                OR (:telefonoNorm IS NOT NULL AND l.telefonoNorm = :telefonoNorm)
              )
            ORDER BY l.id ASC
            """)
    List<LeadProspecto> buscarPosiblesDuplicados(
            @Param("emailNorm") String emailNorm,
            @Param("telefonoNorm") String telefonoNorm,
            @Param("excluirId") Long excluirId
    );
}
