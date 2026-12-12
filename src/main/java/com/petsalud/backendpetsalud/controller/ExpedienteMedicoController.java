package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.dto.ExpedienteRequest;
import com.petsalud.backendpetsalud.dto.ExpedienteMedicoRespuesta;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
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
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes medicos", description = "Gestion de registros clinicos")
@SecurityRequirement(name = "bearerAuth")
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    @PreAuthorize(ReglasAcceso.PERSONAL)
    @PostMapping
    @Operation(summary = "Registrar expediente medico", description = "Registra diagnostico y tratamiento. Acceso del personal autorizado.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Operacion exitosa con HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Mascota o veterinario no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<ExpedienteMedicoRespuesta>> agregarRegistro(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @Valid @RequestBody ExpedienteRequest datos) {
        ExpedienteMedico nuevoRegistro = expedienteMedicoService.agregarRegistro(mascotaId, veterinarioId, datos.aEntidad());
        return ResponseEntity.ok(representarExpediente(nuevoRegistro));
    }

    @PreAuthorize(ReglasAcceso.PERSONAL)
    @GetMapping("/{id}")
    @Operation(summary = "Consultar expediente por ID", description = "Consulta un registro clinico. Acceso reservado al personal.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Operacion exitosa con HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Expediente medico no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<ExpedienteMedicoRespuesta>> obtenerRegistroPorId(@PathVariable Long id) {
        return expedienteMedicoService.obtenerRegistroPorId(id)
                .map(this::representarExpediente)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Expediente medico no encontrado"));
    }

    @PreAuthorize(ReglasAcceso.PERSONAL)
    @GetMapping("/mascota/{mascotaId}")
    @Operation(summary = "Listar expedientes por mascota", description = "Consulta los registros clinicos asociados a una mascota.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Operacion exitosa con HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedicoRespuesta>>> listarRegistrosPorMascota(@PathVariable Long mascotaId) {
        List<ExpedienteMedico> registros = expedienteMedicoService.listarRegistrosPorMascota(mascotaId);
        return ResponseEntity.ok(representarColeccion(registros, linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar expediente medico", description = "Elimina un registro clinico. Acceso exclusivo del administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Registro eliminado", content = @Content),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Void> eliminarRegistro(@PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @GetMapping
    @Operation(summary = "Listar todos los expedientes",
            description = "Listado general de registros clinicos reservado al administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado general con HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content)
    })
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedicoRespuesta>>> listarTodosLosExpedientes() {
        return ResponseEntity.ok(representarColeccion(
                expedienteMedicoService.listarTodosLosExpedientes(),
                linkTo(methodOn(ExpedienteMedicoController.class)
                        .listarTodosLosExpedientes()).withSelfRel()));
    }

    private EntityModel<ExpedienteMedicoRespuesta> representarExpediente(ExpedienteMedico expediente) {
        EntityModel<ExpedienteMedicoRespuesta> modelo =
                EntityModel.of(ExpedienteMedicoRespuesta.desde(expediente),
                        linkTo(methodOn(ExpedienteMedicoController.class)
                                .obtenerRegistroPorId(expediente.getId())).withSelfRel());

        if (expediente.getMascota() != null && expediente.getMascota().getId() != null) {
            Long mascotaId = expediente.getMascota().getId();

            modelo.add(linkTo(methodOn(MascotaController.class)
                    .obtenerMascotaPorId(mascotaId)).withRel("mascota"));

            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class)
                    .listarRegistrosPorMascota(mascotaId)).withRel("expedientes-mascota"));

            modelo.add(linkTo(methodOn(CitaController.class)
                    .listarCitasPorMascota(mascotaId)).withRel("citas-mascota"));
        }

        return modelo;
    }

    private CollectionModel<EntityModel<ExpedienteMedicoRespuesta>> representarColeccion(
            List<ExpedienteMedico> expedientes, Link enlace) {

        return CollectionModel.of(
                expedientes.stream().map(this::representarExpediente).toList(),
                enlace).withFallbackType(EntityModel.class, ExpedienteMedicoRespuesta.class);
    }
}
