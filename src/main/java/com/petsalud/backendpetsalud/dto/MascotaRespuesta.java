package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Mascota;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDate;

/**
 * Representacion de una mascota sin exponer la entidad Usuario completa.
 */
@Schema(description = "Informacion de la mascota y su propietario")
@Relation(itemRelation = "mascota", collectionRelation = "mascotas")
public record MascotaRespuesta(
        Long id,
        String nombre,
        String especie,
        @Schema(nullable = true)
        String raza,
        @Schema(nullable = true)
        LocalDate fechaNacimiento,
        @Schema(nullable = true)
        String sexo,
        @Schema(nullable = true)
        UsuarioResumen propietario
) {
    public static MascotaRespuesta desde(Mascota mascota) {
        if (mascota == null) {
            return null;
        }
        return new MascotaRespuesta(
                mascota.getId(),
                mascota.getNombre(),
                mascota.getEspecie(),
                mascota.getRaza(),
                mascota.getFechaNacimiento(),
                mascota.getSexo(),
                UsuarioResumen.desde(mascota.getPropietario())
        );
    }
}
