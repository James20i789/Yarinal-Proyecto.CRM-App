package pe.yarinal.crm.repository.crm;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.crm.Contacto;
import pe.yarinal.crm.entity.enums.TipoDocumentoIdentidad;

public interface ContactoRepository extends JpaRepository<Contacto, Long>, JpaSpecificationExecutor<Contacto> {

    @EntityGraph(attributePaths = {"propietario", "etiquetas", "empresas", "empresas.empresa"})
    Optional<Contacto> findConDetalleById(Long id);

    boolean existsByTipoDocAndNumDocIgnoreCase(TipoDocumentoIdentidad tipoDoc, String numDoc);

    boolean existsByTipoDocAndNumDocIgnoreCaseAndIdNot(
            TipoDocumentoIdentidad tipoDoc,
            String numDoc,
            Long id
    );

    List<Contacto> findByAnonimizadoFalseAndFusionadoEnIsNull();

    @Query("""
            SELECT DISTINCT c FROM Contacto c
            LEFT JOIN c.emails em
            LEFT JOIN c.telefonos tel
            WHERE c.anonimizado = false
              AND c.fusionadoEn IS NULL
              AND (:excluirId IS NULL OR c.id <> :excluirId)
              AND (
                (:tieneEmails = true AND em.emailNorm IN :emailsNorm)
                OR (:tieneTelefonos = true AND tel.telefonoNorm IN :telefonosNorm)
                OR (:tipoDoc IS NOT NULL AND :numDoc IS NOT NULL
                    AND c.tipoDoc = :tipoDoc AND LOWER(c.numDoc) = LOWER(:numDoc))
              )
            ORDER BY c.id ASC
            """)
    List<Contacto> buscarPosiblesDuplicados(
            @Param("tieneEmails") boolean tieneEmails,
            @Param("emailsNorm") Collection<String> emailsNorm,
            @Param("tieneTelefonos") boolean tieneTelefonos,
            @Param("telefonosNorm") Collection<String> telefonosNorm,
            @Param("tipoDoc") TipoDocumentoIdentidad tipoDoc,
            @Param("numDoc") String numDoc,
            @Param("excluirId") Long excluirId
    );
}
