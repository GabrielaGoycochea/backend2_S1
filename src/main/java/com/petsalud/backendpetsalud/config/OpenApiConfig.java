package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import java.util.List;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion de la documentacion OpenAPI de PETSALUD.
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "API REST PETSALUD",
        version = "1.0",
        description = "API REST para la gestion de mascotas, citas veterinarias y servicios de la clinica PetSalud."
    )
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "Token JWT obtenido mediante el endpoint de autenticacion."
)
public class OpenApiConfig {

    /**
     * Documenta los formatos JSON admitidos por las representaciones
     * HATEOAS, sin modificar la negociacion HTTP del servidor.
     */
    /**
     * Completa los ejemplos y metadatos documentales de las seis entidades.
     * Los ejemplos son ilustrativos y no modifican las respuestas reales.
     */
    @Bean
    public GlobalOpenApiCustomizer completarDocumentacionHateoas(
            com.fasterxml.jackson.databind.ObjectMapper mapper)
            throws com.fasterxml.jackson.core.JsonProcessingException {

        var ejemplos = mapper.readTree("""
            {
              "mascotas": {
                "id": 1,
                "nombre": "Max",
                "especie": "Canino",
                "raza": "Labrador",
                "fechaNacimiento": "2022-05-15",
                "sexo": "Macho",
                "propietario": {"id": 1, "nombre": "Ana", "apellido": "Prueba"},
                "_links": {
                  "self": {"href": "http://localhost:8080/api/mascotas/1"},
                  "citas-mascota": {"href": "http://localhost:8080/api/citas/mascota/1"},
                  "mascotas-propietario": {"href": "http://localhost:8080/api/mascotas/propietario/1"}
                }
              },
              "citas": {
                "id": 1,
                "fechaHora": "2026-12-20T10:30:00",
                "estado": "Agendada",
                "motivo": "Control veterinario",
                "mascota": {"id": 2, "nombre": "Luna", "especie": "Canino"},
                "veterinario": {"id": 2, "nombre": "Pedro", "apellido": "Prueba"},
                "_links": {
                  "self": {"href": "http://localhost:8080/api/citas/1"},
                  "mascota": {"href": "http://localhost:8080/api/mascotas/2"},
                  "citas-mascota": {"href": "http://localhost:8080/api/citas/mascota/2"},
                  "citas-veterinario": {"href": "http://localhost:8080/api/citas/veterinario/2"},
                  "expedientes-mascota": {"href": "http://localhost:8080/api/expedientes/mascota/2"}
                }
              },
              "expedientes": {
                "id": 1,
                "fecha": "2026-12-11T10:00:00",
                "descripcion": "Control veterinario",
                "diagnostico": "Paciente sano",
                "tratamiento": "Control preventivo",
                "mascota": {"id": 2, "nombre": "Luna", "especie": "Canino"},
                "veterinario": {"id": 2, "nombre": "Pedro", "apellido": "Prueba"},
                "_links": {
                  "self": {"href": "http://localhost:8080/api/expedientes/1"},
                  "mascota": {"href": "http://localhost:8080/api/mascotas/2"},
                  "expedientes-mascota": {"href": "http://localhost:8080/api/expedientes/mascota/2"},
                  "citas-mascota": {"href": "http://localhost:8080/api/citas/mascota/2"}
                }
              },
              "productos": {
                "id": 10,
                "nombre": "Collar",
                "descripcion": "Collar para mascotas",
                "precio": 5990,
                "stock": 3,
                "categoria": "Accesorios",
                "proveedor": {"id": 1, "nombre": "Proveedor de ejemplo"},
                "_links": {
                  "self": {"href": "http://localhost:8080/api/productos/10"},
                  "productos": {"href": "http://localhost:8080/api/productos"},
                  "productos-categoria": {"href": "http://localhost:8080/api/productos/categoria?categoria=Accesorios"}
                }
              },
              "ventas": {
                "id": 100,
                "fecha": "2026-12-11T11:00:00",
                "total": 5990,
                "usuario": {"id": 1, "nombre": "Ana", "apellido": "Prueba"},
                "productos": [
                  {"id": 10, "nombre": "Collar", "precio": 5990}
                ],
                "_links": {
                  "self": {"href": "http://localhost:8080/api/ventas/100"},
                  "ventas-usuario": {"href": "http://localhost:8080/api/ventas/usuario/1"},
                  "productos": {"href": "http://localhost:8080/api/productos"},
                  "producto": {"href": "http://localhost:8080/api/productos/10"}
                }
              },
              "recompensas": {
                "id": 1,
                "puntos": 100,
                "descripcion": "Puntos por compra",
                "fecha": "2026-12-11T11:00:00",
                "usuario": {"id": 1, "nombre": "Ana", "apellido": "Prueba"},
                "_links": {
                  "self": {"href": "http://localhost:8080/api/recompensas/1"},
                  "recompensas-usuario": {"href": "http://localhost:8080/api/recompensas/usuario/1"}
                }
              },
              "usuarios": {
                "id": 1,
                "email": "ana.prueba@petsalud.cl",
                "nombre": "Ana",
                "apellido": "Prueba",
                "telefono": "+56912345678",
                "direccion": "Av. Siempre Viva 123, Santiago",
                "rol": "CLIENTE",
                "_links": {
                  "self": {"href": "http://localhost:8080/api/usuarios/1"},
                  "actualizar": {"href": "http://localhost:8080/api/usuarios/1"},
                  "eliminar": {"href": "http://localhost:8080/api/usuarios/1"},
                  "usuarios": {"href": "http://localhost:8080/api/usuarios"}
                }
              },
              "notificaciones": {
                "id": 1,
                "mensaje": "Campana de vacunacion",
                "tipo": "Promocion",
                "fecha": "2026-12-11T10:00:00",
                "leida": false,
                "usuario": {"id": 1, "nombre": "Ana", "apellido": "Prueba"},
                "_links": {
                  "self": {"href": "http://localhost:8080/api/notificaciones/1"},
                  "marcar-leida": {"href": "http://localhost:8080/api/notificaciones/1/leida"},
                  "eliminar": {"href": "http://localhost:8080/api/notificaciones/1"},
                  "notificaciones-usuario": {"href": "http://localhost:8080/api/notificaciones/usuario/1"},
                  "no-leidas": {"href": "http://localhost:8080/api/notificaciones/usuario/1/no-leidas"}
                }
              }
            }
            """);

        var solicitudes = mapper.readTree("""
            {
              "mascotas": {
                "nombre": "Luna",
                "especie": "Canino",
                "raza": "Labrador",
                "fechaNacimiento": "2022-05-15",
                "sexo": "Hembra"
              },
              "productos": {
                "nombre": "Collar",
                "descripcion": "Collar para mascotas",
                "precio": 5990,
                "stock": 3,
                "categoria": "Accesorios"
              },
              "expedientes": {
                "descripcion": "Control veterinario",
                "diagnostico": "Paciente sano",
                "tratamiento": "Control preventivo"
              },
              "ventas": [10],
              "recompensas": {
                "puntos": 100,
                "descripcion": "Puntos por compra"
              },
              "notificaciones": {
                "mensaje": "Campana de vacunacion",
                "tipo": "Promocion"
              }
            }
            """);

        return openApi -> {
            var esquemas = openApi.getComponents().getSchemas();



            var mascota = esquemas.get("MascotaRespuesta");
            if (mascota != null) mascota.setNullable(true);

            openApi.getPaths().forEach((ruta, item) -> {
                String[] partes = ruta.split("/");

                if (partes.length < 3 || !ejemplos.has(partes[2])) return;

                String entidad = partes[2];

                item.readOperationsMap().forEach((metodo, op) -> {

                    String rutaEjemplo = ruta;
                    var consulta = new java.util.ArrayList<String>();

                    if (op.getParameters() != null) {
                        for (var parametro : op.getParameters()) {

                            String nombre = parametro.getName();

                            String descripcion = switch (nombre) {
                                case "id" -> "Identificador del recurso de " + entidad;
                                case "usuarioId" -> "Identificador del usuario";
                                case "mascotaId" -> "Identificador de la mascota";
                                case "veterinarioId" -> "Identificador del veterinario";
                                case "categoria" -> "Categoria de productos";
                                case "cantidad" -> "Umbral de existencias para consultar stock bajo";
                                default -> nombre;
                            };

                            Object ejemplo = switch (nombre) {
                                case "id" -> ejemplos.path(entidad).path("id").asLong();
                                case "usuarioId" -> 1L;
                                case "mascotaId", "veterinarioId" -> 2L;
                                case "categoria" -> "Accesorios";
                                case "cantidad" -> 5;
                                default -> null;
                            };

                            if (parametro.getDescription() == null
                                    || parametro.getDescription().isBlank()) {
                                parametro.setDescription(descripcion);
                            }

                            if (parametro.getExample() == null && ejemplo != null) {
                                parametro.setExample(ejemplo);
                            }

                            Object valor = parametro.getExample();

                            if (valor != null) {
                                if ("path".equals(parametro.getIn())) {
                                    rutaEjemplo = rutaEjemplo.replace(
                                            "{" + nombre + "}", valor.toString());
                                } else if ("query".equals(parametro.getIn())) {
                                    consulta.add(nombre + "=" + valor);
                                }
                            }
                        }
                    }

                    if (op.getRequestBody() != null && solicitudes.has(entidad)) {
                        var contenido = op.getRequestBody().getContent();

                        if (contenido != null) {
                            var medio = contenido.get("application/json");

                            if (medio != null && medio.getExample() == null
                                    && medio.getExamples() == null) {

                                medio.setExample(mapper.convertValue(
                                        solicitudes.get(entidad), Object.class));
                            }
                        }
                    }

                    if (op.getResponses() == null) return;

                    // Completar el esquema 403 omitido en el listado general.
                    if (ruta.equals("/api/expedientes")
                            && metodo.name().equals("GET")) {

                        var denegado = op.getResponses().get("403");

                        if (denegado != null && denegado.getContent() == null) {
                            denegado.setContent(new Content().addMediaType(
                                    "application/json",
                                    new io.swagger.v3.oas.models.media.MediaType()
                                            .schema(new Schema<>().$ref(
                                                    "#/components/schemas/ErrorAccesoDenegado"))));
                        }
                    }

                    var respuesta = op.getResponses().get("200");

                    if (respuesta == null || respuesta.getContent() == null) return;

                    String enlace = "http://localhost:8080" + rutaEjemplo;

                    if (!consulta.isEmpty()) {
                        enlace += "?" + String.join("&", consulta);
                    }

                    final String selfColeccion = enlace;

                    respuesta.getContent().values().forEach(medio -> {
                        if (medio.getSchema() == null) return;

                        String ref = medio.getSchema().get$ref();

                        if (ref == null || !ref.startsWith("#/components/schemas/")) return;

                        var recurso = ejemplos.get(entidad);

                        Object ejemplo;

                        if (ref.contains("/CollectionModelEntityModel")) {
                            ejemplo = java.util.Map.of(
                                    "_embedded", java.util.Map.of(
                                            entidad, java.util.List.of(
                                                    mapper.convertValue(recurso, Object.class))),
                                    "_links", java.util.Map.of(
                                            "self", java.util.Map.of("href", selfColeccion)));
                        } else if (ref.contains("/EntityModel")) {
                            if ("/api/usuarios/registro".equals(ruta) && "POST".equals(metodo.name())) {
                                var registro = mapper.convertValue(recurso, com.fasterxml.jackson.databind.node.ObjectNode.class);
                                registro.set("_links", mapper.valueToTree(java.util.Map.of("iniciar-sesion", java.util.Map.of("href", "http://localhost:8080/api/auth/login"))));
                                ejemplo = mapper.convertValue(registro, Object.class);
                            } else {
                                ejemplo = mapper.convertValue(recurso, Object.class);
                            }
                        } else {
                            return;
                        }

                        if (medio.getExample() == null && medio.getExamples() == null) {
                            medio.setExample(ejemplo);
                        }
                    });
                });
            });
        };
    }

