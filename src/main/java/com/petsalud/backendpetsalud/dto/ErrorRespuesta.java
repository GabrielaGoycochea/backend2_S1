package com.petsalud.backendpetsalud.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Modelo de respuesta de error utilizado por GlobalExceptionHandler y documentado en OpenAPI.
 * Representa las respuestas 400 y 404 del manejador global y documenta tambien los errores generados por Spring Boot
 * (por ejemplo, cuando falta un parametro obligatorio). Los campos nulos se omiten al serializar el modelo.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Cuerpo de las respuestas de error 400 y 404")
public record ErrorRespuesta(
    @Schema(description = "Codigo de estado HTTP", example = "400")
    int status,

    @Schema(description = "Nombre del error HTTP", example = "Bad Request")
    String error,

    @Schema(description = "Descripcion del problema. No aparece en los errores que genera Spring Boot por defecto",
            example = "Los parametros enviados no cumplen las validaciones")
    String message,

    @Schema(description = "Nombres de los campos o parametros rechazados. Solo aparece en errores de validacion o de formato",
            example = "[\"motivo\"]")
    List<String> campos,

    @Schema(description = "Fecha y hora del error. Solo aparece en los errores que genera Spring Boot por defecto",
            format = "date-time", example = "2026-12-04T20:29:41.346+00:00")
    String timestamp,

    @Schema(description = "Ruta de la solicitud. Solo aparece en los errores que genera Spring Boot por defecto",
            example = "/api/citas")
    String path
) {}
