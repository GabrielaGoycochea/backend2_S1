package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.*;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import java.util.List;
import java.util.Optional;
import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioConDatos;
import static com.petsalud.backendpetsalud.support.PrivacidadTestSupport.usuarioResumido;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("integration")
@WebMvcTest(ExpedienteMedicoController.class)
@Import({SecurityConfig.class, JwtRequestFilter.class, ActividadSospechosaService.class})
class ExpedienteMedicoControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private ExpedienteMedicoService expedienteMedicoService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;
    @MockBean private JwtUtil jwtUtil;

    private static final String API = "/api/expedientes";
    private static final String DATOS = "{\"descripcion\":\"Control\",\"diagnostico\":\"Salud estable\",\"tratamiento\":\"Seguimiento\"}";

    private ExpedienteMedico expediente(Long id) {
        Usuario propietario = usuarioConDatos(3L, "Ana", Rol.CLIENTE);
        Usuario veterinario = usuarioConDatos(2L, "Pedro", Rol.VETERINARIO);

        Mascota mascota = Mascota.builder()
                .id(1L)
                .nombre("Luna")
                .especie("Gato")
                .propietario(propietario)
                .build();

        return ExpedienteMedico.builder()
                .id(id)
                .descripcion("Control")
                .diagnostico("Salud estable")
                .tratamiento("Seguimiento")
                .mascota(mascota)
                .veterinario(veterinario)
                .build();
    }

    private ResultMatcher relacionesResumidas(String ruta, ExpedienteMedico esperado) {
        return resultado -> {
            jsonPath(ruta + ".mascota.id").value(esperado.getMascota().getId()).match(resultado);
            jsonPath(ruta + ".mascota.nombre").value(esperado.getMascota().getNombre()).match(resultado);
            usuarioResumido(ruta + ".mascota.propietario", esperado.getMascota().getPropietario()).match(resultado);
            usuarioResumido(ruta + ".veterinario", esperado.getVeterinario()).match(resultado);
        };
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void registroValido_responde200() throws Exception {
        ExpedienteMedico esperado = expediente(1L);
        when(expedienteMedicoService.agregarRegistro(eq(1L), eq(2L), any(ExpedienteMedico.class))).thenAnswer(i -> {
            ExpedienteMedico registro = i.getArgument(2);
            registro.setId(esperado.getId());
            registro.setMascota(esperado.getMascota());
            registro.setVeterinario(esperado.getVeterinario());
            return registro;
        });
        mvc.perform(post(API).param("mascotaId","1").param("veterinarioId","2").contentType(MediaType.APPLICATION_JSON).content(DATOS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.mascota.href").exists())
                .andExpect(jsonPath("$._links.expedientes-mascota.href").exists()).andExpect(jsonPath("$.descripcion").value("Control"))
                .andExpect(jsonPath("$.diagnostico").value("Salud estable")).andExpect(jsonPath("$.tratamiento").value("Seguimiento"))
                .andExpect(relacionesResumidas("$", esperado));
        verify(expedienteMedicoService).agregarRegistro(eq(1L), eq(2L), any(ExpedienteMedico.class));
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void descripcionVacia_responde400() throws Exception {
        mvc.perform(post(API).param("mascotaId","1").param("veterinarioId","2").contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"\"}")).andExpect(status().isBadRequest());
        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void consultarRegistroExistente_responde200() throws Exception {
        ExpedienteMedico esperado = expediente(1L);
        when(expedienteMedicoService.obtenerRegistroPorId(1L)).thenReturn(Optional.of(esperado));
        mvc.perform(get(API + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.mascota.href").exists())
                .andExpect(jsonPath("$._links.expedientes-mascota.href").exists())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.descripcion").value("Control"))
                .andExpect(jsonPath("$.diagnostico").value("Salud estable"))
                .andExpect(jsonPath("$.tratamiento").value("Seguimiento"))
                .andExpect(relacionesResumidas("$", esperado));
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void consultarRegistroInexistente_responde404() throws Exception {
        when(expedienteMedicoService.obtenerRegistroPorId(99L)).thenReturn(Optional.empty());
        mvc.perform(get(API + "/99")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Expediente medico no encontrado"));
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void listarExpedientesPorMascota_responde200() throws Exception {
        ExpedienteMedico esperado = expediente(10L);
        when(expedienteMedicoService.listarRegistrosPorMascota(1L)).thenReturn(List.of(esperado));
        mvc.perform(get(API + "/mascota/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedientes[0]._links.self.href").exists())
                .andExpect(jsonPath("$._embedded.expedientes[0]._links.mascota.href").exists())
                .andExpect(jsonPath("$._embedded.expedientes[0]._links.expedientes-mascota.href").exists())
                .andExpect(jsonPath("$._embedded.expedientes.length()").value(1))
                .andExpect(jsonPath("$._embedded.expedientes[0].id").value(10))
                .andExpect(relacionesResumidas("$._embedded.expedientes[0]", esperado));
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void clienteNoPuedeConsultarExpedientes() throws Exception {
        mvc.perform(get(API + "/1")).andExpect(status().isForbidden());
        mvc.perform(get(API + "/mascota/1")).andExpect(status().isForbidden());
        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void clienteNoPuedeRegistrarExpedientes() throws Exception {
        mvc.perform(post(API).param("mascotaId","1").param("veterinarioId","2").contentType(MediaType.APPLICATION_JSON).content(DATOS)).andExpect(status().isForbidden());
        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    void solicitudSinAutenticacion_responde401() throws Exception {
        mvc.perform(get(API + "/1")).andExpect(status().isUnauthorized());
        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("Un registro incompleto rechazado por el servicio responde 400")
    void agregarRegistro_incompleto_responde400() throws Exception {
        when(expedienteMedicoService.agregarRegistro(anyLong(), anyLong(), any()))
                .thenThrow(new IllegalArgumentException("El registro medico esta incompleto"));

        mvc.perform(post("/api/expedientes").param("mascotaId", "1").param("veterinarioId", "5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descripcion\":\"Control anual\"}"))
                .andExpect(status().isBadRequest());
        verify(expedienteMedicoService).agregarRegistro(eq(1L), eq(5L), any(ExpedienteMedico.class));
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void listadoGeneral_adminResponde200() throws Exception {
        ExpedienteMedico esperado = expediente(1L);
        when(expedienteMedicoService.listarTodosLosExpedientes())
                .thenReturn(List.of(esperado));

        mvc.perform(get(API).accept("application/hal+json"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/hal+json"))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/expedientes"))
                .andExpect(jsonPath("$._embedded.expedientes[0].id").value(1))
                .andExpect(jsonPath("$._embedded.expedientes[0]._links.self.href").value("http://localhost/api/expedientes/1"))
                .andExpect(relacionesResumidas("$._embedded.expedientes[0]", esperado));

        verify(expedienteMedicoService).listarTodosLosExpedientes();
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void listadoGeneral_clienteResponde403() throws Exception {
        mvc.perform(get(API)).andExpect(status().isForbidden());
        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void listadoGeneral_veterinarioResponde403() throws Exception {
        mvc.perform(get(API)).andExpect(status().isForbidden());
        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    void listadoGeneral_sinAutenticacionResponde401() throws Exception {
        mvc.perform(get(API)).andExpect(status().isUnauthorized());
        verifyNoInteractions(expedienteMedicoService);
    }
}
