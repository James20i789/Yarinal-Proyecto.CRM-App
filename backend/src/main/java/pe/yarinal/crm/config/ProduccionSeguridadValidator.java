package pe.yarinal.crm.config;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import pe.yarinal.crm.security.JwtProperties;

/**
 * Validador fail-fast exclusivo del perfil {@code prod}.
 * Impide el arranque de la aplicacion si faltan secretos, persisten valores de ejemplo
 * o si las banderas criticas de produccion (HTTPS cookie, Swagger apagado, CORS HTTPS)
 * no cumplen la politica empresarial de despliegue.
 */
@Component
@Profile("prod")
public class ProduccionSeguridadValidator implements InitializingBean {

    private static final int MIN_JWT_SECRET_BYTES = 32;
    private static final int MIN_DB_PASSWORD_LENGTH = 12;

    private static final List<String> MARCADORES_INSEGUROS_JWT = List.of(
            "reemplazar",
            "change_me",
            "changeme",
            "yarinal_dev",
            "yarinaldemo",
            "default-secret",
            "minimo-32-bytes"
    );

    private static final List<String> MARCADORES_INSEGUROS_DB = List.of(
            "yarinal_dev_change_me",
            "yarinal_root_change_me",
            "change_me",
            "changeme",
            "password",
            "12345678"
    );

    private final AppProperties appProperties;
    private final JwtProperties jwtProperties;
    private final String dbPassword;
    private final boolean swaggerUiEnabled;
    private final boolean apiDocsEnabled;

    public ProduccionSeguridadValidator(
            AppProperties appProperties,
            JwtProperties jwtProperties,
            @Value("${spring.datasource.password:}") String dbPassword,
            @Value("${springdoc.swagger-ui.enabled:false}") boolean swaggerUiEnabled,
            @Value("${springdoc.api-docs.enabled:false}") boolean apiDocsEnabled
    ) {
        this.appProperties = appProperties;
        this.jwtProperties = jwtProperties;
        this.dbPassword = dbPassword;
        this.swaggerUiEnabled = swaggerUiEnabled;
        this.apiDocsEnabled = apiDocsEnabled;
    }

    @Override
    public void afterPropertiesSet() {
        List<String> incumplimientos = new ArrayList<>();

        validarJwtSecret(incumplimientos);
        validarDbPassword(incumplimientos);

        if (!jwtProperties.cookieSecure()) {
            incumplimientos.add("JWT_COOKIE_SECURE debe ser true en produccion.");
        }
        if (swaggerUiEnabled || apiDocsEnabled) {
            incumplimientos.add("SWAGGER_ENABLED (swagger-ui y api-docs) debe ser false en produccion.");
        }

        validarCorsOrigins(incumplimientos);

        if (!incumplimientos.isEmpty()) {
            throw new IllegalStateException(
                    "Configuracion insegura para perfil 'prod' (arranque abortado): "
                            + String.join(" | ", incumplimientos)
            );
        }
    }

    private void validarJwtSecret(List<String> incumplimientos) {
        String secret = jwtProperties.secret();
        if (secret == null || secret.isBlank()) {
            incumplimientos.add("JWT_SECRET es obligatorio en produccion.");
            return;
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
            incumplimientos.add("JWT_SECRET debe tener al menos " + MIN_JWT_SECRET_BYTES + " bytes en UTF-8.");
        }
        String lower = secret.toLowerCase(Locale.ROOT);
        for (String marcador : MARCADORES_INSEGUROS_JWT) {
            if (lower.contains(marcador)) {
                incumplimientos.add("JWT_SECRET contiene un valor de ejemplo o respaldo no permitido en produccion.");
                break;
            }
        }
    }

    private void validarDbPassword(List<String> incumplimientos) {
        if (dbPassword == null || dbPassword.isBlank()) {
            incumplimientos.add("DB_PASSWORD es obligatorio en produccion.");
            return;
        }
        if (dbPassword.length() < MIN_DB_PASSWORD_LENGTH) {
            incumplimientos.add("DB_PASSWORD debe tener al menos " + MIN_DB_PASSWORD_LENGTH + " caracteres en produccion.");
        }
        String lower = dbPassword.toLowerCase(Locale.ROOT);
        for (String marcador : MARCADORES_INSEGUROS_DB) {
            if (lower.contains(marcador)) {
                incumplimientos.add("DB_PASSWORD utiliza una contrasena de desarrollo o ejemplo no permitida en produccion.");
                break;
            }
        }
    }

    private void validarCorsOrigins(List<String> incumplimientos) {
        List<String> origenes = appProperties.origenesPermitidos();
        if (origenes.isEmpty()) {
            incumplimientos.add("CORS_ALLOWED_ORIGINS es obligatorio en produccion.");
            return;
        }
        for (String origen : origenes) {
            String lower = origen.toLowerCase(Locale.ROOT);
            if ("*".equals(origen) || lower.contains("*")) {
                incumplimientos.add("CORS_ALLOWED_ORIGINS no puede contener comodines (*) en produccion.");
                break;
            }
            if (!lower.startsWith("https://")) {
                incumplimientos.add("CORS_ALLOWED_ORIGINS debe usar exclusivamente HTTPS en produccion.");
                break;
            }
            if (lower.contains("localhost") || lower.contains("127.0.0.1")) {
                incumplimientos.add("CORS_ALLOWED_ORIGINS no puede apuntar a localhost/127.0.0.1 en produccion.");
                break;
            }
        }
    }
}
