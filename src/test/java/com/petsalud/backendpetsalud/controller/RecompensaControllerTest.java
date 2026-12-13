package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.security.*;
import com.petsalud.backendpetsalud.service.RecompensaService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioConDatos;
import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioResumido;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("integration")
@WebMvcTest(RecompensaController.class)
@Import({SecurityConfig.class, JwtRequestFilter.class, ActividadSospechosaService.class})
class RecompensaControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private RecompensaService recompensaService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;
    @MockBean private JwtUtil jwtUtil;

    private static final String API = "/api/recompensas";
    private static final String DATOS = "{\"puntos\":100,\"descripcion\":\"Puntos por compra\"}";

    private Recompensa recompensa(Long id, int puntos) {
        return Recompensa.builder()
                .id(id)
                .puntos(puntos)
                .descripcion("Puntos por compra")
                .fecha(LocalDateTime.of(2026, 12, 11, 10, 0))
                .usuario(usuarioConDatos(1L, "Ana", Rol.CLIENTE))
                .build();
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void agregarRecompensa_responde200ConUsuarioResumido() throws Exception {
        Recompensa esperada = recompensa(1L, 100);

        when(recompensaService.agregarRecompensa(eq(1L), any(Recompensa.class)))
                .thenAnswer(i -> {
                    Recompensa registro = i.getArgument(1);
                    registro.setId(esperada.getId());
                    registro.setFecha(esperada.getFecha());
                    registro.setUsuario(esperada.getUsuario());
                    return registro;
                });

        mvc.perform(post(API + "/usuario/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DATOS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/recompensas/1"))
                .andExpect(jsonPath("$._links.recompensas-usuario.href").value("http://localhost/api/recompensas/usuario/1"))
                .andExpect(jsonPath("$.puntos").value(100))
                .andExpect(jsonPath("$.descripcion").value("Puntos por compra"))
                .andExpect(usuarioResumido("$.usuario", esperada.getUsuario()));

        verify(recompensaService).agregarRecompensa(eq(1L), any(Recompensa.class));
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void consultarRecompensa_responde200ConUsuarioResumido() throws Exception {
        Recompensa esperada = recompensa(1L, 100);

        when(recompensaService.obtenerRecompensaPorId(1L))
                .thenReturn(Optional.of(esperada));

        mvc.perform(get(API + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/recompensas/1"))
                .andExpect(jsonPath("$._links.recompensas-usuario.href").value("http://localhost/api/recompensas/usuario/1"))
                .andExpect(jsonPath("$.puntos").value(100))
                .andExpect(jsonPath("$.descripcion").value("Puntos por compra"))
                .andExpect(usuarioResumido("$.usuario", esperada.getUsuario()));

        verify(recompensaService).obtenerRecompensaPorId(1L);
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void listarRecompensas_responde200ConUsuariosResumidos() throws Exception {
        Recompensa primera = recompensa(1L, 100);
        Recompensa segunda = recompensa(2L, 200);

        when(recompensaService.listarRecompensasPorUsuario(1L))
                .thenReturn(List.of(primera, segunda));

        mvc.perform(get(API + "/usuario/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.recompensas.length()").value(2))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/recompensas/usuario/1"))
                .andExpect(jsonPath("$._embedded.recompensas[0]._links.self.href").value("http://localhost/api/recompensas/1"))
                .andExpect(jsonPath("$._embedded.recompensas[0].id").value(1))
                .andExpect(jsonPath("$._embedded.recompensas[0].puntos").value(100))
                .andExpect(jsonPath("$._embedded.recompensas[1].id").value(2))
                .andExpect(jsonPath("$._embedded.recompensas[1].puntos").value(200))
                .andExpect(usuarioResumido("$._embedded.recompensas[0].usuario", primera.getUsuario()))
                .andExpect(usuarioResumido("$._embedded.recompensas[1].usuario", segunda.getUsuario()));

        verify(recompensaService).listarRecompensasPorUsuario(1L);
    }
}
