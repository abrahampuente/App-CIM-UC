package cl.uc.cimuce.vinculacion.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI vinculacionOpenApi() {
        return new OpenAPI().info(new Info()
                .title("CIM UC Explora - ms-vinculacion")
                .version("v1")
                .description("Solicitudes de contacto, favoritos y escaneos QR por dispositivo. "
                        + "Valida los proyectos contra ms-catalogo. Datos sintéticos (NF3)."));
    }
}
