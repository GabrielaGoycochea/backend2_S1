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
    @DisplayName("Todas las operaciones de citas, mascotas y login tienen resumen, descripcion y respuestas")
    void operacionesAsignadas_tienenLaDocumentacionCompleta() {
        List<String> incompletas = new ArrayList<>();
        Iterator<String> rutas = api.path("paths").fieldNames();
        while (rutas.hasNext()) {
            String ruta = rutas.next();
            if (!(ruta.startsWith("/api/citas") || ruta.startsWith("/api/mascotas") || ruta.equals("/api/auth/login"))) {
                continue;
            }
            Iterator<String> claves = api.path("paths").path(ruta).fieldNames();
            while (claves.hasNext()) {
                String metodo = claves.next();
                JsonNode operacion = api.path("paths").path(ruta).path(metodo);
                boolean completa = !operacion.path("summary").asText().isBlank()
                        && !operacion.path("description").asText().isBlank()
                        && operacion.path("responses").size() >= 3;
                if (!completa) {
                    incompletas.add(metodo.toUpperCase() + " " + ruta);
                }
            }
        }
        assertTrue(incompletas.isEmpty(), "Operaciones con documentacion incompleta: " + incompletas);
    }

    @Test
    @DisplayName("El archivo openapi.json del repositorio lista las mismas operaciones que la API")
    void archivoOpenapiJson_coincideConLaApi() throws Exception {
        JsonNode exportado = mapper.readTree(Files.readString(Path.of("openapi.json")));

        assertEquals(operaciones(api), operaciones(exportado),
                "openapi.json esta desactualizado: vuelva a exportarlo desde http://localhost:8080/v3/api-docs");
    }
}
