package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.EstadoCita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.*;
import com.petsalud.backendpetsalud.service.CitaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioConDatos;
import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioResumido;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("integration")
@WebMvcTest(CitaController.class)
@Import({SecurityConfig.class, JwtRequestFilter.class, ActividadSospechosaService.class})
class CitaControllerTest {
    @Autowired private MockMvc mvc;
    @MockBean private CitaService citaService;
    @MockBean private AutorizacionService autorizacionService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;
    @MockBean private JwtUtil jwtUtil;

    private static final String API = "/api/citas";
    private static final LocalDateTime FECHA = LocalDateTime.of(2030,1,15,10,0);

    private Cita cita() {
        Usuario propietario = usuarioConDatos(3L, "Ana", Rol.CLIENTE);
        Usuario veterinario = usuarioConDatos(2L, "Pedro", Rol.VETERINARIO);

        Mascota mascota = Mascota.builder()
                .id(1L)
                .nombre("Luna")
                .especie("Gato")
                .propietario(propietario)
                .build();

        return Cita.builder()
                .id(1L)
                .fechaHora(FECHA)
                .estado(EstadoCita.AGENDADA)
                .motivo("Control")
                .mascota(mascota)
                .veterinario(veterinario)
                .build();
    }

    private ResultMatcher relacionesResumidas(String ruta, Cita esperada) {
        return resultado -> {
            jsonPath(ruta + ".mascota.id").value(esperada.getMascota().getId()).match(resultado);
            jsonPath(ruta + ".mascota.nombre").value(esperada.getMascota().getNombre()).match(resultado);
            usuarioResumido(ruta + ".mascota.propietario", esperada.getMascota().getPropietario()).match(resultado);
            usuarioResumido(ruta + ".veterinario", esperada.getVeterinario()).match(resultado);
            jsonPath(ruta + "._links.self.href").value("http://localhost/api/citas/" + esperada.getId()).match(resultado);
            jsonPath(ruta + "._links.mascota.href").value("http://localhost/api/mascotas/" + esperada.getMascota().getId()).match(resultado);
        };
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void agendarCita_responde200() throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(3L, "Ana", Rol.CLIENTE));
        Cita esperada = cita();
        when(citaService.agendarCita(1L,2L,FECHA,"Control")).thenReturn(esperada);
        mvc.perform(post(API).param("mascotaId","1").param("veterinarioId","2").param("fechaHora",FECHA.toString()).param("motivo","Control"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("Agendada")).andExpect(jsonPath("$.motivo").value("Control"))
                .andExpect(relacionesResumidas("$", esperada))
                .andExpect(jsonPath("$._links.cancelar.href").exists())
                .andExpect(jsonPath("$._links.actualizar-estado").doesNotHaveJsonPath())
                .andExpect(jsonPath("$._links.citas").doesNotHaveJsonPath());
        verify(citaService).agendarCita(1L,2L,FECHA,"Control");
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void consultarCitaExistente_responde200() throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(3L, "Ana", Rol.CLIENTE));
        Cita esperada = cita();
        when(citaService.obtenerCitaPorId(1L)).thenReturn(Optional.of(esperada));
        mvc.perform(get(API + "/1")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1))
                .andExpect(relacionesResumidas("$", esperada))
                .andExpect(jsonPath("$._links.cancelar.href").exists())
                .andExpect(jsonPath("$._links.actualizar-estado").doesNotHaveJsonPath())
                .andExpect(jsonPath("$._links.citas").doesNotHaveJsonPath())
                .andExpect(jsonPath("$._links.expedientes-mascota").doesNotHaveJsonPath());
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCita.class, names = {"CANCELADA", "COMPLETADA"})
    @WithMockUser(authorities = "CLIENTE")
    void citaQueNoEstaAgendada_noOfreceCancelar(EstadoCita estado) throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(3L, "Ana", Rol.CLIENTE));
        Cita esperada = cita();
        esperada.setEstado(estado);
        when(citaService.obtenerCitaPorId(1L)).thenReturn(Optional.of(esperada));
        mvc.perform(get(API + "/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value(estado.getTexto()))
                .andExpect(relacionesResumidas("$", esperada))
                .andExpect(jsonPath("$._links.citas-mascota.href").exists())
                .andExpect(jsonPath("$._links.cancelar").doesNotHaveJsonPath());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void consultarCitaInexistente_responde404() throws Exception {
        when(citaService.obtenerCitaPorId(99L)).thenReturn(Optional.empty());
        mvc.perform(get(API + "/99")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Cita no encontrada"));
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void actualizarEstado_responde200() throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(2L, "Pedro", Rol.VETERINARIO));
        Cita actualizada = cita();
        actualizada.setEstado(EstadoCita.COMPLETADA);
        when(citaService.actualizarEstadoCita(1L,"Completada")).thenReturn(actualizada);
        mvc.perform(put(API + "/1/estado").param("estado","Completada")).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("Completada"))
                .andExpect(relacionesResumidas("$", actualizada))
                .andExpect(jsonPath("$._links.actualizar-estado").doesNotHaveJsonPath())
                .andExpect(jsonPath("$._links.cancelar").doesNotHaveJsonPath())
                .andExpect(jsonPath("$._links.expedientes-mascota.href")
                        .value("http://localhost/api/expedientes/mascota/" + actualizada.getMascota().getId()));
        verify(citaService).actualizarEstadoCita(1L,"Completada");
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void estadoInvalido_responde400() throws Exception {
        when(citaService.actualizarEstadoCita(1L,"Inventado")).thenThrow(new IllegalArgumentException("Estado de cita invalido"));
        mvc.perform(put(API + "/1/estado").param("estado","Inventado")).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void clienteNoPuedeActualizarEstado() throws Exception {
        mvc.perform(put(API + "/1/estado").param("estado","Completada")).andExpect(status().isForbidden());
        verifyNoInteractions(citaService);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCita.class, names = {"AGENDADA", "CANCELADA"})
    @WithMockUser(authorities = "ADMIN")
    void cambiarEstadoDeCitaCompletada_responde400(EstadoCita destino) throws Exception {
        when(citaService.actualizarEstadoCita(1L, destino.getTexto()))
                .thenThrow(new IllegalArgumentException("Una cita completada no puede cambiar de estado"));
        mvc.perform(put(API + "/1/estado").param("estado", destino.getTexto()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Una cita completada no puede cambiar de estado"));
        verify(citaService).actualizarEstadoCita(1L, destino.getTexto());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void cancelarCitaCompletada_responde400() throws Exception {
        doThrow(new IllegalArgumentException("Una cita completada no puede cambiar de estado"))
                .when(citaService).cancelarCita(1L);
        mvc.perform(delete(API + "/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Una cita completada no puede cambiar de estado"));
        verify(citaService).cancelarCita(1L);
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void cancelarCita_responde204() throws Exception {
        mvc.perform(delete(API + "/1")).andExpect(status().isNoContent());
        verify(citaService).cancelarCita(1L);
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void listarCitasPorMascota_responde200() throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(3L, "Ana", Rol.CLIENTE));
        Cita esperada = cita();
        when(citaService.listarCitasPorMascota(1L)).thenReturn(List.of(esperada));
        mvc.perform(get(API + "/mascota/1")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.citas[0].id").value(1))
                .andExpect(relacionesResumidas("$._embedded.citas[0]", esperada));
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void listarCitasPorVeterinario_responde200() throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(2L, "Pedro", Rol.VETERINARIO));
        Cita esperada = cita();
        when(citaService.listarCitasPorVeterinario(2L)).thenReturn(List.of(esperada));
        mvc.perform(get(API + "/veterinario/2")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.citas[0].id").value(1))
                .andExpect(relacionesResumidas("$._embedded.citas[0]", esperada));
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void listarCitasEntreFechas_responde200() throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(1L, "Gerente", Rol.ADMIN));
        Cita esperada = cita();
        when(citaService.listarCitasEntreFechas(FECHA,FECHA.plusDays(1))).thenReturn(List.of(esperada));
        mvc.perform(get(API + "/entre-fechas").param("inicio",FECHA.toString()).param("fin",FECHA.plusDays(1).toString())).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.citas[0].id").value(1))
                .andExpect(relacionesResumidas("$._embedded.citas[0]", esperada));
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void clienteNoPuedeListarCitasPorVeterinario() throws Exception {
        mvc.perform(get(API + "/veterinario/2")).andExpect(status().isForbidden());
        verifyNoInteractions(citaService);
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void listarTodasLasCitas_adminResponde200ConHateoas() throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(1L, "Gerente", Rol.ADMIN));
        Cita esperada = cita();

        when(citaService.listarTodasLasCitas()).thenReturn(List.of(esperada));

        mvc.perform(get(API).accept("application/hal+json"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/hal+json"))
                .andExpect(jsonPath("$._embedded.citas.length()").value(1))
                .andExpect(jsonPath("$._embedded.citas[0].id").value(1))
                .andExpect(jsonPath("$._embedded.citas[0].estado").value("Agendada"))
                .andExpect(jsonPath("$._embedded.citas[0]._links.actualizar-estado.href").exists())
                .andExpect(jsonPath("$._embedded.citas[0]._links.self.href").value("http://localhost/api/citas/1"))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/citas"))
                .andExpect(relacionesResumidas("$._embedded.citas[0]", esperada));

        verify(citaService).listarTodasLasCitas();
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void listarTodasLasCitas_vaciaConservaEnlaceSelf() throws Exception {
        when(autorizacionService.obtenerUsuarioAutenticado()).thenReturn(usuarioConDatos(1L, "Gerente", Rol.ADMIN));
        when(citaService.listarTodasLasCitas()).thenReturn(List.of());

        mvc.perform(get(API).accept("application/hal+json"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/hal+json"))
                .andExpect(jsonPath("$._embedded").doesNotHaveJsonPath())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/citas"));

        verify(citaService).listarTodasLasCitas();
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void listarTodasLasCitas_clienteResponde403() throws Exception {
        mvc.perform(get(API)).andExpect(status().isForbidden());
        verifyNoInteractions(citaService);
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void listarTodasLasCitas_veterinarioResponde403() throws Exception {
        mvc.perform(get(API)).andExpect(status().isForbidden());
        verifyNoInteractions(citaService);
    }

    @Test
    void listarTodasLasCitas_sinAutenticacionResponde401() throws Exception {
        mvc.perform(get(API)).andExpect(status().isUnauthorized());
        verifyNoInteractions(citaService);
    }

}