    @Bean(name = org.springdoc.core.utils.Constants.LINKS_SCHEMA_CUSTOMISER)
    public GlobalOpenApiCustomizer linksSchemaCustomizer(
            org.springdoc.core.providers.HateoasHalProvider halProvider,
            org.springdoc.core.properties.SpringDocConfigProperties propiedades,
            org.springdoc.core.providers.ObjectMapperProvider mapperProvider) {

        if (!halProvider.isHalEnabled()) {
            return openApi -> {};
        }

        mapperProvider.jsonMapper().addMixIn(
                org.springframework.hateoas.RepresentationModel.class,
                org.springdoc.core.converters.RepresentationModelLinksOASMixin.class);

        var original = new org.springdoc.core.customizers.OpenApiHateoasLinksCustomizer(propiedades);

        return openApi -> {
            original.customise(openApi);

            var alternativas = new io.swagger.v3.oas.models.media.ComposedSchema();

            alternativas.addOneOfItem(
                    new Schema<>().$ref("#/components/schemas/Link"));

            alternativas.addOneOfItem(
                    new io.swagger.v3.oas.models.media.ArraySchema()
                            .items(new Schema<>().$ref("#/components/schemas/Link")));

            openApi.getComponents().getSchemas().get("Links")
                    .setAdditionalProperties(alternativas);
        };
    }

