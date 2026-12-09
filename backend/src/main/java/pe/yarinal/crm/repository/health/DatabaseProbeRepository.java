package pe.yarinal.crm.repository.health;

import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DatabaseProbeRepository {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseProbeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String verificarConexionReal() {
        Integer resultado = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        if (!Objects.equals(1, resultado)) {
            throw new IllegalStateException("La consulta de verificacion SELECT 1 no devolvio 1.");
        }
        String versionMotor = jdbcTemplate.queryForObject("SELECT VERSION()", String.class);
        return "MySQL " + (versionMotor != null ? versionMotor : "desconocido");
    }
}
