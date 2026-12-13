package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.security.*;
import com.petsalud.backendpetsalud.service.ProductoService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("integration")
@WebMvcTest(ProductoController.class)
@Import({SecurityConfig.class, JwtRequestFilter.class, ActividadSospechosaService.class})
class ProductoControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private ProductoService productoService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;
    @MockBean private JwtUtil jwtUtil;

    private static final String API = "/api/productos";
    private static final String DATOS =
            "{\"nombre\":\"Collar\",\"precio\":5990,\"stock\":3,\"categoria\":\"Accesorios\"}";

    private Producto producto() {
        return Producto.builder().id(10L).nombre("Collar")
                .precio(new BigDecimal("5990")).stock(3)
                .categoria("Accesorios").build();
    }

    private void comprobarProducto(ResultActions respuesta, String ruta) throws Exception {
        respuesta.andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/hal+json"))
                .andExpect(jsonPath(ruta + ".id").value(10))
                .andExpect(jsonPath(ruta + ".nombre").value("Collar"))
                .andExpect(jsonPath(ruta + "._links.self.href").value("http://localhost/api/productos/10"))
                .andExpect(jsonPath(ruta + "._links.productos.href").value("http://localhost/api/productos"))
                .andExpect(jsonPath(ruta + "._links.productos-categoria.href")
                        .value("http://localhost/api/productos/categoria?categoria=Accesorios"));
    }

    @Test
    void consultarProducto_conHateoas() throws Exception {
        when(productoService.obtenerProductoPorId(10L)).thenReturn(Optional.of(producto()));
        comprobarProducto(mvc.perform(get(API + "/10").accept("application/hal+json")), "$");
    }

    @Test
    void listarProductos_conHateoas() throws Exception {
        when(productoService.listarProductos()).thenReturn(List.of(producto()));
        ResultActions respuesta = mvc.perform(get(API).accept("application/hal+json"));
        comprobarProducto(respuesta, "$._embedded.productos[0]");
        respuesta.andExpect(jsonPath("$._links.self.href").value("http://localhost/api/productos"));
    }

    @Test
    void listarPorCategoria_conHateoas() throws Exception {
        when(productoService.listarProductosPorCategoria("Accesorios")).thenReturn(List.of(producto()));
        ResultActions respuesta = mvc.perform(get(API + "/categoria")
                .param("categoria", "Accesorios").accept("application/hal+json"));
        comprobarProducto(respuesta, "$._embedded.productos[0]");
        respuesta.andExpect(jsonPath("$._links.self.href")
                .value("http://localhost/api/productos/categoria?categoria=Accesorios"));
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void listarStockBajo_conHateoas() throws Exception {
        when(productoService.listarProductosConStockBajo(5)).thenReturn(List.of(producto()));
        ResultActions respuesta = mvc.perform(get(API + "/stock-bajo")
                .param("cantidad", "5").accept("application/hal+json"));
        comprobarProducto(respuesta, "$._embedded.productos[0]");
        respuesta.andExpect(jsonPath("$._links.self.href")
                .value("http://localhost/api/productos/stock-bajo?cantidad=5"));
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void agregarProducto_conHateoas() throws Exception {
        when(productoService.agregarProducto(any(Producto.class))).thenReturn(producto());
        comprobarProducto(mvc.perform(post(API).contentType(MediaType.APPLICATION_JSON)
                .content(DATOS).accept("application/hal+json")), "$");
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void actualizarProducto_conHateoas() throws Exception {
        when(productoService.actualizarProducto(eq(10L), any(Producto.class))).thenReturn(producto());
        comprobarProducto(mvc.perform(put(API + "/10").contentType(MediaType.APPLICATION_JSON)
                .content(DATOS).accept("application/hal+json")), "$");
    }
}