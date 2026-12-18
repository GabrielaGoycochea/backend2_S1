package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.security.*;
import com.petsalud.backendpetsalud.service.NotificacionService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioConDatos;
import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioResumido;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("integration")
@WebMvcTest(NotificacionController.class)
@Import({SecurityConfig.class, JwtRequestFilter.class, ActividadSospechosaService.class})
class NotificacionControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private NotificacionService notificacionService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;
    @MockBean private JwtUtil jwtUtil;

    private static final String API = "/api/notificaciones";

    private Notificacion notificacion(Long id, boolean leida) {
        return Notificacion.builder()
                .id(id)
                .mensaje("Campana de vacunacion")
                .tipo("Promocion")
                .fecha(LocalDateTime.of(2026, 12, 11, 10, 0))
                .leida(leida)
                .usuario(usuarioConDatos(1L, "Ana", Rol.CLIENTE))
                .build();
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void consultarNotificacion_responde200ConUsuarioResumido() throws Exception {
        Notificacion esperada = notificacion(1L, false);
        when(notificacionService.obtenerNotificacionPorId(1L))
                .thenReturn(Optional.of(esperada));

        mvc.perform(get(API + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.mensaje").value("Campana de vacunacion"))
                .andExpect(jsonPath("$.tipo").value("Promocion"))
                .andExpect(jsonPath("$.leida").value(false))
                .andExpect(usuarioResumido("$.usuario", esperada.getUsuario()))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/notificaciones/1"))
                .andExpect(jsonPath("$._links.marcar-leida.href").value("http://localhost/api/notificaciones/1/leida"))
                .andExpect(jsonPath("$._links.no-leidas.href").value("http://localhost/api/notificaciones/usuario/1/no-leidas"));

        verify(notificacionService).obtenerNotificacionPorId(1L);
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void listarNotificaciones_responde200ConUsuariosResumidos() throws Exception {
        Notificacion primera = notificacion(1L, false);
        Notificacion segunda = notificacion(2L, true);

        when(notificacionService.listarNotificacionesPorUsuario(1L))
                .thenReturn(List.of(primera, segunda));

        mvc.perform(get(API + "/usuario/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.notificaciones.length()").value(2))
                .andExpect(jsonPath("$._embedded.notificaciones[0].id").value(1))
                .andExpect(jsonPath("$._embedded.notificaciones[0].leida").value(false))
                .andExpect(jsonPath("$._embedded.notificaciones[1].id").value(2))
                .andExpect(jsonPath("$._embedded.notificaciones[1].leida").value(true))
                .andExpect(usuarioResumido("$._embedded.notificaciones[0].usuario", primera.getUsuario()))
                .andExpect(usuarioResumido("$._embedded.notificaciones[1].usuario", segunda.getUsuario()))
                .andExpect(jsonPath("$._embedded.notificaciones[0]._links.marcar-leida.href")
                        .value("http://localhost/api/notificaciones/1/leida"))
                .andExpect(jsonPath("$._embedded.notificaciones[1]._links.marcar-leida").doesNotExist());

        verify(notificacionService).listarNotificacionesPorUsuario(1L);
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void listarNotificacionesNoLeidas_responde200ConUsuarioResumido() throws Exception {
        Notificacion esperada = notificacion(1L, false);

        when(notificacionService.listarNotificacionesNoLeidas(1L))
                .thenReturn(List.of(esperada));

        mvc.perform(get(API + "/usuario/1/no-leidas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.notificaciones.length()").value(1))
                .andExpect(jsonPath("$._embedded.notificaciones[0].id").value(1))
                .andExpect(jsonPath("$._embedded.notificaciones[0].leida").value(false))
                .andExpect(usuarioResumido("$._embedded.notificaciones[0].usuario", esperada.getUsuario()))
                .andExpect(jsonPath("$._embedded.notificaciones[0]._links.marcar-leida.href")
                        .value("http://localhost/api/notificaciones/1/leida"));

        verify(notificacionService).listarNotificacionesNoLeidas(1L);
    }
}