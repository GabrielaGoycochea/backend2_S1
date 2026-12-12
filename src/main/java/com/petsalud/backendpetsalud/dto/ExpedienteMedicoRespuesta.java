package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/**
 * Representacion del registro clinico sin datos personales innecesarios.
 */
@Schema(description = "Informacion del registro medico veterinario")
@Relation(itemRelation = "expediente", collectionRelation = "expedientes")
public record ExpedienteMedicoRespuesta(
        Long id,
        LocalDateTime fecha,
        String descripcion,
        String diagnostico,
        String tratamiento,
        @Schema(nullable = true)
        MascotaRespuesta mascota,
        @Schema(nullable = true)
        UsuarioResumen veterinario
) {
    public static ExpedienteMedicoRespuesta desde(ExpedienteMedico expediente) {
        if (expediente == null) {
            return null;
        }
        return new ExpedienteMedicoRespuesta(
                expediente.getId(),
                expediente.getFecha(),
                expediente.getDescripcion(),
                expediente.getDiagnostico(),
                expediente.getTratamiento(),
                MascotaRespuesta.desde(expediente.getMascota()),
                UsuarioResumen.desde(expediente.getVeterinario())
        );
    }
}
