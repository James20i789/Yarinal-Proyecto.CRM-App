package pe.yarinal.crm.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_SEGURIDAD_BEARER = "bearerAuth";

    @Bean
    public OpenAPI yarinalOpenApi(AppProperties appProperties) {
        return new OpenAPI()
                .info(new Info()
                        .title(appProperties.nombreComercial() + " · API REST")
                        .version(appProperties.version())
                        .description("API transaccional CRM + Inventario + Ventas + Cobranza para PyMEs.")
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")))
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_SEGURIDAD_BEARER, new SecurityScheme()
                                .name(ESQUEMA_SEGURIDAD_BEARER)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
