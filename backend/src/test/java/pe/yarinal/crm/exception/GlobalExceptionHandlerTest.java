package pe.yarinal.crm.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void debeTraducirClaveDuplicadaA409SinFiltrarSql() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/usuarios");
        SQLException sqlEx = new SQLException(
                "Duplicate entry 'admin@yarinal.pe' for key 'usuario.uk_usuario_email' INSERT INTO usuario...",
                "23000",
                1062
        );
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Violacion SQL interna", sqlEx);

        ProblemDetail problem = handler.manejarIntegridadDatos(ex, request);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getDetail()).doesNotContain("INSERT INTO");
        assertThat(problem.getDetail()).doesNotContain("uk_usuario_email");
    }

    @Test
    void debeTraducirCheckConstraintA400SinFiltrarSql() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/impuestos");
        SQLException sqlEx = new SQLException("Check constraint 'ck_impuesto_tasa' is violated.", "HY000", 3819);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Check violation", sqlEx);

        ProblemDetail problem = handler.manejarIntegridadDatos(ex, request);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).doesNotContain("ck_impuesto_tasa");
    }

    @Test
    void debeMapearExcepcionesDeDominioACodigosRfc9457() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/pedidos/99");

        ProblemDetail noEncontrado = handler.manejarNoEncontrado(
                new RecursoNoEncontradoException("Pedido no encontrado"),
                request
        );
        ProblemDetail reglaNegocio = handler.manejarReglaNegocio(
                new ReglaNegocioException("Stock insuficiente"),
                request
        );

        assertThat(noEncontrado.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(reglaNegocio.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY.value());
    }
}
