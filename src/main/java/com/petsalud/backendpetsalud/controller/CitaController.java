package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ErrorAccesoDenegado;
import com.petsalud.backendpetsalud.dto.ErrorRespuesta;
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
import com.petsalud.backendpetsalud.dto.Validaciones;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import com.petsalud.backendpetsalud.service.CitaService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Gestion de citas veterinarias")
@SecurityRequirement(name = "bearerAuth")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @PostMapping
    @Operation(summary = "Agendar cita", description = "Agenda una cita para una mascota. Permite el acceso al administrador o propietario de la mascota. Verifica el rol del veterinario y la disponibilidad del horario.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cita agendada correctamente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Cita.class))),
        @ApiResponse(responseCode = "400", description = "Parametros invalidos o ausentes, mascota o veterinario no encontrado, veterinario invalido u horario ocupado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"mascotaId\"]}"), @ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Los parametros enviados no cumplen las validaciones\",\"campos\":[\"motivo\"]}"), @ExampleObject(name = "Formato de fecha", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Fecha con formato invalido (use AAAA-MM-DDTHH:MM:SS)\",\"campos\":[\"fecha\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"El veterinario ya tiene una cita agendada en ese horario\"}"), @ExampleObject(name = "Parametro obligatorio ausente", value = "{\"timestamp\":\"2026-12-04T20:29:41.346+00:00\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/api/citas\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para agendar citas de esta mascota", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Cita> agendarCita(
            @Parameter(description = "Identificador de la mascota", example = "2") @RequestParam Long mascotaId,
            @Parameter(description = "Identificador del veterinario asignado", example = "2") @RequestParam Long veterinarioId,
            @Parameter(description = "Fecha y hora local de la cita en formato ISO 8601 (AAAA-MM-DDTHH:MM:SS)", example = "2026-12-10T10:30:00") @RequestParam String fechaHora, // Formato ISO 8601
            @Parameter(description = "Motivo de la cita. Obligatorio, maximo 255 caracteres y sin los caracteres menor que ni mayor que", example = "Control veterinario") @RequestParam @NotBlank @Size(max = 255)
            @Pattern(regexp = Validaciones.TEXTO_SEGURO, message = Validaciones.MSG_TEXTO_SEGURO) String motivo) {
        LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
        Cita nuevaCita = citaService.agendarCita(mascotaId, veterinarioId, fechaHoraParsed, motivo);
        return ResponseEntity.ok(nuevaCita);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{id}")
    @Operation(summary = "Consultar cita por ID", description = "Consulta una cita. Permite el acceso al administrador, cliente propietario de la mascota o veterinario asignado.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cita encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Cita.class))),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"id\"]}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para consultar esta cita", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content)
    })
    public ResponseEntity<Cita> obtenerCitaPorId(@Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id) {
        return citaService.obtenerCitaPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PreAuthorize(ReglasAcceso.PERSONAL)
    @PutMapping("/{id}/estado")
    @Operation(summary = "Actualizar estado de cita", description = "Actualiza el estado de una cita. Solo el administrador o veterinario asignado pueden modificarla. Al reactivar una cita se verifica la disponibilidad del horario.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estado actualizado correctamente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Cita.class))),
        @ApiResponse(responseCode = "400", description = "Identificador o estado invalido, parametro ausente, cita inexistente, veterinario no asignado o no encontrado, u horario ocupado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"id\"]}"), @ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Los parametros enviados no cumplen las validaciones\",\"campos\":[\"estado\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Estado de cita invalido: Pendiente\"}"), @ExampleObject(name = "Parametro obligatorio ausente", value = "{\"timestamp\":\"2026-12-04T20:29:41.346+00:00\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/api/citas/1/estado\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para modificar esta cita", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Cita> actualizarEstadoCita(@Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id,
            @Parameter(description = "Nuevo estado de la cita. No distingue mayusculas de minusculas", example = "Completada", schema = @Schema(type = "string", allowableValues = {"Agendada", "Cancelada", "Completada"})) @RequestParam @Pattern(regexp = Validaciones.ESTADO, message = Validaciones.MSG_ESTADO) String estado) {
        Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
        return ResponseEntity.ok(citaActualizada);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @DeleteMapping("/{id}")
    @Operation(summary = "Cancelar cita", description = "Cancela una cita cambiando su estado a Cancelada, sin eliminar el registro. Permite el acceso al administrador o propietario de la mascota.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Cita cancelada correctamente", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador invalido, cita inexistente o mascota sin asociacion valida", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"id\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Cita no encontrada\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para cancelar esta cita", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Void> cancelarCita(@Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id) {
        citaService.cancelarCita(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/mascota/{mascotaId}")
    @Operation(summary = "Listar citas por mascota", description = "Lista las citas de una mascota. El administrador y el cliente propietario pueden consultar todas sus citas; el veterinario solo las que tiene asignadas.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de citas obtenido correctamente", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Cita.class)))),
        @ApiResponse(responseCode = "400", description = "Identificador invalido, mascota inexistente o sin propietario registrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"mascotaId\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Mascota no encontrada\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para consultar estas citas", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<List<Cita>> listarCitasPorMascota(@Parameter(description = "Identificador de la mascota", example = "2") @PathVariable Long mascotaId) {
        List<Cita> citas = citaService.listarCitasPorMascota(mascotaId);
        return ResponseEntity.ok(citas);
    }

    @PreAuthorize(ReglasAcceso.PERSONAL)
    @GetMapping("/veterinario/{veterinarioId}")
    @Operation(summary = "Listar citas por veterinario", description = "Lista las citas de un veterinario. Permite el acceso al administrador o al propio veterinario. Devuelve una lista vacia cuando no existen citas asociadas.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de citas obtenido correctamente", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Cita.class)))),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"veterinarioId\"]}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para consultar las citas de este veterinario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<List<Cita>> listarCitasPorVeterinario(@Parameter(description = "Identificador del veterinario", example = "2") @PathVariable Long veterinarioId) {
        List<Cita> citas = citaService.listarCitasPorVeterinario(veterinarioId);
        return ResponseEntity.ok(citas);
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @GetMapping("/entre-fechas")
    @Operation(summary = "Listar citas entre fechas", description = "Consulta las citas comprendidas en un intervalo de fechas y horas. Solo permite el acceso al administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de citas obtenido correctamente", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Cita.class)))),
        @ApiResponse(responseCode = "400", description = "Fecha con formato invalido o parametro obligatorio ausente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de fecha", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Fecha con formato invalido (use AAAA-MM-DDTHH:MM:SS)\",\"campos\":[\"fecha\"]}"), @ExampleObject(name = "Parametro obligatorio ausente", value = "{\"timestamp\":\"2026-12-04T20:29:41.346+00:00\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/api/citas/entre-fechas\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solo el administrador puede consultar todas las citas por fecha", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<List<Cita>> listarCitasEntreFechas(
            @Parameter(description = "Fecha y hora local de inicio del intervalo en formato ISO 8601", example = "2026-12-01T00:00:00") @RequestParam String inicio,
            @Parameter(description = "Fecha y hora local de termino del intervalo en formato ISO 8601", example = "2026-12-31T23:59:59") @RequestParam String fin) {
        LocalDateTime inicioParsed = LocalDateTime.parse(inicio);
        LocalDateTime finParsed = LocalDateTime.parse(fin);
        List<Cita> citas = citaService.listarCitasEntreFechas(inicioParsed, finParsed);
        return ResponseEntity.ok(citas);
    }
}