    @Bean
    public GlobalOpenApiCustomizer documentarFormatosHateoas() {
        return openApi -> {
            if (openApi.getPaths() == null) return;

            openApi.getPaths().values().forEach(ruta ->
                ruta.readOperations().forEach(operacion -> {
                    if (operacion.getResponses() == null) return;

                    var respuesta = operacion.getResponses().get("200");
                    if (respuesta == null || respuesta.getContent() == null) return;

                    var contenido = respuesta.getContent();
                    var medio = contenido.get("*/*");

                    if (medio == null || medio.getSchema() == null) return;

                    String referencia = medio.getSchema().get$ref();

                    if (referencia == null ||
                            !(referencia.startsWith("#/components/schemas/EntityModel")
                            || referencia.startsWith("#/components/schemas/CollectionModelEntityModel"))) {
                        return;
                    }

                    contenido.remove("*/*");
                    contenido.putIfAbsent("application/hal+json", medio);
                    contenido.putIfAbsent("application/json", medio);
                })
            );
        };
    }

    /**
     * Un producto puede no tener proveedor y la API responde "proveedor": null.
     * En OpenAPI 3.0 una referencia ($ref) no admite nullable a su lado, asi que
     * se envuelve en allOf para declararla opcional sin cambiar el esquema Proveedor.
     */
    @Bean
    public GlobalOpenApiCustomizer declararProveedorOpcional() {
        return openApi -> {
            if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) return;

            for (String nombre : List.of("Producto", "EntityModelProducto")) {
                Schema<?> esquema = openApi.getComponents().getSchemas().get(nombre);
                if (esquema == null || esquema.getProperties() == null) continue;

                Schema<?> proveedor = esquema.getProperties().get("proveedor");
                if (proveedor == null || proveedor.get$ref() == null) continue;

                Schema<?> opcional = new Schema<>();
                opcional.addAllOfItem(new Schema<>().$ref(proveedor.get$ref()));
                opcional.setNullable(true);
                esquema.getProperties().put("proveedor", opcional);
            }
        };
    }

    @Bean
    public GlobalOpenApiCustomizer adaptarPatronesUnicode() {
        return openApi -> {
            var componentes = openApi.getComponents();
            if (componentes != null) {
                if (componentes.getSchemas() != null)
                    componentes.getSchemas().values().forEach(this::revisarEsquema);
                if (componentes.getParameters() != null)
                    componentes.getParameters().values().forEach(this::revisarParametro);
                if (componentes.getRequestBodies() != null)
                    componentes.getRequestBodies().values().forEach(c -> revisarContenido(c.getContent()));
                if (componentes.getResponses() != null)
                    componentes.getResponses().values().forEach(this::revisarRespuesta);
            }
            if (openApi.getPaths() != null) {
                openApi.getPaths().values().forEach(ruta -> {
                    revisarParametros(ruta.getParameters());
                    ruta.readOperations().forEach(op -> {
                        revisarParametros(op.getParameters());
                        if (op.getRequestBody() != null)
                            revisarContenido(op.getRequestBody().getContent());
                        if (op.getResponses() != null)
                            op.getResponses().values().forEach(this::revisarRespuesta);
                    });
                });
            }
        };
    }

    private void revisarParametros(List<Parameter> parametros) {
        if (parametros != null) parametros.forEach(this::revisarParametro);
    }

    private void revisarParametro(Parameter parametro) {
        revisarEsquema(parametro.getSchema());
        revisarContenido(parametro.getContent());
    }

    private void revisarRespuesta(ApiResponse respuesta) {
        revisarContenido(respuesta.getContent());
    }

    private void revisarContenido(Content contenido) {
        if (contenido != null)
            contenido.values().forEach(medio -> revisarEsquema(medio.getSchema()));
    }

    private void revisarEsquema(Schema<?> esquema) {
        if (esquema == null) return;
        String patron = esquema.getPattern();
        if (patron != null && (patron.contains("\\p{") || patron.contains("\\P{"))) {
            String descripcion = esquema.getDescription();
            String nota = "Validacion Unicode aplicada por el servidor. Patron Java: `" + patron + "`." ;
            esquema.setDescription(descripcion == null || descripcion.isBlank() ? nota : descripcion + "\n\n" + nota);
            esquema.addExtension("x-java-pattern", patron);
            esquema.setPattern(null);
        }
        if (esquema.getProperties() != null)
            esquema.getProperties().values().forEach(this::revisarEsquema);
        revisarEsquema(esquema.getItems());
        if (esquema.getAdditionalProperties() instanceof Schema<?> adicional)
            revisarEsquema(adicional);
        if (esquema.getAllOf() != null) esquema.getAllOf().forEach(this::revisarEsquema);
        if (esquema.getAnyOf() != null) esquema.getAnyOf().forEach(this::revisarEsquema);
        if (esquema.getOneOf() != null) esquema.getOneOf().forEach(this::revisarEsquema);
    }
}
