package pe.yarinal.crm.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import pe.yarinal.crm.security.JwtProperties;

class ProduccionSeguridadValidatorTest {

    private static final String JWT_SEGURO = "9fK2#vL8!pQ4$xR7^mN1&wT6*cZ3@bY5+hJ0=dF2";
    private static final String DB_PASS_SEGURA = "ProdDb#91kL!74mQ";

    @Test
    void aceptaConfiguracionDeProduccionEndurecida() {
        AppProperties app = new AppProperties(
                "Yarinal CRM App", "1.0.0", "PEN", "America/Lima", "https://crm.empresa-real.pe"
        );
        JwtProperties jwt = new JwtProperties(JWT_SEGURO, 15, 7, 5, 15, true);
        ProduccionSeguridadValidator validator = new ProduccionSeguridadValidator(
                app, jwt, DB_PASS_SEGURA, false, false
        );

        assertThatCode(validator::afterPropertiesSet).doesNotThrowAnyException();
    }

    @Test
    void rechazaSecretosDeEjemploSwaggerActivoCookieInseguraYCorsHttp() {
        AppProperties app = new AppProperties(
                "Yarinal CRM App", "1.0.0", "PEN", "America/Lima", "http://localhost:4200"
        );
        JwtProperties jwt = new JwtProperties(
                "reemplazar-por-clave-hmac-sha256-minimo-32-bytes-seguros", 15, 7, 5, 15, false
        );
        ProduccionSeguridadValidator validator = new ProduccionSeguridadValidator(
                app, jwt, "yarinal_dev_change_me_2026", true, true
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .satisfies(ex -> org.assertj.core.api.Assertions.assertThat(ex.getMessage())
                        .contains("JWT_SECRET")
                        .contains("DB_PASSWORD")
                        .contains("JWT_COOKIE_SECURE")
                        .contains("SWAGGER_ENABLED")
                        .contains("CORS_ALLOWED_ORIGINS")
                        .doesNotContain("reemplazar-por-clave")
                        .doesNotContain("yarinal_dev_change_me_2026"));
    }

    @Test
    void rechazaSecretosCortosYComodinCors() {
        AppProperties app = new AppProperties(
                "Yarinal CRM App", "1.0.0", "PEN", "America/Lima", "https://*.empresa.pe"
        );
        JwtProperties jwt = new JwtProperties("corto-menos-32-bytes", 15, 7, 5, 15, true);
        ProduccionSeguridadValidator validator = new ProduccionSeguridadValidator(
                app, jwt, "short123", false, false
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("al menos 32 bytes")
                .hasMessageContaining("al menos 12 caracteres")
                .hasMessageContaining("comodines");
    }
}
