package com.petsalud.backendpetsalud.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Semana 7: prueba de contrato de la documentacion OpenAPI.
 * Levanta la aplicacion (H2 en memoria) y consulta /v3/api-docs, el mismo JSON que alimenta a Swagger UI.
 * Comprueba que la documentacion siga completa y que el archivo openapi.json del repositorio no quede desactualizado.
 */
@Tag("integration")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:petsalud_openapi;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration-ms=900000",
        "jwt.issuer=PetSalud"
})
@AutoConfigureMockMvc
class OpenApiContratoIntegrationTest {

    private static final Set<String> METODOS_HTTP = Set.of("get", "put", "post", "delete", "patch", "head", "options", "trace");

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

    private JsonNode api;

    @BeforeEach
    void leerLaDocumentacionGenerada() throws Exception {
        String json = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        api = mapper.readTree(json);
    }

    private Set<String> operaciones(JsonNode documento) {
        Set<String> resultado = new TreeSet<>();
        Iterator<String> rutas = documento.path("paths").fieldNames();
        while (rutas.hasNext()) {
            String ruta = rutas.next();
            Iterator<String> claves = documento.path("paths").path(ruta).fieldNames();
            while (claves.hasNext()) {
                String clave = claves.next();
                if (METODOS_HTTP.contains(clave)) {
                    resultado.add(clave.toUpperCase() + " " + ruta);
                }
            }
        }
        return resultado;
    }

    @Test
    @DisplayName("La documentacion es publica y describe la API con su esquema JWT")
    void apiDocs_describeLaApiYSuEsquemaJwt() {
        assertTrue(api.path("openapi").asText().startsWith("3."));
        assertEquals("API REST PETSALUD", api.path("info").path("title").asText());
        assertEquals("bearer", api.path("components").path("securitySchemes").path("bearerAuth").path("scheme").asText());
    }

    @Test
    @DisplayName("El login esta documentado con sus respuestas 200, 400, 401 y 429")
    void login_estaDocumentadoConSusRespuestas() {
        JsonNode login = api.path("paths").path("/api/auth/login").path("post");

        assertFalse(login.path("summary").asText().isBlank());
        for (String codigo : List.of("200", "400", "401", "429")) {
            assertTrue(login.path("responses").has(codigo), "Falta la respuesta " + codigo + " del login");
        }
        assertEquals("Autenticacion", login.path("tags").path(0).asText());
    }

    @Test
    @DisplayName("Los errores 400 de citas y mascotas usan el esquema reutilizable ErrorRespuesta")
    void errores400_usanElEsquemaReutilizable() {
        JsonNode esquema = api.path("components").path("schemas").path("ErrorRespuesta");
        for (String campo : List.of("status", "error", "message", "campos")) {
            assertTrue(esquema.path("properties").has(campo), "ErrorRespuesta no define el campo " + campo);
        }

        for (String ruta : List.of("/api/citas", "/api/mascotas/propietario/{propietarioId}")) {
            String referencia = api.path("paths").path(ruta).path("post").path("responses").path("400")
                    .path("content").path("application/json").path("schema").path("$ref").asText();
            assertTrue(referencia.endsWith("/ErrorRespuesta"), "El 400 de POST " + ruta + " no usa ErrorRespuesta");
        }
    }

    @Test
    @DisplayName("Las seis entidades tienen documentacion completa y contratos HATEOAS")
    void operacionesAsignadas_tienenLaDocumentacionCompleta() {
        assertEquals(45, operaciones(api).size(), "Total de operaciones de la API");

        int documentadas = 0;
        int hateoas = 0;
        int sinContenido = 0;

        Iterator<String> rutas = api.path("paths").fieldNames();

        while (rutas.hasNext()) {
            String ruta = rutas.next();

            boolean login = ruta.equals("/api/auth/login");

            if (!login && !ruta.matches("/api/(citas|mascotas|expedientes|productos|ventas|recompensas)(/.*)?")) {
                continue;
            }

            Iterator<String> claves = api.path("paths").path(ruta).fieldNames();

            while (claves.hasNext()) {
                String metodo = claves.next();

                if (!METODOS_HTTP.contains(metodo)) continue;

                String contexto = metodo.toUpperCase() + " " + ruta;
                JsonNode operacion = api.path("paths").path(ruta).path(metodo);
                JsonNode respuestas = operacion.path("responses");

                assertFalse(operacion.path("summary").asText().isBlank(), contexto);
                assertFalse(operacion.path("description").asText().isBlank(), contexto);

                int minimo = 3;

                if (metodo.equals("get") && ruta.equals("/api/productos")) {
                    minimo = 1;
                } else if (metodo.equals("get") && ruta.equals("/api/productos/categoria")) {
                    minimo = 2;
                }

                assertTrue(respuestas.size() >= minimo, contexto);

                if (login) continue;

                documentadas++;

                if (metodo.equals("delete")) {
                    assertTrue(respuestas.has("204"), contexto);
                    assertTrue(respuestas.path("204").path("content").isEmpty(), contexto);
                    sinContenido++;
                    continue;
                }

                JsonNode contenido = respuestas.path("200").path("content");

                assertTrue(contenido.has("application/hal+json"), contexto);
                assertTrue(contenido.has("application/json"), contexto);
                assertFalse(contenido.has("*/*"), contexto);

                JsonNode esquema = contenido.path("application/hal+json").path("schema");

                assertEquals(esquema,
                        contenido.path("application/json").path("schema"), contexto);

                String entidad = ruta.split("/")[2];

                String tipo = switch (entidad) {
                    case "citas" -> "CitaRespuesta";
                    case "mascotas" -> "MascotaRespuesta";
                    case "expedientes" -> "ExpedienteMedicoRespuesta";
                    case "productos" -> "Producto";
                    case "ventas" -> "VentaRespuesta";
                    case "recompensas" -> "RecompensaRespuesta";
                    default -> throw new IllegalStateException(contexto);
                };

                boolean coleccion = metodo.equals("get") && !ruta.endsWith("/{id}");

                String referencia = "#/components/schemas/"
                        + (coleccion ? "CollectionModelEntityModel" : "EntityModel")
                        + tipo;

                assertEquals(referencia, esquema.path("$ref").asText(), contexto);

                JsonNode propiedades = api.at(referencia.substring(1)).path("properties");

                assertTrue(propiedades.has("_links"), contexto);

                if (coleccion) {
                    JsonNode elementos = propiedades.path("_embedded")
                            .path("properties").path(entidad);

                    assertEquals("array", elementos.path("type").asText(), contexto);
                    assertEquals("#/components/schemas/EntityModel" + tipo,
                            elementos.path("items").path("$ref").asText(), contexto);
                } else {
                    assertTrue(propiedades.has("id"), contexto);
                }

                hateoas++;
            }
        }

        assertEquals(33, documentadas);
        assertEquals(28, hateoas);
        assertEquals(5, sinContenido);
    }

