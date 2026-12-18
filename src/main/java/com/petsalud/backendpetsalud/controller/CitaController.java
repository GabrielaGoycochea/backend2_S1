package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.dto.ErrorAccesoDenegado;
import com.petsalud.backendpetsalud.dto.ErrorRespuesta;
import com.petsalud.backendpetsalud.dto.CitaRespuesta;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.petsalud.backendpetsalud.dto.Validaciones;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.EstadoCita;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.security.AutorizacionService;
import com.petsalud.backendpetsalud.security.PermisosCita;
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
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Gestion de citas veterinarias")
@SecurityRequirement(name = "bearerAuth")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Autowired
    private AutorizacionService autorizacionService;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @PostMapping
    @Operation(summary = "Agendar cita", description = "Agenda una cita para una mascota. Permite el acceso al administrador o propietario de la mascota. Verifica el rol del veterinario y la disponibilidad del horario.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cita agendada correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Parametros invalidos o ausentes, veterinario invalido u horario ocupado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"mascotaId\"]}"), @ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Los parametros enviados no cumplen las validaciones\",\"campos\":[\"motivo\"]}"), @ExampleObject(name = "Formato de fecha", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Fecha con formato invalido (use AAAA-MM-DDTHH:MM:SS)\",\"campos\":[\"fecha\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"El veterinario ya tiene una cita agendada en ese horario\"}"), @ExampleObject(name = "Parametro obligatorio ausente", value = "{\"timestamp\":\"2026-12-04T20:29:41.346+00:00\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/api/citas\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para agendar citas de esta mascota", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Mascota o veterinario no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<CitaRespuesta>> agendarCita(
            @Parameter(description = "Identificador de la mascota", example = "2") @RequestParam Long mascotaId,
            @Parameter(description = "Identificador del veterinario asignado", example = "2") @RequestParam Long veterinarioId,
            @Parameter(description = "Fecha y hora local de la cita en formato ISO 8601 (AAAA-MM-DDTHH:MM:SS)", example = "2026-12-10T10:30:00") @RequestParam String fechaHora, // Formato ISO 8601
            @Parameter(description = "Motivo de la cita. Obligatorio, maximo 255 caracteres y sin los caracteres menor que ni mayor que", example = "Control veterinario") @RequestParam @NotBlank @Size(max = 255)
            @Pattern(regexp = Validaciones.TEXTO_SEGURO, message = Validaciones.MSG_TEXTO_SEGURO) String motivo) {
        LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
        Cita nuevaCita = citaService.agendarCita(mascotaId, veterinarioId, fechaHoraParsed, motivo);
        return ResponseEntity.ok(representarCita(nuevaCita, autorizacionService.obtenerUsuarioAutenticado()));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{id}")
    @Operation(summary = "Consultar cita por ID", description = "Consulta una cita. Permite el acceso al administrador, cliente propietario de la mascota o veterinario asignado.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cita encontrada", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"id\"]}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para consultar esta cita", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<CitaRespuesta>> obtenerCitaPorId(@Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id) {
        return citaService.obtenerCitaPorId(id)
                .map(cita -> representarCita(cita, autorizacionService.obtenerUsuarioAutenticado()))
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));
    }

    @PreAuthorize(ReglasAcceso.PERSONAL)
    @PutMapping("/{id}/estado")
    @Operation(summary = "Actualizar estado de cita", description = "Actualiza el estado de una cita. Solo el administrador o veterinario asignado pueden modificarla. Al reactivar una cita se verifica la disponibilidad del horario. Una cita completada solo puede conservar su estado.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estado actualizado correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Identificador o estado invalido, parametro ausente, veterinario no asignado, horario ocupado o transicion desde Completada no permitida", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"id\"]}"), @ExampleObject(name = "Validacion", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Los parametros enviados no cumplen las validaciones\",\"campos\":[\"estado\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Estado de cita invalido: Pendiente\"}"), @ExampleObject(name = "Transicion no permitida", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Una cita completada no puede cambiar de estado\"}"), @ExampleObject(name = "Parametro obligatorio ausente", value = "{\"timestamp\":\"2026-12-04T20:29:41.346+00:00\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/api/citas/1/estado\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para modificar esta cita", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Cita o veterinario no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<CitaRespuesta>> actualizarEstadoCita(@Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id,
            @Parameter(description = "Nuevo estado de la cita. No distingue mayusculas de minusculas", example = "Completada", schema = @Schema(type = "string", allowableValues = {"Agendada", "Cancelada", "Completada"})) @RequestParam @Pattern(regexp = Validaciones.ESTADO, message = Validaciones.MSG_ESTADO) String estado) {
        Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
        return ResponseEntity.ok(representarCita(citaActualizada, autorizacionService.obtenerUsuarioAutenticado()));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @DeleteMapping("/{id}")
    @Operation(summary = "Cancelar cita", description = "Cancela una cita cambiando su estado a Cancelada, sin eliminar el registro. Permite el acceso al administrador o propietario de la mascota. No permite cancelar citas completadas. Una cita ya cancelada conserva su estado.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Cita cancelada correctamente", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador invalido, mascota sin asociacion valida o cita completada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"id\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"La cita no tiene una mascota asociada\"}"), @ExampleObject(name = "Transicion no permitida", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Una cita completada no puede cambiar de estado\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para cancelar esta cita", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<Void> cancelarCita(@Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id) {
        citaService.cancelarCita(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/mascota/{mascotaId}")
    @Operation(summary = "Listar citas por mascota", description = "Lista las citas de una mascota. El administrador y el cliente propietario pueden consultar todas sus citas; el veterinario solo las que tiene asignadas.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de citas obtenido correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Identificador invalido o mascota sin propietario registrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"mascotaId\"]}"), @ExampleObject(name = "Regla de negocio", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"La mascota no tiene un propietario registrado\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para consultar estas citas", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<CitaRespuesta>>> listarCitasPorMascota(@Parameter(description = "Identificador de la mascota", example = "2") @PathVariable Long mascotaId) {
        List<Cita> citas = citaService.listarCitasPorMascota(mascotaId);
        return ResponseEntity.ok(representarColeccion(citas, linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.PERSONAL)
    @GetMapping("/veterinario/{veterinarioId}")
    @Operation(summary = "Listar citas por veterinario", description = "Lista las citas de un veterinario. Permite el acceso al administrador o al propio veterinario. Devuelve una lista vacia cuando no existen citas asociadas.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de citas obtenido correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de identificador", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Parametro con formato invalido\",\"campos\":[\"veterinarioId\"]}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso para consultar las citas de este veterinario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<CitaRespuesta>>> listarCitasPorVeterinario(@Parameter(description = "Identificador del veterinario", example = "2") @PathVariable Long veterinarioId) {
        List<Cita> citas = citaService.listarCitasPorVeterinario(veterinarioId);
        return ResponseEntity.ok(representarColeccion(citas, linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId)).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @GetMapping("/entre-fechas")
    @Operation(summary = "Listar citas entre fechas", description = "Consulta las citas comprendidas en un intervalo de fechas y horas. Solo permite el acceso al administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de citas obtenido correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Fecha con formato invalido o parametro obligatorio ausente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = {@ExampleObject(name = "Formato de fecha", value = "{\"status\":400,\"error\":\"Bad Request\",\"message\":\"Fecha con formato invalido (use AAAA-MM-DDTHH:MM:SS)\",\"campos\":[\"fecha\"]}"), @ExampleObject(name = "Parametro obligatorio ausente", value = "{\"timestamp\":\"2026-12-04T20:29:41.346+00:00\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/api/citas/entre-fechas\"}")})),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solo el administrador puede consultar todas las citas por fecha", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<CitaRespuesta>>> listarCitasEntreFechas(
            @Parameter(description = "Fecha y hora local de inicio del intervalo en formato ISO 8601", example = "2026-12-01T00:00:00") @RequestParam String inicio,
            @Parameter(description = "Fecha y hora local de termino del intervalo en formato ISO 8601", example = "2026-12-31T23:59:59") @RequestParam String fin) {
        LocalDateTime inicioParsed = LocalDateTime.parse(inicio);
        LocalDateTime finParsed = LocalDateTime.parse(fin);
        List<Cita> citas = citaService.listarCitasEntreFechas(inicioParsed, finParsed);
        return ResponseEntity.ok(representarColeccion(citas, linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin)).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @GetMapping
    @Operation(
            summary = "Listar todas las citas",
            description = "Devuelve el listado general de citas con enlaces HATEOAS. Solo permite el acceso al administrador."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado general de citas con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solo el administrador puede consultar todas las citas", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<CitaRespuesta>>> listarTodasLasCitas() {
        List<Cita> citas = citaService.listarTodasLasCitas();

        return ResponseEntity.ok(representarColeccion(
                citas,
                linkTo(methodOn(CitaController.class).listarTodasLasCitas()).withSelfRel()
        ));
    }

    private EntityModel<CitaRespuesta> representarCita(Cita cita, Usuario usuario) {
        EntityModel<CitaRespuesta> modelo =
                EntityModel.of(CitaRespuesta.desde(cita));

        if (PermisosCita.puedeConsultar(usuario, cita)) {
            modelo.add(linkTo(methodOn(CitaController.class)
                    .obtenerCitaPorId(cita.getId())).withSelfRel());
        }

        if (cita.getMascota() != null && cita.getMascota().getId() != null) {
            Long mascotaId = cita.getMascota().getId();

            modelo.add(linkTo(methodOn(MascotaController.class)
                    .obtenerMascotaPorId(mascotaId)).withRel("mascota"));

            modelo.add(linkTo(methodOn(CitaController.class)
                    .listarCitasPorMascota(mascotaId)).withRel("citas-mascota"));
        }

        // Semana 8: el expediente medico solo lo consulta el personal (VETERINARIO o ADMIN),
        // igual que la regla @PreAuthorize de ExpedienteMedicoController; al cliente no se le ofrece el enlace.
        if (cita.getMascota() != null && cita.getMascota().getId() != null
                && (usuario.getRol() == Rol.ADMIN || usuario.getRol() == Rol.VETERINARIO)) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class)
                    .listarRegistrosPorMascota(cita.getMascota().getId()))
                    .withRel("expedientes-mascota"));
        }

        if (cita.getVeterinario() != null
                && cita.getVeterinario().getId() != null
                && PermisosCita.puedeListarPorVeterinario(
                        usuario, cita.getVeterinario().getId())) {

            modelo.add(linkTo(methodOn(CitaController.class)
                    .listarCitasPorVeterinario(cita.getVeterinario().getId()))
                    .withRel("citas-veterinario"));
        }

        if (cita.getEstado() != EstadoCita.COMPLETADA
                && PermisosCita.puedeActualizarEstado(usuario, cita)) {
            modelo.add(linkTo(methodOn(CitaController.class)
                    .actualizarEstadoCita(cita.getId(), null))
                    .withRel("actualizar-estado"));
        }

        // Semana 8: cancelar solo se ofrece mientras la cita esta Agendada;
        // no se ofrece para citas Canceladas o Completadas.
        if (cita.getEstado() == EstadoCita.AGENDADA
                && PermisosCita.puedeCancelar(usuario, cita)) {
            modelo.add(linkTo(methodOn(CitaController.class)
                    .cancelarCita(cita.getId())).withRel("cancelar"));
        }

        if (usuario.getRol() == Rol.ADMIN) {
            modelo.add(linkTo(methodOn(CitaController.class)
                    .listarTodasLasCitas()).withRel("citas"));
        }

        return modelo;
    }

    private CollectionModel<EntityModel<CitaRespuesta>> representarColeccion(
            List<Cita> citas, Link enlaceColeccion) {

        Usuario usuario = autorizacionService.obtenerUsuarioAutenticado();

        List<EntityModel<CitaRespuesta>> modelos = citas.stream()
                .map(cita -> representarCita(cita, usuario))
                .toList();

        return CollectionModel.of(modelos, enlaceColeccion)
                .withFallbackType(EntityModel.class, CitaRespuesta.class);
    }
}
