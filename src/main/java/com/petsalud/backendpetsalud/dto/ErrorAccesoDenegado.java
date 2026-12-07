package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Modelo documental OpenAPI de la respuesta HTTP 403 generada por el backend.
 * No modifica el comportamiento del manejador de seguridad.
 */
@Schema(description = "Respuesta de acceso denegado")
public record ErrorAccesoDenegado(
    @Schema(description = "Fecha y hora del error", format = "date-time", example = "2026-12-04T14:29:37.649+00:00")
    String timestamp,

    @Schema(description = "Codigo de estado HTTP", example = "403")
    int status,

    @Schema(description = "Nombre del error HTTP", example = "Forbidden")
    String error,

    @Schema(description = "Ruta de la solicitud rechazada")
    String path
) {}
