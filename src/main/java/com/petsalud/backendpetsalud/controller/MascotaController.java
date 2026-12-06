package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ErrorAccesoDenegado;
import com.petsalud.backendpetsalud.dto.ErrorRespuesta;
import com.petsalud.backendpetsalud.dto.MascotaRequest;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import com.petsalud.backendpetsalud.service.MascotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Gestion de mascotas y sus propietarios")
@SecurityRequirement(name = "bearerAuth")
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @PostMapping("/propietario/{propietarioId}")
    @Operation(summary = "Registrar mascota", description = "Registra una mascota. Permite el acceso al administrador, veterinario o propietario.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Mascota registrada correctamente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Mascota.class))),
        @ApiResponse(responseCode = "400", description = "Datos invalidos o propietario no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Los datos enviados no cumplen las validaciones\",\"campos\":[\"nombre\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Propietario no encontrado\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para registrar mascotas de este propietario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Mascota> registrarMascota(@Parameter(description = "Identificador del propietario", example = "1") @PathVariable Long propietarioId,
                                                    @Valid @RequestBody MascotaRequest datos) {
        Mascota nuevaMascota = mascotaService.registrarMascota(datos.aEntidad(), propietarioId);
        return ResponseEntity.ok(nuevaMascota);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{id}")
    @Operation(summary = "Consultar mascota por ID", description = "Consulta una mascota. Permite el acceso al administrador, veterinario o propietario.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Mascota encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Mascota.class))),
        @ApiResponse(responseCode = "400", description = "Identificador invalido o mascota sin propietario registrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"id\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"La mascota no tiene un propietario registrado\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para consultar esta mascota", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content)
    })
    public ResponseEntity<Mascota> obtenerMascotaPorId(@Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long id) {
        return mascotaService.obtenerMascotaPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @PutMapping("/{id}")
    @Operation(summary = "Actualizar mascota", description = "Actualiza los datos de una mascota. Solo el administrador o su propietario pueden modificarla.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Mascota actualizada correctamente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Mascota.class))),
        @ApiResponse(responseCode = "400", description = "Datos invalidos o mascota no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Los datos enviados no cumplen las validaciones\",\"campos\":[\"nombre\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Mascota no encontrada\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para actualizar esta mascota", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Mascota> actualizarMascota(@Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long id, @Valid @RequestBody MascotaRequest datos) {
        Mascota mascotaActualizada = mascotaService.actualizarMascota(id, datos.aEntidad());
        return ResponseEntity.ok(mascotaActualizada);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar mascota", description = "Elimina una mascota. Solo el administrador o su propietario pueden eliminarla.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Mascota eliminada correctamente", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador invalido o mascota no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"id\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Mascota no encontrada\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para eliminar esta mascota", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Void> eliminarMascota(@Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/propietario/{propietarioId}")
    @Operation(summary = "Listar mascotas por propietario", description = "Lista las mascotas de un propietario. Permite el acceso al administrador, veterinario o propietario. Devuelve una lista vacia cuando no existen mascotas asociadas.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de mascotas obtenido correctamente", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Mascota.class)))),
        @ApiResponse(responseCode = "400", description = "Identificador del propietario con formato invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"propietarioId\"]}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para consultar las mascotas de este propietario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<List<Mascota>> listarMascotasPorPropietario(@Parameter(description = "Identificador del propietario", example = "1") @PathVariable Long propietarioId) {
        List<Mascota> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId);
        return ResponseEntity.ok(mascotas);
    }
}
