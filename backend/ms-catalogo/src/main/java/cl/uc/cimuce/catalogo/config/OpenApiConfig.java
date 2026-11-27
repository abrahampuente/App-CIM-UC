package cl.uc.cimuce.catalogo.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI catalogoOpenApi() {
        return new OpenAPI().info(new Info()
                .title("CIM UC Explora - ms-catalogo")
                .version("v1")
                .description("Catálogo de proyectos, capacidades I+D, publicaciones, integrantes y novedades. "
                        + "Todos los datos son sintéticos (NF3)."));
    }
}
