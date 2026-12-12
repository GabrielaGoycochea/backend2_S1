package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representacion reducida de un usuario relacionado con otro recurso.
 * Evita exponer credenciales y datos de contacto innecesarios.
 */
@Schema(description = "Informacion resumida del usuario")
public record UsuarioResumen(
        Long id,
        String nombre,
        @Schema(nullable = true)
        String apellido
) {
    public static UsuarioResumen desde(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        return new UsuarioResumen(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getApellido()
        );
    }
}
