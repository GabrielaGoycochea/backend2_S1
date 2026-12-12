package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.service.VentaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.petsalud.backendpetsalud.security.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.junit.jupiter.api.Tag;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioConDatos;
import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioResumido;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Semana 4: pruebas del endpoint /api/ventas con MockMvc.
 * El servicio se simula con Mockito: se prueba solo el controlador (codigos HTTP y JSON).
 */
@Tag("integration")
@WebMvcTest(VentaController.class)
@Import({SecurityConfig.class, JwtRequestFilter.class, ActividadSospechosaService.class})
@WithMockUser(authorities = "ADMIN")
class VentaControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private VentaService ventaService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;
    @MockBean private JwtUtil jwtUtil;

    @Test
    @DisplayName("POST /api/ventas responde 200 con el total y el usuario de la venta")
    void realizarVenta_datosValidos_responde200() throws Exception {
        // Preparar: el servicio simulado devuelve una venta ya registrada
        Usuario usuario = usuarioConDatos(1L, "Juan", Rol.CLIENTE);
        Producto collar = Producto.builder().id(10L).nombre("Collar").precio(new BigDecimal("5990")).build();
        Venta venta = Venta.builder()
                .id(100L).usuario(usuario).productos(List.of(collar)).total(new BigDecimal("5990")).build();
        when(ventaService.realizarVenta(1L, List.of(10L))).thenReturn(venta);

        // Ejecutar y comprobar
        mockMvc.perform(post("/api/ventas")
                        .param("usuarioId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[10]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/ventas/100"))
                .andExpect(jsonPath("$._links.ventas-usuario.href").value("http://localhost/api/ventas/usuario/1"))
                .andExpect(jsonPath("$.total").value(5990))
                .andExpect(jsonPath("$.usuario.nombre").value("Juan"))
                .andExpect(jsonPath("$.productos.length()").value(1))
                .andExpect(jsonPath("$.productos[0].id").value(10))
                .andExpect(jsonPath("$._links.producto.href").value("http://localhost/api/productos/10"))
                .andExpect(jsonPath("$.productos[0].nombre").value("Collar"))
                .andExpect(usuarioResumido("$.usuario", usuario));
    }

    @Test
    @DisplayName("POST /api/ventas responde 400 si el usuario tiene datos incompletos")
    void realizarVenta_usuarioIncompleto_responde400() throws Exception {
        when(ventaService.realizarVenta(1L, List.of(10L)))
                .thenThrow(new IllegalArgumentException("El usuario no tiene direccion registrada"));

        mockMvc.perform(post("/api/ventas")
                        .param("usuarioId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[10]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El usuario no tiene direccion registrada"));
    }

    @Test
    @DisplayName("GET /api/ventas/{id} responde 404 si la venta no existe")
    void obtenerVentaPorId_noExiste_responde404() throws Exception {
        when(ventaService.obtenerVentaPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/ventas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Venta no encontrada"));
    }

    // ------------------------------------ Semana 5 ------------------------------------
    // Retroalimentación: VentaController tenía 3 pruebas (6 de 10 líneas). Estas cubren los endpoints restantes.

    private Venta ventaDe(Long id, String total) {
        Usuario usuario = usuarioConDatos(1L, "Juan", Rol.CLIENTE);
        return Venta.builder().id(id).usuario(usuario).productos(List.of()).total(new BigDecimal(total)).build();
    }

    @Test
    @DisplayName("GET /api/ventas/{id} responde 200 con la venta si existe")
    void obtenerVentaPorId_existe_responde200() throws Exception {
        // Arrange
        Venta esperada = ventaDe(100L, "24980");
        when(ventaService.obtenerVentaPorId(100L)).thenReturn(Optional.of(esperada));

        // Act
        ResultActions respuesta = mockMvc.perform(get("/api/ventas/100"));

        // Assert
        respuesta.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/ventas/100"))
                .andExpect(jsonPath("$._links.ventas-usuario.href").value("http://localhost/api/ventas/usuario/1"))
                .andExpect(jsonPath("$.total").value(24980))
                .andExpect(usuarioResumido("$.usuario", esperada.getUsuario()));
    }

    @Test
    @DisplayName("GET /api/ventas/usuario/{usuarioId} responde 200 con las ventas del usuario")
    void listarVentasPorUsuario_responde200() throws Exception {
        // Arrange
        Venta primera = ventaDe(100L, "5990");
        Venta segunda = ventaDe(101L, "18990");
        when(ventaService.listarVentasPorUsuario(1L)).thenReturn(List.of(primera, segunda));

        // Act
        ResultActions respuesta = mockMvc.perform(get("/api/ventas/usuario/1"));

        // Assert
        respuesta.andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas.length()").value(2))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/ventas/usuario/1"))
                .andExpect(jsonPath("$._embedded.ventas[1].total").value(18990))
                .andExpect(usuarioResumido("$._embedded.ventas[0].usuario", primera.getUsuario()))
                .andExpect(usuarioResumido("$._embedded.ventas[1].usuario", segunda.getUsuario()));
    }

    @Test
    @DisplayName("GET /api/ventas responde 200 con todas las ventas")
    void listarTodasLasVentas_responde200() throws Exception {
        // Arrange
        Venta esperada = ventaDe(100L, "5990");
        when(ventaService.listarTodasLasVentas()).thenReturn(List.of(esperada));

        // Act
        ResultActions respuesta = mockMvc.perform(get("/api/ventas"));

        // Assert
        respuesta.andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas.length()").value(1))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/ventas"))
                .andExpect(usuarioResumido("$._embedded.ventas[0].usuario", esperada.getUsuario()));
    }
}
