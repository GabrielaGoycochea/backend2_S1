package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ActualizarUsuarioRequest;
import com.petsalud.backendpetsalud.dto.ErrorAccesoDenegado;
import com.petsalud.backendpetsalud.dto.ErrorRespuesta;
import com.petsalud.backendpetsalud.dto.RegistroUsuarioRequest;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import com.petsalud.backendpetsalud.service.UsuarioService;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Semana 9 (EFT): usuarios documentados con OpenAPI y con enlaces HATEOAS.
 * La contrasena nunca se devuelve (WRITE_ONLY en la entidad) y la gestion de usuarios es solo del ADMIN.
 */
@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Registro y administracion de usuarios")
public class UsuarioController {

    @Autowired
    private UsuarioService usuarioService;

    @PreAuthorize(ReglasAcceso.PUBLICO)
    @PostMapping("/registro")
    @Operation(summary = "Registrar usuario", description = "Registro publico de un cliente. El rol lo asigna el servidor (CLIENTE) y la contrasena se guarda cifrada y nunca se devuelve.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Usuario registrado correctamente, con enlace para iniciar sesion", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos invalidos o email ya registrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<Usuario>> registrarUsuario(
            @Valid @RequestBody RegistroUsuarioRequest datos) {

        Usuario usuario = Usuario.builder()
                .email(datos.email().trim().toLowerCase(java.util.Locale.ROOT))
                .password(datos.password())
                .nombre(datos.nombre())
                .apellido(datos.apellido())
                .telefono(datos.telefono())
                .direccion(datos.direccion())
                .build();

        Usuario nuevoUsuario = usuarioService.registrarUsuario(usuario);

        // El usuario recien registrado aun no tiene token: solo se le ofrece el enlace al login.
        EntityModel<Usuario> modelo = EntityModel.of(nuevoUsuario);
        modelo.add(linkTo(AuthController.class).slash("login").withRel("iniciar-sesion"));
        return ResponseEntity.ok(modelo);
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Consultar usuario por ID", description = "Consulta un usuario. Solo permite el acceso al administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Usuario encontrado, con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solo el administrador puede consultar usuarios", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Usuario no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<Usuario>> obtenerUsuarioPorId(
            @Parameter(description = "Identificador del usuario", example = "1") @PathVariable Long id) {
        return usuarioService.obtenerUsuarioPorId(id)
                .map(this::representarUsuario)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Actualizar usuario", description = "Actualiza los datos de contacto de un usuario. Solo permite el acceso al administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Usuario actualizado correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o identificador invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solo el administrador puede actualizar usuarios", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Usuario no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<Usuario>> actualizarUsuario(
            @Parameter(description = "Identificador del usuario", example = "1") @PathVariable Long id,
            @Valid @RequestBody ActualizarUsuarioRequest datos) {
        Usuario usuarioActualizado = usuarioService.actualizarUsuario(id, datos.aEntidad());
        return ResponseEntity.ok(representarUsuario(usuarioActualizado));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Eliminar usuario", description = "Elimina un usuario. Solo permite el acceso al administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Usuario eliminado correctamente", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solo el administrador puede eliminar usuarios", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Void> eliminarUsuario(
            @Parameter(description = "Identificador del usuario", example = "1") @PathVariable Long id) {
        usuarioService.eliminarUsuario(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Listar usuarios", description = "Lista todos los usuarios con enlaces HATEOAS. Solo permite el acceso al administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de usuarios obtenido correctamente", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida o token JWT invalido", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solo el administrador puede listar usuarios", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<Usuario>>> listarUsuarios() {
        List<EntityModel<Usuario>> modelos = usuarioService.listarUsuarios().stream()
                .map(this::representarUsuario)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(modelos,
                linkTo(methodOn(UsuarioController.class).listarUsuarios()).withSelfRel())
                .withFallbackType(EntityModel.class, Usuario.class));
    }

    /** Todas las operaciones que enlazan desde aqui son del ADMIN, igual que el acceso a este recurso. */
    private EntityModel<Usuario> representarUsuario(Usuario usuario) {
        EntityModel<Usuario> modelo = EntityModel.of(usuario);
        modelo.add(linkTo(methodOn(UsuarioController.class)
                .obtenerUsuarioPorId(usuario.getId())).withSelfRel());
        modelo.add(linkTo(methodOn(UsuarioController.class)
                .actualizarUsuario(usuario.getId(), null)).withRel("actualizar"));
        modelo.add(linkTo(methodOn(UsuarioController.class)
                .eliminarUsuario(usuario.getId())).withRel("eliminar"));
        modelo.add(linkTo(methodOn(UsuarioController.class)
                .listarUsuarios()).withRel("usuarios"));
        return modelo;
    }
}
