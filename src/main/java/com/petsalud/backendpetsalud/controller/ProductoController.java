package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.dto.ProductoRequest;
import com.petsalud.backendpetsalud.dto.Validaciones;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.security.ReglasAcceso;
import com.petsalud.backendpetsalud.service.ProductoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Gestion del catalogo de productos e inventario")
public class ProductoController {

    @Autowired
    private ProductoService productoService;

    @PreAuthorize(ReglasAcceso.GERENTE)
    @PostMapping
    @Operation(summary = "Registrar producto", description = "Registra un producto. Acceso exclusivo del administrador.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<EntityModel<Producto>> agregarProducto(@Valid @RequestBody ProductoRequest datos) {
        Producto nuevoProducto = productoService.agregarProducto(datos.aEntidad());
        return ResponseEntity.ok(representarProducto(nuevoProducto));
    }

    @PreAuthorize(ReglasAcceso.PUBLICO)
    @GetMapping("/{id}")
    @Operation(summary = "Consultar producto por ID", description = "Consulta publica de un producto del catalogo.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<Producto>> obtenerProductoPorId(@PathVariable Long id) {
        return productoService.obtenerProductoPorId(id)
                .map(this::representarProducto)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @PutMapping("/{id}")
    @Operation(summary = "Actualizar producto", description = "Actualiza un producto. Acceso exclusivo del administrador.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class))),
        @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<EntityModel<Producto>> actualizarProducto(@PathVariable Long id, @Valid @RequestBody ProductoRequest datos) {
        Producto productoActualizado = productoService.actualizarProducto(id, datos.aEntidad());
        return ResponseEntity.ok(representarProducto(productoActualizado));
    }

    @PreAuthorize(ReglasAcceso.GERENTE)
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar producto", description = "Elimina un producto. Acceso exclusivo del administrador.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Eliminacion exitosa", content = @Content),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<Void> eliminarProducto(@PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize(ReglasAcceso.PUBLICO)
    @GetMapping
    @Operation(summary = "Listar productos", description = "Consulta publica del catalogo de productos.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true)
    })
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos() {
        List<Producto> productos = productoService.listarProductos();
        return ResponseEntity.ok(representarColeccion(productos, linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.PUBLICO)
    @GetMapping("/categoria")
    @Operation(summary = "Listar productos por categoria", description = "Consulta publica filtrada por categoria.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosPorCategoria(
            @RequestParam @Size(max = 50) @Pattern(regexp = Validaciones.NOMBRE, message = Validaciones.MSG_NOMBRE) String categoria) {
        List<Producto> productos = productoService.listarProductosPorCategoria(categoria);
        return ResponseEntity.ok(representarColeccion(productos, linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(categoria)).withSelfRel()));
    }

    @PreAuthorize(ReglasAcceso.PERSONAL)
    @GetMapping("/stock-bajo")
    @Operation(summary = "Consultar productos con stock bajo", description = "Consulta de inventario reservada al personal.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Respuesta exitosa con enlaces HATEOAS", useReturnTypeSchema = true),
        @ApiResponse(responseCode = "400", description = "Datos o parametros invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class))),
        @ApiResponse(responseCode = "401", description = "Autenticacion requerida", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso denegado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorAccesoDenegado.class)))
    })
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosConStockBajo(@RequestParam Integer cantidad) {
        List<Producto> productos = productoService.listarProductosConStockBajo(cantidad);
        return ResponseEntity.ok(representarColeccion(productos, linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(cantidad)).withSelfRel()));
    }

    private EntityModel<Producto> representarProducto(Producto producto) {
        EntityModel<Producto> modelo = EntityModel.of(producto,
                linkTo(methodOn(ProductoController.class)
                        .obtenerProductoPorId(producto.getId())).withSelfRel(),
                linkTo(methodOn(ProductoController.class)
                        .listarProductos()).withRel("productos"));

        if (producto.getCategoria() != null && !producto.getCategoria().isBlank()) {
            modelo.add(linkTo(methodOn(ProductoController.class)
                    .listarProductosPorCategoria(producto.getCategoria()))
                    .withRel("productos-categoria"));
        }

        return modelo;
    }

    private CollectionModel<EntityModel<Producto>> representarColeccion(
            List<Producto> productos, Link enlace) {

        return CollectionModel.of(
                productos.stream().map(this::representarProducto).toList(),
                enlace).withFallbackType(EntityModel.class, Producto.class);
    }
}
