package pe.yarinal.crm.repository.admin;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.admin.SerieDocumento;
import pe.yarinal.crm.entity.enums.TipoDocumentoSerie;

public interface SerieDocumentoRepository
        extends JpaRepository<SerieDocumento, Long>, JpaSpecificationExecutor<SerieDocumento> {

    boolean existsByTipoDocumentoAndSerieIgnoreCase(TipoDocumentoSerie tipoDocumento, String serie);

    boolean existsByTipoDocumentoAndSerieIgnoreCaseAndIdNot(
            TipoDocumentoSerie tipoDocumento,
            String serie,
            Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SerieDocumento s WHERE s.tipoDocumento = :tipo AND s.serie = :serie AND s.activo = true")
    Optional<SerieDocumento> bloquearSerieActiva(
            @Param("tipo") TipoDocumentoSerie tipo,
            @Param("serie") String serie
    );
}
