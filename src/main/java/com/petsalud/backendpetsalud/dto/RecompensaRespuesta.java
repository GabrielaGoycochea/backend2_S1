package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Recompensa;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/**
 * Representacion de una recompensa con informacion reducida del usuario.
 */
@Schema(description = "Informacion de la recompensa del usuario")
@Relation(itemRelation = "recompensa", collectionRelation = "recompensas")
public record RecompensaRespuesta(
        Long id,
        Integer puntos,
        @Schema(nullable = true)
        String descripcion,
        LocalDateTime fecha,
        @Schema(nullable = true)
        UsuarioResumen usuario
) {
    public static RecompensaRespuesta desde(Recompensa recompensa) {
        if (recompensa == null) {
            return null;
        }
        return new RecompensaRespuesta(
                recompensa.getId(),
                recompensa.getPuntos(),
                recompensa.getDescripcion(),
                recompensa.getFecha(),
                UsuarioResumen.desde(recompensa.getUsuario())
        );
    }
}