    @Test
    @DisplayName("Semana 9: usuarios y notificaciones tienen documentacion completa y enlaces HATEOAS")
    void usuariosYNotificaciones_tienenDocumentacionYHateoas() {
        int operaciones = 0;
        int conEnlaces = 0;

        Iterator<String> rutas = api.path("paths").fieldNames();

        while (rutas.hasNext()) {
            String ruta = rutas.next();

            if (!ruta.matches("/api/(usuarios|notificaciones)(/.*)?")) continue;

            Iterator<String> claves = api.path("paths").path(ruta).fieldNames();

            while (claves.hasNext()) {
                String metodo = claves.next();

                if (!METODOS_HTTP.contains(metodo)) continue;

                String contexto = metodo.toUpperCase() + " " + ruta;
                JsonNode operacion = api.path("paths").path(ruta).path(metodo);

                assertFalse(operacion.path("summary").asText().isBlank(), contexto);
                assertFalse(operacion.path("description").asText().isBlank(), contexto);
                assertTrue(operacion.path("responses").size() >= 2, contexto);
                operaciones++;

                JsonNode contenido = operacion.path("responses").path("200").path("content");

                if (contenido.has("application/hal+json")) {
                    String referencia = contenido.path("application/hal+json").path("schema").path("$ref").asText();
                    assertTrue(api.at(referencia.substring(1)).path("properties").has("_links"), contexto);
                    conEnlaces++;
                }
            }
        }

        assertEquals(11, operaciones, "5 de usuarios y 6 de notificaciones");
        assertEquals(8, conEnlaces, "4 de usuarios y 4 de notificaciones con cuerpo HAL");
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    @DisplayName("El error 404 real de una mascota inexistente coincide con su esquema OpenAPI")
    void mascotaInexistente_respuesta404CoincideConOpenApi() throws Exception {
        JsonNode esquemaRespuesta = api.path("paths")
                .path("/api/mascotas/{id}")
                .path("get")
                .path("responses")
                .path("404")
                .path("content")
                .path("application/json")
                .path("schema");

        String referencia = esquemaRespuesta.path("$ref").asText();
        assertEquals("#/components/schemas/ErrorRespuesta", referencia);

        JsonNode esquema = api.at(referencia.substring(1));
        JsonNode propiedades = esquema.path("properties");

        String json = mvc.perform(get("/api/mascotas/{id}", Long.MAX_VALUE)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

        JsonNode respuesta = mapper.readTree(json);

        assertTrue(respuesta.isObject());
        assertEquals(3, respuesta.size());

        assertEquals("integer", propiedades.path("status").path("type").asText());
        assertTrue(respuesta.path("status").isIntegralNumber());
        assertEquals(404, respuesta.path("status").asInt());

        assertEquals("string", propiedades.path("error").path("type").asText());
        assertTrue(respuesta.path("error").isTextual());
        assertEquals("Not Found", respuesta.path("error").asText());

        assertEquals("string", propiedades.path("message").path("type").asText());
        assertTrue(respuesta.path("message").isTextual());
        assertEquals("Mascota no encontrada", respuesta.path("message").asText());

        Iterator<String> campos = respuesta.fieldNames();
        while (campos.hasNext()) {
            String campo = campos.next();
            assertTrue(propiedades.has(campo),
                    "Campo de error no documentado: " + campo);
        }

        for (JsonNode obligatorio : esquema.path("required")) {
            assertTrue(respuesta.hasNonNull(obligatorio.asText()),
                    "Falta el campo obligatorio: " + obligatorio.asText());
        }
    }

    @Test
    @DisplayName("El archivo openapi.json del repositorio lista las mismas operaciones que la API")
    void archivoOpenapiJson_coincideConLaApi() throws Exception {
        JsonNode exportado = mapper.readTree(Files.readString(Path.of("openapi.json")));

        assertEquals(operaciones(api), operaciones(exportado),
                "openapi.json esta desactualizado: vuelva a exportarlo desde http://localhost:8080/v3/api-docs");
    }
}
