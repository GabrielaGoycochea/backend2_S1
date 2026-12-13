package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.EstadoCita;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/**
 * Representacion de una cita con informacion reducida de sus relaciones.
 */
@Relation(itemRelation = "cita", collectionRelation = "citas")
@Schema(description = "Informacion de la cita veterinaria")
public record CitaRespuesta(
        Long id,
        LocalDateTime fechaHora,
        EstadoCita estado,
        String motivo,
        @Schema(nullable = true)
        MascotaRespuesta mascota,
        @Schema(nullable = true)
        UsuarioResumen veterinario
) {
    public static CitaRespuesta desde(Cita cita) {
        if (cita == null) {
            return null;
        }
        return new CitaRespuesta(
                cita.getId(),
                cita.getFechaHora(),
                cita.getEstado(),
                cita.getMotivo(),
                MascotaRespuesta.desde(cita.getMascota()),
                UsuarioResumen.desde(cita.getVeterinario())
        );
    }
}
