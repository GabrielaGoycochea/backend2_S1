package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.dto.RecompensaRequest;
import com.petsalud.backendpetsalud.dto.RecompensaRespuesta;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import com.petsalud.backendpetsalud.service.RecompensaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.petsalud.backendpetsalud.dto.ErrorRespuesta;
import com.petsalud.backendpetsalud.dto.ErrorAccesoDenegado;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Gestion de puntos y recompensas de los usuarios")
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    @PreAuthorize(ReglasAcceso.GERENTE)
    @PostMapping("/usuario/{usuarioId}")
    @Operation(summary = "Registrar recompensa", description = "Asigna puntos a un usuario. Acceso exclusivo del administrador.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Usuario no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<RecompensaRespuesta>> agregarRecompensa(@PathVariable Long usuarioId,
                                                        @Valid @RequestBody RecompensaRequest datos) {
        Recompensa nuevaRecompensa = recompensaService.agregarRecompensa(usuarioId, datos.aEntidad());
        return ResponseEntity.ok(representarRecompensa(nuevaRecompensa));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{id}")
    @Operation(summary = "Consultar recompensa por ID", description = "Consulta una recompensa segun los permisos del usuario.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Recompensa no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<RecompensaRespuesta>> obtenerRecompensaPorId(@PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id)
                .map(this::representarRecompensa)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Recompensa no encontrada"));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar recompensas por usuario", description = "Consulta los puntos y recompensas del usuario autorizado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<RecompensaRespuesta>>> listarRecompensasPorUsuario(@PathVariable Long usuarioId) {
        List<Recompensa> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId);
        return ResponseEntity.ok(CollectionModel.of(recompensas.stream().map(this::representarRecompensa).toList(), linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withSelfRel()).withFallbackType(EntityModel.class, RecompensaRespuesta.class));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar recompensa", description = "Elimina una recompensa. Acceso exclusivo del administrador.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Eliminacion exitosa", content = @Content),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Void> eliminarRecompensa(@PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<RecompensaRespuesta> representarRecompensa(Recompensa recompensa) {
        EntityModel<RecompensaRespuesta> modelo =
                EntityModel.of(RecompensaRespuesta.desde(recompensa),
                        linkTo(methodOn(RecompensaController.class)
                                .obtenerRecompensaPorId(recompensa.getId())).withSelfRel());

        if (recompensa.getUsuario() != null && recompensa.getUsuario().getId() != null) {
            modelo.add(linkTo(methodOn(RecompensaController.class)
                    .listarRecompensasPorUsuario(recompensa.getUsuario().getId()))
                    .withRel("recompensas-usuario"));
        }

        return modelo;
    }
}
