package pe.yarinal.crm.repository.crm;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.crm.Actividad;
import pe.yarinal.crm.entity.enums.EntidadActividad;

public interface ActividadRepository extends JpaRepository<Actividad, Long> {

    Page<Actividad> findByContactoIdOrderByFechaEventoDescIdDesc(Long contactoId, Pageable pageable);

    Page<Actividad> findByEmpresaIdOrderByFechaEventoDescIdDesc(Long empresaId, Pageable pageable);

    Page<Actividad> findByEntidadTipoAndEntidadIdOrderByFechaEventoDescIdDesc(
            EntidadActividad entidadTipo,
            Long entidadId,
            Pageable pageable
    );

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Actividad a SET a.contactoId = :maestroId WHERE a.contactoId = :secundarioId")
    void reasignarContacto(@Param("secundarioId") Long secundarioId, @Param("maestroId") Long maestroId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Actividad a SET a.empresaId = :maestraId WHERE a.empresaId = :secundariaId")
    void reasignarEmpresa(@Param("secundariaId") Long secundariaId, @Param("maestraId") Long maestraId);
}
