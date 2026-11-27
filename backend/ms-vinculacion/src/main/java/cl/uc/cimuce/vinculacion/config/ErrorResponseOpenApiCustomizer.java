package cl.uc.cimuce.vinculacion.config;

import cl.uc.cimuce.vinculacion.dto.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.stereotype.Component;

/**
 * Documenta en /v3/api-docs el error uniforme {timestamp, status, error, mensaje, campos} que produce el
 * GlobalExceptionHandler (los @RestControllerAdvice no aparecen solos en OpenAPI). Agrega el schema ErrorResponse
 * y las respuestas de error a cada operación: 400 y 500 siempre, 404 si la ruta tiene variables o la operación
 * escribe, y 409 en las escrituras. En ms-vinculacion las escrituras también documentan 503 (ms-catalogo no disponible).
 */
@Component
public class ErrorResponseOpenApiCustomizer implements OpenApiCustomizer {

    static final String SCHEMA = "ErrorResponse";

    @Override
    public void customise(io.swagger.v3.oas.models.OpenAPI openApi) {
        ResolvedSchema resuelto = ModelConverters.getInstance()
                .resolveAsResolvedSchema(new io.swagger.v3.core.converter.AnnotatedType(ErrorResponse.class));
        openApi.getComponents().addSchemas(SCHEMA, resuelto.schema);
        resuelto.referencedSchemas.forEach(openApi.getComponents()::addSchemas);

        if (openApi.getPaths() == null) {
            return;
        }
        openApi.getPaths().forEach((ruta, item) -> item.readOperationsMap().forEach((metodo, operacion) ->
                agregarErrores(ruta, metodo, operacion)));
    }

    private static void agregarErrores(String ruta, PathItem.HttpMethod metodo, Operation operacion) {
        boolean escritura = metodo != PathItem.HttpMethod.GET;
        ApiResponses respuestas = operacion.getResponses();
        agregar(respuestas, "400", "Datos o parámetros inválidos (campos trae el error de cada campo)");
        if (ruta.contains("{") || escritura) {
            agregar(respuestas, "404", "Recurso no encontrado");
        }
        if (escritura && metodo != PathItem.HttpMethod.DELETE) {
            agregar(respuestas, "409", "Conflicto con el estado actual del recurso");
        }
        if (escritura && metodo != PathItem.HttpMethod.DELETE) {
            agregar(respuestas, "503", "Servicio de catálogo no disponible");
        }
        agregar(respuestas, "500", "Error interno (sin stacktrace)");
    }

    private static void agregar(ApiResponses respuestas, String codigo, String descripcion) {
        if (respuestas.containsKey(codigo)) {
            return;
        }
        Schema<?> ref = new Schema<>().$ref("#/components/schemas/" + SCHEMA);
        respuestas.addApiResponse(codigo, new ApiResponse().description(descripcion)
                .content(new Content().addMediaType("application/json", new MediaType().schema(ref))));
    }
}
