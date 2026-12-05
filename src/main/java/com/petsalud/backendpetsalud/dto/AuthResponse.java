package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta del login con el token JWT")
public record AuthResponse(
    @Schema(description = "Token JWT. Se envia en el header Authorization como Bearer, o en el boton Authorize de Swagger UI",
            example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJjbGllbnRlQHBldHNhbHVkLmNsIn0.firma")
    String token
) {
}
