package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Notificacion;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Representacion de una notificacion sin datos personales innecesarios.
 */
@Schema(description = "Informacion de la notificacion del usuario")
public record NotificacionRespuesta(
        Long id,
        String mensaje,
        String tipo,
        LocalDateTime fecha,
        Boolean leida,
        @Schema(nullable = true)
        UsuarioResumen usuario
) {
    public static NotificacionRespuesta desde(Notificacion notificacion) {
        if (notificacion == null) {
            return null;
        }
        return new NotificacionRespuesta(
                notificacion.getId(),
                notificacion.getMensaje(),
                notificacion.getTipo(),
                notificacion.getFecha(),
                notificacion.getLeida(),
                UsuarioResumen.desde(notificacion.getUsuario())
        );
    }
}
