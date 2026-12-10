package pe.yarinal.crm.repository.admin;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.yarinal.crm.entity.admin.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    @EntityGraph(attributePaths = {"usuario", "usuario.roles", "usuario.roles.permisos"})
    Optional<RefreshToken> findConUsuarioByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE RefreshToken rt SET rt.revocado = true WHERE rt.usuario.id = :usuarioId AND rt.revocado = false")
    int revocarActivosPorUsuario(@Param("usuarioId") Long usuarioId);
}
