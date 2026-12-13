package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.dto.VentaRespuesta;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import com.petsalud.backendpetsalud.service.VentaService;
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
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/ventas")
@Tag(name = "Ventas", description = "Gestion de ventas y productos asociados")
public class VentaController {

    @Autowired
    private VentaService ventaService;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @PostMapping
    @Operation(summary = "Registrar venta", description = "Registra una venta y actualiza el inventario segun las reglas de negocio vigentes.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Usuario o productos no encontrados", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<VentaRespuesta>> realizarVenta(
            @RequestParam Long usuarioId,
            @RequestBody List<Long> productosIds) {
        Venta nuevaVenta = ventaService.realizarVenta(usuarioId, productosIds);
        return ResponseEntity.ok(representarVenta(nuevaVenta, puedeNavegarVentaRegistrada()));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{id}")
    @Operation(summary = "Consultar venta por ID", description = "Consulta una venta. Acceso del administrador o propietario.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Venta no encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<VentaRespuesta>> obtenerVentaPorId(@PathVariable Long id) {
        return ventaService.obtenerVentaPorId(id)
                .map(venta -> representarVenta(venta, true))
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Venta no encontrada"));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar ventas por usuario", description = "Consulta las ventas del usuario autorizado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<VentaRespuesta>>> listarVentasPorUsuario(@PathVariable Long usuarioId) {
        List<Venta> ventas = ventaService.listarVentasPorUsuario(usuarioId);
        return ResponseEntity.ok(representarColeccion(ventas, linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @GetMapping
    @Operation(summary = "Listar todas las ventas", description = "Listado general reservado al administrador.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<VentaRespuesta>>> listarTodasLasVentas() {
        List<Venta> ventas = ventaService.listarTodasLasVentas();
        return ResponseEntity.ok(representarColeccion(ventas, linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withSelfRel()));
    }

    private boolean puedeNavegarVentaRegistrada() {
        return SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> "ADMIN".equals(a.getAuthority())
                        || "CLIENTE".equals(a.getAuthority()));
    }

    private EntityModel<VentaRespuesta> representarVenta(Venta venta, boolean accesoVenta) {
        EntityModel<VentaRespuesta> modelo =
                EntityModel.of(VentaRespuesta.desde(venta));

        if (accesoVenta) {
            modelo.add(linkTo(methodOn(VentaController.class)
                    .obtenerVentaPorId(venta.getId())).withSelfRel());

            if (venta.getUsuario() != null && venta.getUsuario().getId() != null) {
                modelo.add(linkTo(methodOn(VentaController.class)
                        .listarVentasPorUsuario(venta.getUsuario().getId()))
                        .withRel("ventas-usuario"));
            }
        }

        modelo.add(linkTo(methodOn(ProductoController.class)
                .listarProductos()).withRel("productos"));

        if (venta.getProductos() != null) {
            venta.getProductos().stream()
                    .map(producto -> producto.getId())
                    .filter(java.util.Objects::nonNull)
                    .distinct()
                    .forEach(id -> modelo.add(linkTo(methodOn(ProductoController.class)
                            .obtenerProductoPorId(id)).withRel("producto")));
        }

        return modelo;
    }

    private CollectionModel<EntityModel<VentaRespuesta>> representarColeccion(
            List<Venta> ventas, Link enlace) {

        return CollectionModel.of(
                ventas.stream().map(venta -> representarVenta(venta, true)).toList(),
                enlace).withFallbackType(EntityModel.class, VentaRespuesta.class);
    }
}
