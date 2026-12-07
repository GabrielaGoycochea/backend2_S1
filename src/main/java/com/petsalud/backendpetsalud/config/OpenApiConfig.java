package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import java.util.List;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion de la documentacion OpenAPI de PETSALUD.
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "API REST PETSALUD",
        version = "1.0",
        description = "API REST para la gestion de mascotas, citas veterinarias y servicios de la clinica PetSalud."
    )
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "Token JWT obtenido mediante el endpoint de autenticacion."
)
public class OpenApiConfig {

    @Bean
    public GlobalOpenApiCustomizer adaptarPatronesUnicode() {
        return openApi -> {
            var componentes = openApi.getComponents();
            if (componentes != null) {
                if (componentes.getSchemas() != null)
                    componentes.getSchemas().values().forEach(this::revisarEsquema);
                if (componentes.getParameters() != null)
                    componentes.getParameters().values().forEach(this::revisarParametro);
                if (componentes.getRequestBodies() != null)
                    componentes.getRequestBodies().values().forEach(c -> revisarContenido(c.getContent()));
                if (componentes.getResponses() != null)
                    componentes.getResponses().values().forEach(this::revisarRespuesta);
            }
            if (openApi.getPaths() != null) {
                openApi.getPaths().values().forEach(ruta -> {
                    revisarParametros(ruta.getParameters());
                    ruta.readOperations().forEach(op -> {
                        revisarParametros(op.getParameters());
                        if (op.getRequestBody() != null)
                            revisarContenido(op.getRequestBody().getContent());
                        if (op.getResponses() != null)
                            op.getResponses().values().forEach(this::revisarRespuesta);
                    });
                });
            }
        };
    }

    private void revisarParametros(List<Parameter> parametros) {
        if (parametros != null) parametros.forEach(this::revisarParametro);
    }

    private void revisarParametro(Parameter parametro) {
        revisarEsquema(parametro.getSchema());
        revisarContenido(parametro.getContent());
    }

    private void revisarRespuesta(ApiResponse respuesta) {
        revisarContenido(respuesta.getContent());
    }

    private void revisarContenido(Content contenido) {
        if (contenido != null)
            contenido.values().forEach(medio -> revisarEsquema(medio.getSchema()));
    }

    private void revisarEsquema(Schema<?> esquema) {
        if (esquema == null) return;
        String patron = esquema.getPattern();
        if (patron != null && (patron.contains("\\p{") || patron.contains("\\P{"))) {
            String descripcion = esquema.getDescription();
            String nota = "Validacion Unicode aplicada por el servidor. Patron Java: `" + patron + "`." ;
            esquema.setDescription(descripcion == null || descripcion.isBlank() ? nota : descripcion + "\n\n" + nota);
            esquema.addExtension("x-java-pattern", patron);
            esquema.setPattern(null);
        }
        if (esquema.getProperties() != null)
            esquema.getProperties().values().forEach(this::revisarEsquema);
        revisarEsquema(esquema.getItems());
        if (esquema.getAdditionalProperties() instanceof Schema<?> adicional)
            revisarEsquema(adicional);
        if (esquema.getAllOf() != null) esquema.getAllOf().forEach(this::revisarEsquema);
        if (esquema.getAnyOf() != null) esquema.getAnyOf().forEach(this::revisarEsquema);
        if (esquema.getOneOf() != null) esquema.getOneOf().forEach(this::revisarEsquema);
    }
}
