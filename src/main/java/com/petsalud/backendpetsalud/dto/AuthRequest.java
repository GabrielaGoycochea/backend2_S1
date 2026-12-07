package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Credenciales del login: el usuario se identifica con su email. */
@Schema(description = "Credenciales del login")
public record AuthRequest(
    @Schema(description = "Email del usuario registrado", example = "cliente@petsalud.cl")
    String email,

    @Schema(description = "Contrasena del usuario", example = "su-contrasena", format = "password")
    String password
) {
}
