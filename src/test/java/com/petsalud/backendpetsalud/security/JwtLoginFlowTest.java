package com.petsalud.backendpetsalud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.backendpetsalud.controller.AuthController;
import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.service.ProductoService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@org.junit.jupiter.api.Tag("integration")
@WebMvcTest(controllers = {AuthController.class, ProductoController.class})
@Import({SecurityConfig.class, JwtRequestFilter.class, ActividadSospechosaService.class, JwtUtil.class, LoginAttemptService.class})
@TestPropertySource(properties = {"jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=", "jwt.expiration-ms=900000", "jwt.issuer=PetSalud"})
class JwtLoginFlowTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private PasswordEncoder encoder;
    @MockBean private UsuarioDetailsService usuarios;
    @MockBean private ProductoService productos;

    @ParameterizedTest(name = "{0}: login 200 y acceso protegido {1}")
    @CsvSource({"CLIENTE,403", "VETERINARIO,200", "ADMIN,200"})
    void loginGeneraJwtYAplicaPermisosPorRol(String rol, int estado) throws Exception {
        String email = rol.toLowerCase(java.util.Locale.ROOT) + "@petsalud.cl";
        String clave = "Clave1234";
        String hash = encoder.encode(clave);
        when(usuarios.loadUserByUsername(email)).thenAnswer(i -> User.withUsername(email).password(hash).authorities(rol).build());
        if (estado == 200) {
            when(productos.listarProductosConStockBajo(5)).thenReturn(List.of());
        }
        var respuesta = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(java.util.Map.of("email", email, "password", clave))))
                .andExpect(status().isOk()).andReturn();
        String token = mapper.readTree(respuesta.getResponse().getContentAsString()).path("token").asText();
        assertFalse(token.isBlank());
        mvc.perform(get("/api/productos/stock-bajo").param("cantidad", "5").header("Authorization", "Bearer " + token))
                .andExpect(status().is(estado));
        verify(productos, times(estado == 200 ? 1 : 0)).listarProductosConStockBajo(5);
    }
}
