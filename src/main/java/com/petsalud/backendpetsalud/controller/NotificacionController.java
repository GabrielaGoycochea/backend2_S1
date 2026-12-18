package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ErrorAccesoDenegado;
import com.petsalud.backendpetsalud.dto.ErrorRespuesta;
import com.petsalud.backendpetsalud.dto.NotificacionRequest;
import com.petsalud.backendpetsalud.dto.NotificacionRespuesta;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import com.petsalud.backendpetsalud.service.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Semana 9 (EFT): notificaciones documentadas con OpenAPI y con enlaces HATEOAS.
 * Solo el ADMIN envia notificaciones; el servicio valida que cada usuario vea solo las suyas.
 */
@RestController
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Envio y consulta de notificaciones para clientes y veterinarios")
@SecurityRequirement(name = "bearerAuth")
public class NotificacionController {

    @Autowired
    private NotificacionService notificacionService;

    @PreAuthorize(ReglasAcceso.GERENTE)
    @PostMapping("/usuario/{usuarioId}")
    @Operation(summary = "Enviar notificacion", description = "Envia una notificacion (promocion, campana, recordatorio) a un usuario. Solo permite el acceso al administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Notificacion enviada correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o identificador invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solo el administrador puede enviar notificaciones", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Usuario no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<NotificacionRespuesta>> enviarNotificacion(
            @Parameter(description = "Identificador del usuario destinatario", example = "1") @PathVariable Long usuarioId,
            @Valid @RequestBody NotificacionRequest datos) {
        Notificacion nuevaNotificacion = notificacionService.enviarNotificacion(usuarioId, datos.aEntidad());
        return ResponseEntity.ok(representarNotificacion(nuevaNotificacion));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{id}")
    @Operation(summary = "Consultar notificacion por ID", description = "Consulta una notificacion. Un usuario solo puede ver las suyas; el administrador puede ver cualquiera.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Notificacion encontrada, con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "La notificacion pertenece a otro usuario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Notificacion no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<NotificacionRespuesta>> obtenerNotificacionPorId(
            @Parameter(description = "Identificador de la notificacion", example = "1") @PathVariable Long id) {
        return notificacionService.obtenerNotificacionPorId(id)
                .map(this::representarNotificacion)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Notificacion no encontrada"));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar notificaciones por usuario", description = "Lista las notificaciones de un usuario. Un usuario solo puede consultar las suyas; el administrador puede consultar las de cualquiera.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de notificaciones obtenido correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no puede consultar las notificaciones de otro usuario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<NotificacionRespuesta>>> listarNotificacionesPorUsuario(
            @Parameter(description = "Identificador del usuario", example = "1") @PathVariable Long usuarioId) {
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesPorUsuario(usuarioId);
        return ResponseEntity.ok(representarColeccion(notificaciones,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId)).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/usuario/{usuarioId}/no-leidas")
    @Operation(summary = "Listar notificaciones no leidas", description = "Lista las notificaciones pendientes de lectura de un usuario. Un usuario solo puede consultar las suyas; el administrador puede consultar las de cualquiera.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de notificaciones no leidas obtenido correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "El usuario no puede consultar las notificaciones de otro usuario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<NotificacionRespuesta>>> listarNotificacionesNoLeidas(
            @Parameter(description = "Identificador del usuario", example = "1") @PathVariable Long usuarioId) {
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesNoLeidas(usuarioId);
        return ResponseEntity.ok(representarColeccion(notificaciones,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId)).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @PutMapping("/{id}/leida")
    @Operation(summary = "Marcar notificacion como leida", description = "Marca una notificacion como leida. Un usuario solo puede marcar las suyas; el administrador puede marcar cualquiera.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Notificacion marcada como leida", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "La notificacion pertenece a otro usuario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Notificacion no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<Void> marcarComoLeida(
            @Parameter(description = "Identificador de la notificacion", example = "1") @PathVariable Long id) {
        notificacionService.marcarComoLeida(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar notificacion", description = "Elimina una notificacion. Un usuario solo puede eliminar las suyas; el administrador puede eliminar cualquiera.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Notificacion eliminada correctamente", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "La notificacion pertenece a otro usuario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Notificacion no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<Void> eliminarNotificacion(
            @Parameter(description = "Identificador de la notificacion", example = "1") @PathVariable Long id) {
        notificacionService.eliminarNotificacion(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<NotificacionRespuesta> representarNotificacion(Notificacion notificacion) {
        EntityModel<NotificacionRespuesta> modelo =
                EntityModel.of(NotificacionRespuesta.desde(notificacion));

        modelo.add(linkTo(methodOn(NotificacionController.class)
                .obtenerNotificacionPorId(notificacion.getId())).withSelfRel());

        // Solo se ofrece marcar como leida si aun esta pendiente.
        if (!Boolean.TRUE.equals(notificacion.getLeida())) {
            modelo.add(linkTo(methodOn(NotificacionController.class)
                    .marcarComoLeida(notificacion.getId())).withRel("marcar-leida"));
        }

        modelo.add(linkTo(methodOn(NotificacionController.class)
                .eliminarNotificacion(notificacion.getId())).withRel("eliminar"));

        if (notificacion.getUsuario() != null && notificacion.getUsuario().getId() != null) {
            Long usuarioId = notificacion.getUsuario().getId();
            modelo.add(linkTo(methodOn(NotificacionController.class)
                    .listarNotificacionesPorUsuario(usuarioId)).withRel("notificaciones-usuario"));
            modelo.add(linkTo(methodOn(NotificacionController.class)
                    .listarNotificacionesNoLeidas(usuarioId)).withRel("no-leidas"));
        }

        return modelo;
    }

    private CollectionModel<EntityModel<NotificacionRespuesta>> representarColeccion(
            List<Notificacion> notificaciones, Link enlaceColeccion) {
        return CollectionModel.of(
                notificaciones.stream().map(this::representarNotificacion).toList(),
                enlaceColeccion).withFallbackType(EntityModel.class, NotificacionRespuesta.class);
    }
}
