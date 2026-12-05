package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Mascota;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Datos que se aceptan al registrar o actualizar una mascota.
 * No incluye id ni propietario: el propietario sale de la URL y el servicio comprueba que
 * corresponda al usuario autenticado (evita asignacion masiva y sobrescribir mascotas ajenas).
 */
@Schema(description = "Datos para registrar o actualizar una mascota")
public record MascotaRequest(
        @NotBlank @Size(max = 50) @Pattern(regexp = Validaciones.NOMBRE, message = Validaciones.MSG_NOMBRE)
        @Schema(description = "Nombre de la mascota", example = "Luna")
        String nombre,

        @NotBlank @Size(max = 30) @Pattern(regexp = Validaciones.NOMBRE, message = Validaciones.MSG_NOMBRE)
        @Schema(description = "Especie de la mascota", example = "Canino")
        String especie,

        @Size(max = 50) @Pattern(regexp = Validaciones.NOMBRE, message = Validaciones.MSG_NOMBRE)
        @Schema(description = "Raza de la mascota", example = "Labrador")
        String raza,

        @PastOrPresent
        @Schema(description = "Fecha de nacimiento de la mascota, presente o pasada", format = "date", example = "2022-05-15")
        LocalDate fechaNacimiento,

        @Size(max = 10) @Pattern(regexp = Validaciones.NOMBRE, message = Validaciones.MSG_NOMBRE)
        @Schema(description = "Sexo de la mascota", example = "Hembra")
        String sexo
) {
    public Mascota aEntidad() {
        return Mascota.builder()
                .nombre(nombre).especie(especie).raza(raza)
                .fechaNacimiento(fechaNacimiento).sexo(sexo)
                .build();
    }
}
