package pe.yarinal.crm.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationEntryPoint entryPointNoAutenticado,
            AccessDeniedHandler manejadorAccesoDenegado
    ) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPointNoAutenticado)
                        .accessDeniedHandler(manejadorAccesoDenegado))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/health",
                                "/actuator/health",
                                "/actuator/info",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    public AuthenticationEntryPoint entryPointNoAutenticado(ObjectMapper objectMapper) {
        return (request, response, authException) -> escribirProblemDetail(
                objectMapper,
                response,
                HttpStatus.UNAUTHORIZED,
                "No autenticado",
                "Se requiere autenticacion valida para acceder a este recurso.",
                request.getRequestURI()
        );
    }

    @Bean
    public AccessDeniedHandler manejadorAccesoDenegado(ObjectMapper objectMapper) {
        return (request, response, accessDeniedException) -> escribirProblemDetail(
                objectMapper,
                response,
                HttpStatus.FORBIDDEN,
                "Acceso denegado",
                "No cuenta con permisos suficientes para ejecutar esta operacion.",
                request.getRequestURI()
        );
    }

    private void escribirProblemDetail(
            ObjectMapper objectMapper,
            HttpServletResponse response,
            HttpStatus status,
            String titulo,
            String detalle,
            String ruta
    ) throws java.io.IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detalle);
        problem.setTitle(titulo);
        problem.setInstance(URI.create(ruta));
        problem.setProperty("timestamp", Instant.now());

        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), problem);
    }
}
