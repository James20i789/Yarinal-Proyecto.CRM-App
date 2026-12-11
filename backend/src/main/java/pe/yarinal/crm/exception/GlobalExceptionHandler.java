package pe.yarinal.crm.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail manejarValidacionArgumentos(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        List<Map<String, String>> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of(
                        "campo", error.getField(),
                        "mensaje", error.getDefaultMessage() != null ? error.getDefaultMessage() : "Valor invalido"
                ))
                .toList();

        ProblemDetail problem = construirProblem(
                HttpStatus.BAD_REQUEST,
                "Datos de entrada invalidos",
                "Uno o mas campos no cumplen las reglas de validacion.",
                request
        );
        problem.setProperty("errores", errores);
        return problem;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail manejarViolacionRestricciones(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        List<Map<String, String>> errores = ex.getConstraintViolations().stream()
                .map(violacion -> Map.of(
                        "campo", violacion.getPropertyPath().toString(),
                        "mensaje", violacion.getMessage()
                ))
                .toList();

        ProblemDetail problem = construirProblem(
                HttpStatus.BAD_REQUEST,
                "Parametros invalidos",
                "Los parametros enviados no cumplen las restricciones requeridas.",
                request
        );
        problem.setProperty("errores", errores);
        return problem;
    }

    @ExceptionHandler({
            SolicitudInvalidaException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ProblemDetail manejarSolicitudInvalida(Exception ex, HttpServletRequest request) {
        String detalle = ex instanceof SolicitudInvalidaException
                ? ex.getMessage()
                : "El formato de la solicitud o de sus parametros no es valido.";
        return construirProblem(HttpStatus.BAD_REQUEST, "Solicitud invalida", detalle, request);
    }

    @ExceptionHandler({AuthenticationException.class, AutenticacionException.class})
    public ProblemDetail manejarNoAutenticado(RuntimeException ex, HttpServletRequest request) {
        String detalle = ex instanceof AutenticacionException
                ? ex.getMessage()
                : "Credenciales invalidas o sesion expirada.";
        return construirProblem(
                HttpStatus.UNAUTHORIZED,
                "No autenticado",
                detalle,
                request
        );
    }

    @ExceptionHandler(CuentaBloqueadaException.class)
    public ProblemDetail manejarCuentaBloqueada(CuentaBloqueadaException ex, HttpServletRequest request) {
        ProblemDetail problem = construirProblem(
                HttpStatus.FORBIDDEN,
                "Cuenta bloqueada temporalmente",
                ex.getMessage(),
                request
        );
        if (ex.getBloqueadoHasta() != null) {
            problem.setProperty("bloqueadoHasta", ex.getBloqueadoHasta());
        }
        return problem;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail manejarAccesoDenegado(AccessDeniedException ex, HttpServletRequest request) {
        return construirProblem(
                HttpStatus.FORBIDDEN,
                "Acceso denegado",
                "No cuenta con permisos suficientes para ejecutar esta operacion.",
                request
        );
    }

    @ExceptionHandler({RecursoNoEncontradoException.class, NoResourceFoundException.class})
    public ProblemDetail manejarNoEncontrado(Exception ex, HttpServletRequest request) {
        String detalle = ex instanceof RecursoNoEncontradoException
                ? ex.getMessage()
                : "El recurso solicitado no existe.";
        return construirProblem(HttpStatus.NOT_FOUND, "Recurso no encontrado", detalle, request);
    }

    @ExceptionHandler(ConflictoNegocioException.class)
    public ProblemDetail manejarConflictoNegocio(ConflictoNegocioException ex, HttpServletRequest request) {
        return construirProblem(HttpStatus.CONFLICT, "Conflicto de estado o negocio", ex.getMessage(), request);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail manejarBloqueoOptimista(
            ObjectOptimisticLockingFailureException ex,
            HttpServletRequest request
    ) {
        return construirProblem(
                HttpStatus.CONFLICT,
                "Conflicto de concurrencia",
                "El registro fue modificado simultaneamente por otro usuario. Recargue e intente nuevamente.",
                request
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail manejarIntegridadDatos(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        SQLException sqlEx = extraerSqlException(ex);
        if (sqlEx != null && (sqlEx.getErrorCode() == 1048 || sqlEx.getErrorCode() == 1406 || sqlEx.getErrorCode() == 3819)) {
            return construirProblem(
                    HttpStatus.BAD_REQUEST,
                    "Restriccion de datos incumplida",
                    "Los valores enviados incumplen una restriccion de longitud, nulidad o dominio.",
                    request
            );
        }
        return construirProblem(
                HttpStatus.CONFLICT,
                "Conflicto de integridad de datos",
                "La operacion entra en conflicto con un registro existente o con referencias activas.",
                request
        );
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ProblemDetail manejarReglaNegocio(ReglaNegocioException ex, HttpServletRequest request) {
        return construirProblem(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Regla de negocio no cumplida",
                ex.getMessage(),
                request
        );
    }

    @ExceptionHandler(LimiteTasaExcedidoException.class)
    public ProblemDetail manejarLimiteTasa(LimiteTasaExcedidoException ex, HttpServletRequest request) {
        ProblemDetail problem = construirProblem(
                HttpStatus.TOO_MANY_REQUESTS,
                "Limite de tasa excedido",
                ex.getMessage(),
                request
        );
        problem.setProperty("reintentarEnSegundos", ex.getReintentarEnSegundos());
        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail manejarErrorInesperado(Exception ex, HttpServletRequest request) {
        log.error("Error interno no controlado en {} {}", request.getMethod(), request.getRequestURI(), ex);
        return construirProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor",
                "Ocurrio un error inesperado al procesar la solicitud.",
                request
        );
    }

    private ProblemDetail construirProblem(
            HttpStatus status,
            String titulo,
            String detalle,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detalle);
        problem.setTitle(titulo);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    private SQLException extraerSqlException(Throwable throwable) {
        Throwable actual = throwable;
        while (actual != null) {
            if (actual instanceof SQLException sqlException) {
                return sqlException;
            }
            actual = actual.getCause();
        }
        return null;
    }
}
