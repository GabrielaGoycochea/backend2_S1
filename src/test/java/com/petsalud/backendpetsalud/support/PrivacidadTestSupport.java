package com.petsalud.backendpetsalud.support;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import org.springframework.test.web.servlet.ResultMatcher;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * Datos simulados y comprobaciones reutilizables de privacidad.
 * Verifica la minimizacion de datos en las respuestas HTTP.
 */
public final class PrivacidadTestSupport {

    private PrivacidadTestSupport() {
    }

    public static Usuario usuarioConDatos(Long id, String nombre, Rol rol) {
        return Usuario.builder()
                .id(id)
                .nombre(nombre)
                .apellido("Prueba")
                .email("usuario" + id + "@example.test")
                .telefono("+56912345678")
                .direccion("Direccion ficticia de prueba")
                .password("hash-simulado-de-prueba")
                .rol(rol)
                .build();
    }

    public static ResultMatcher usuarioResumido(String ruta, Usuario esperado) {
        return resultado -> {
            jsonPath(ruta).isMap().match(resultado);
            jsonPath(ruta + ".id").value(esperado.getId()).match(resultado);
            jsonPath(ruta + ".nombre").value(esperado.getNombre()).match(resultado);
            jsonPath(ruta + ".apellido").value(esperado.getApellido()).match(resultado);

            for (String campo : new String[]{
                    "email", "telefono", "direccion", "password", "rol"
            }) {
                jsonPath(ruta + "." + campo)
                        .doesNotHaveJsonPath()
                        .match(resultado);
            }
        };
    }
}
