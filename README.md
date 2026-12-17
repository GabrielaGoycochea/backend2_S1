# Backend Clínica PetSalud

API REST con Spring Boot 3, Spring Security con autenticación JWT (stateless), JPA y MySQL.

> **Documentación histórica en GitHub.** Este paquete contiene el código vigente y su README. Los informes y evidencias de las semanas anteriores y las colecciones de Postman **no se incluyen en el ZIP**: están disponibles en el repositorio [GabrielaGoycochea/backend2_S1](https://github.com/GabrielaGoycochea/backend2_S1). Cada vez que este README menciona uno de esos archivos, lo enlaza con su dirección completa en GitHub.

| Material (no incluido en el ZIP) | Semana | Enlace |
|---|---|---|
| Colección Postman: autenticación y endpoints (35 solicitudes) | 2 | [PetSalud_Semana2.postman_collection.json](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/postman/PetSalud_Semana2.postman_collection.json) |
| Informe técnico de seguridad | 3 | [INFORME_SEMANA3.md](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/docs/semana3/INFORME_SEMANA3.md) |
| Evidencias de seguridad (capturas y log) | 3 | [docs/semana3/evidencias](https://github.com/GabrielaGoycochea/backend2_S1/tree/main/docs/semana3/evidencias) |
| Colección Postman: pruebas de amenazas | 3 | [PetSalud_Semana3_Amenazas.postman_collection.json](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/postman/PetSalud_Semana3_Amenazas.postman_collection.json) |
| Registro técnico de pruebas y cobertura | 4 | [Registro_Pruebas_Cobertura_S4.md](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/docs/semana4/Registro_Pruebas_Cobertura_S4.md) |

## Contenido

**Guía del proyecto**

1. [Requisitos](#1-requisitos)
2. [Configuración de la base de datos](#2-configuración-de-la-base-de-datos)
3. [Cómo ejecutar](#3-cómo-ejecutar)
4. [Usuarios de prueba](#4-usuarios-de-prueba-perfil-prueba)
5. [Roles y permisos](#5-roles-y-permisos)

**Pruebas y seguridad**

6. [Pruebas automatizadas](#6-pruebas-automatizadas)
7. [Pruebas manuales en Postman](#7-pruebas-manuales-en-postman)
8. [Monitoreo de actividad sospechosa](#8-monitoreo-de-actividad-sospechosa-semana-3)
9. [Limitaciones conocidas y mejoras planificadas](#9-limitaciones-conocidas-y-mejoras-planificadas)

**Historia del proyecto**

10. [Historial de entregas por semana (2 a 9)](#10-historial-de-entregas-por-semana)

## 1. Requisitos

| Herramienta | Detalle |
|---|---|
| JDK | 17 o 21 (recomendado). Ya que se utilizó una versión superior se configura Lombok en el `pom.xml` |
| MySQL | Servidor encendido y accesible |
| Postman | Para probar los endpoints |
| Maven | No se instala: el proyecto incluye el Maven Wrapper (`mvnw.cmd`) |

Para comprobar Java, ejecuta `java -version` en PowerShell o en la terminal de vscode.

## 2. Configuración de la base de datos

Editar `src/main/resources/application.properties`. Se configuran los datos de user y pw segun las variables de entornos de los participantes, al gestionar la base de datos de no existir se crea para trabajar.

```properties
spring.application.name=backendpetsalud
spring.datasource.url=jdbc:mysql://localhost:3307/petsalud_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect

jwt.secret=${JWT_SECRET}
jwt.expiration-ms=900000
jwt.issuer=PetSalud

login.max-attempts=5
login.lock-minutes=5

# Semana 3
jwt.audience=petsalud-api
logging.file.name=logs/petsalud.log
seguridad.monitor.max-solicitudes=200
seguridad.monitor.ventana-minutos=15
cors.allowed-origins=http://localhost:3000,http://localhost:5173
```

Los valores `${...}` no se escriben en el archivo: Spring los lee de las variables de entorno del equipo.

| Variable | Se usa en | Qué contiene |
|---|---|---|
| `${DB_USERNAME}` | `spring.datasource.username` | Usuario de MySQL |
| `${DB_PASSWORD}` | `spring.datasource.password` | Contraseña de MySQL |
| `${JWT_SECRET}` | `jwt.secret` | Clave de firma de los JWT (Base64, mínimo 32 bytes) |

- El proyecto está configurado con el puerto `3307`. Cámbialo (por ejemplo a `3306`) si tu MySQL usa otro.
- Las variables `${DB_USERNAME}`, `${DB_PASSWORD}` y `${JWT_SECRET}` deben existir como variables de entorno **antes de ejecutar la aplicación y en la misma terminal (o configuración de ejecución del IDE) desde donde se ejecuta**. Sin `${JWT_SECRET}` la aplicación no arranca.
- La duración del token se define en `jwt.expiration-ms` (por defecto 15 minutos) y el emisor en `jwt.issuer`.
- El bloqueo del login se configura con `login.max-attempts` (5 intentos) y `login.lock-minutes` (5 minutos).
- `createDatabaseIfNotExist=true` crea la base `petsalud_db` si no existe. Las tablas las crea Hibernate al iniciar.

## 3. Cómo ejecutar

1. Abre la terminal (powershell o vscode) en la carpeta del proyecto (la que contiene `mvnw.cmd`).
2. Configura primero las variables de entorno en esta misma terminal. Reemplaza `tu_clave_mysql` por tu contraseña local; se generará una clave JWT aleatoria de 32 bytes en Base64:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="tu_clave_mysql"
$b = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
$env:JWT_SECRET=[Convert]::ToBase64String($b)
```

3. Ejecuta con el perfil `prueba`, que crea los usuarios de prueba:

```powershell
.\mvnw.cmd clean spring-boot:run "-Dspring-boot.run.profiles=prueba"
```

- La primera vez tarda unos minutos porque descarga Maven y las dependencias.
- Está listo cuando aparece una línea como `Started BackendpetsaludApplication`.
- La API queda en `http://localhost:8080`.

Para detenerla, presiona `Ctrl + C` en la terminal.

### Si la aplicación no arranca

Si aparece un error de conexión a MySQL, verifica que el servidor esté encendido, que el puerto configurado (3307 o 3306, según el equipo) sea correcto y que las credenciales coincidan con las variables definidas en el paso 3.

## 4. Usuarios de prueba (perfil `prueba`)

Se crean automáticamente al iniciar, si no existen. La contraseña de los tres es `Petsalud2026!`.

| Usuario (email) | Rol | Equivale a |
|---|---|---|
| `admin@petsalud.cl` | ADMIN | Gerente |
| `vet@petsalud.cl` | VETERINARIO | Empleado |
| `cliente@petsalud.cl` | CLIENTE | Cliente |

## 5. Roles y permisos

| Quién | Rutas |
|---|---|
| Público | `POST /api/usuarios/registro`, `GET /api/productos` y `/api/productos/**` (excepto `stock-bajo`) |
| ADMIN (gerente) | `/api/usuarios/**`, crear/editar/borrar productos, `GET /api/ventas`, `GET /api/citas/entre-fechas`, crear y eliminar recompensas |
| VETERINARIO y ADMIN | `/api/expedientes/**`, `GET /api/productos/stock-bajo`, `GET /api/citas/veterinario/**`, `PUT /api/citas/*/estado` |
| Cliente autenticado | Solo **sus propios** datos: sus mascotas, sus citas, sus ventas, sus notificaciones y sus recompensas |
| VETERINARIO (empleado) | **Consulta** mascotas, expedientes y recompensas de los clientes; registra expedientes **a su propio nombre**; cambia el estado solo de **sus citas asignadas**. **No** modifica ni elimina mascotas, no consulta las ventas de los clientes ni gestiona citas de otros veterinarios |

La autorización tiene tres capas:

1. Las reglas por ruta y rol de `SecurityConfig`.
2. **Semana 3:** `@PreAuthorize` en cada método de los controladores, con las reglas de `ReglasAcceso` (`PUBLICO`, `AUTENTICADO`, `PERSONAL` y `GERENTE`). Si una ruta quedara mal configurada, la anotación igual bloquea al rol incorrecto. `PreAuthorizeTest` falla si algún endpoint queda sin regla.
3. La verificación de **propiedad** dentro de los servicios (`AutorizacionService`), que evita que un cliente cambie el id en la URL y vea datos ajenos (IDOR). Se aplica en mascotas, citas, ventas, notificaciones, recompensas y expedientes.

Desde la Semana 3, eliminar un expediente médico (`DELETE /api/expedientes/{id}`) es solo para ADMIN.

### Decisión de diseño: nombres de roles

Los nombres de los roles en el código no coinciden con los del negocio. Se mantuvieron por compatibilidad con los datos y los tokens ya existentes, y la equivalencia queda documentada aquí y en `ReglasAcceso`:

| Rol en el código | Rol en el negocio | Alcance |
|---|---|---|
| `CLIENTE` | Cliente | Solo sus propios recursos (mascotas, citas, ventas, notificaciones y recompensas) |
| `VETERINARIO` | Empleado | Atención de citas y expedientes; consulta de productos y de datos de clientes |
| `ADMIN` | Gerente | Gestión completa del sistema |

En `ReglasAcceso`, `PERSONAL` equivale a empleado o gerente y `GERENTE` equivale a `ADMIN`.

Si en el futuro se decide renombrar los roles, la migración controlada sería: (1) agregar los nombres nuevos al enum `Rol` y aceptar ambos temporalmente; (2) actualizar con SQL la columna `rol` de la tabla `usuarios`; (3) esperar a que expiren los tokens vigentes (duran 15 minutos) o invalidarlos; (4) actualizar `@PreAuthorize`, `SecurityConfig` y las pruebas, y retirar los nombres antiguos.

## 6. Pruebas automatizadas

### 6.1 Cómo ejecutarlas

Las pruebas que levantan el contexto de Spring (`BackendpetsaludApplicationTests` y el rollback de ventas) usan H2 en memoria, por lo que **no necesitan MySQL**, pero sí la variable `JWT_SECRET` en **Base64**; con un texto cualquiera fallan al crear `JwtUtil`. Para generar una clave local en PowerShell:

```powershell
$env:JWT_SECRET = [Convert]::ToBase64String([byte[]](1..48 | ForEach-Object { Get-Random -Maximum 256 }))
```

| Qué ejecutar | Comando |
|---|---|
| Suite completa con comprobación de cobertura (recomendado) | `.\mvnw.cmd clean verify` |
| Solo pruebas unitarias aisladas (Surefire) | `.\mvnw.cmd test` |
| Pruebas de seguridad e integración (incluidas en la suite completa) | `.\mvnw.cmd clean verify` |
| Pruebas unitarias de seguridad | `.\mvnw.cmd test "-Dtest=*SecurityTest,AutorizacionServiceTest,Jwt*Test,LoginAttemptServiceTest"` |
| Solo la Semana 4 (ventas y usuarios, sin contexto de Spring) | `.\mvnw.cmd test "-Dtest=VentaServiceImplTest,UsuarioServiceImplTest,UsuarioTest,VentaControllerTest"` |
| Solo la Semana 5 (unitarias con Mockito y validación de datos) | `.\mvnw.cmd test "-Dtest=CitaServiceImplTest,MascotaServiceImplTest,UsuarioServiceImplTest,UsuarioDatosValidosTest,MascotaRequestValidacionTest"` |

Después de ejecutar `clean verify`, el informe consolidado de cobertura queda en `target/site/jacoco/index.html`.

### 6.2 Cobertura con JaCoCo

`verify` ejecuta la regla `check` de JaCoCo (0.8.12): cada una de estas clases debe tener al menos **80 % de líneas cubiertas** y, si alguna baja de ese valor, el build falla.

| Clase | Incorporada en |
|---|---|
| `VentaServiceImpl`, `UsuarioServiceImpl` | Semana 4 |
| `CitaServiceImpl`, `MascotaServiceImpl` | Semana 5 |
| `UsuarioController`, `VentaController` | Semana 5 (capa web) |

La regla no implica que todo el proyecto alcance ese porcentaje: solo controla las clases listadas.

### 6.3 Integración continua

El flujo `.github/workflows/pruebas-backend.yml` (GitHub Actions) ejecuta `mvnw clean verify` en cada `push` y en cada pull request hacia `main` o hacia ramas que empiezan con `Semana` o `semana`. Genera un `JWT_SECRET` temporal en cada ejecución y publica como artefactos los reportes de JaCoCo, Surefire y Failsafe. Si una prueba falla o la cobertura baja de 80 %, el check queda en rojo.

### 6.4 Qué comprueba cada grupo de pruebas (por semana)

**Semana 3: seguridad**

| Clase | Qué comprueba |
|---|---|
| `PreAuthorizeTest` | Todos los endpoints tienen `@PreAuthorize` y los roles incorrectos reciben 403 sin llegar al servicio |
| `AmenazasComunesTest` | SQL Injection (login, registro, búsqueda e id), XSS (mascota, diagnóstico y motivo de cita), cabeceras de seguridad y CSRF (cookie sin Bearer, login sin sesión y CORS) |
| `InyeccionSqlRepositorioTest` | Cargas de inyección contra una base H2 real y que ningún repositorio use SQL nativo |
| `MonitoreoSeguridadTest` y `ActividadSospechosaServiceTest` | Los eventos de seguridad quedan registrados con IP y sin contraseñas ni tokens |
| `AuthLockoutTest` y `JwtUtilTest` (1 nueva cada una) | Cinco fallos desde una IP no bloquean al mismo usuario desde otra IP, y el JWT dura 15 minutos |

**Semana 4: ventas y usuarios**

| Clase de prueba | Qué comprueba |
|---|---|
| `VentaServiceImplTest` | Total de la venta, stock insuficiente o nulo (sin descontar stock de ningún producto), datos incompletos del usuario, roles permitidos y no permitidos, relación Venta-Usuario, Venta-Producto y Producto-Proveedor, y las consultas de ventas |
| `UsuarioServiceImplTest` | Registro (clave cifrada y rol `CLIENTE`), email repetido, actualización sin cambiar email ni clave, consulta, listado y eliminación |
| `UsuarioTest` | Construcción y comparación de la entidad `Usuario` |
| `VentaControllerTest` | Códigos HTTP y JSON del endpoint `/api/ventas` con el servicio simulado |

El metodo `realizarVenta()` de `VentaServiceImpl` utiliza `@Transactional` para revertir los cambios de stock si ocurre una excepcion durante la operacion. Antes de descontar existencias, comprueba que todos los productos tengan stock disponible, considerando `null` como stock no disponible.

La prueba de regresion `realizarVenta_segundoProductoSinStock_noDescuentaPrimero` comprueba que un producto sin stock impida descontar los anteriores. La prueba `realizarVenta_stockNulo_lanzaError` verifica el rechazo del stock nulo sin guardar descuentos ni ventas.

La prueba de integracion `VentaRollbackIntegrationTest`, mediante `errorAlGuardarVenta_revierteDescuentosEnBaseDeDatos`, utiliza una base H2 aislada y simula un fallo al guardar la venta. Se verifico que las existencias de los dos productos vuelven a sus valores iniciales (5 y 3). Esta comprobacion no necesita MySQL.

**Registro técnico de pruebas y cobertura**

El inventario detallado de las pruebas, sus escenarios, resultados y porcentajes de cobertura se encuentra en [Registro de pruebas y cobertura - Semana 4](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/docs/semana4/Registro_Pruebas_Cobertura_S4.md).

El documento consolida 19 pruebas unitarias de Venta, 11 de Usuario y 1 prueba de integracion de rollback con H2. Tambien incluye las mediciones historicas y finales de JaCoCo y las referencias a las evidencias. Estas 31 pruebas forman parte de la bateria completa de 133 pruebas aprobadas; el registro no las presenta a todas como nuevas.

**Semana 5: citas, usuarios y mascotas**

| Tipo | Clases | Qué comprueban |
|---|---|---|
| Unitarias (Mockito, sin base de datos) | `CitaServiceImplTest`, `MascotaServiceImplTest`, `UsuarioServiceImplTest` | Estado inicial `Agendada`, horario ocupado, propietario registrado, rol `VETERINARIO`, permisos por rol y el registro público con rol `CLIENTE` |
| Validación de datos (Bean Validation) | `UsuarioDatosValidosTest`, `MascotaRequestValidacionTest` | Email y nombre obligatorios y con formato válido; nombre y especie de la mascota válidos |
| Integración (JPA y H2, sin mocks de repositorio) | `CitaRepositoryDisponibilidadIntegrationTest`, `CitaAgendamientoIntegrationTest`, `MascotaRepositoryRelacionIntegrationTest`, `UsuarioRepositoryRestriccionesIntegrationTest` | Consulta real de disponibilidad, rechazo de una segunda cita en el mismo horario, lista de mascotas de un `CLIENTE` y restricciones de la base (rol obligatorio y email único) |
|Capa web (MockMvc con @WebMvcTest y standaloneSetup)| `UsuarioControllerTest`, `VentaControllerSeguridadTest`, `VentaControllerTest` | Verificación de respuestas HTTP y permisos de usuarios y ventas. Las pruebas con @WebMvcTest comprueban autorizaciones mediante Spring Security, mientras que standaloneSetup verifica respuestas del controlador con servicios simulados|
| Entidades | `RelacionesBidireccionalesTest` | `toString`, `equals` y `hashCode` sin recursión infinita en relaciones bidireccionales |


**Semana 6: pruebas funcionales, integracion y seguridad**

| Clase o grupo | Validacion |
|---|---|
| `EstadoCitaTest` | Estados permitidos, conversion JPA, contrato JSON y rechazo de valores invalidos |
| `CitaAgendamientoIntegrationTest` | Disponibilidad, cancelacion con historial, reagendamiento, concurrencia y reactivacion |
| `ExpedienteMedicoServiceImplSecurityTest` | Datos clinicos, relaciones, consultas, eliminacion, identidad y rol del veterinario |
| `MascotaServiceImplTest` y `MascotaRepositoryRelacionIntegrationTest` | Propietario registrado y persistencia de relaciones con citas y expedientes |
| `CitaControllerTest`, `MascotaControllerTest` y `ExpedienteMedicoControllerTest` | Respuestas HTTP, validacion de datos y restricciones de acceso con Spring Security |

**Semana 9 (EFT): regresión funcional y contrato transversal**

| Clase | Validación |
|---|---|
| `CitaServiceImplTest` | Protección del estado Completada, conservación del mismo estado y cancelación repetida sin eliminar el historial. |
| `CitaControllerTest` | Respuestas HTTP 400 ante transiciones no permitidas y enlaces HATEOAS condicionados por estado y permisos. |
| `OpenApiContratoIntegrationTest` | Validación transversal de las 45 operaciones, resumen y descripción obligatorios, esquemas HAL/JSON y respuestas HTTP 204 sin contenido. |

### 6.5 Evolución de la suite

| Semana | Pruebas automáticas | Resultado |
|---|---|---|
| 2 | 55 | Sin fallos |
| 3 | 97 | Sin fallos, errores ni omitidas; `BUILD SUCCESS` |
| 4 | 133 (36 adicionales) | `verify` con `BUILD SUCCESS` y `All coverage checks have been met`; líneas cubiertas: `VentaServiceImpl` 98,0 % (49/50) y `UsuarioServiceImpl` 100,0 % (19/19); ramas: 96,4 % y 100,0 % |
| 5 | 231 (98 adicionales) | 0 fallos, 0 errores y 0 omitidas; `verify` con `BUILD SUCCESS` y `All coverage checks have been met`. Líneas cubiertas: `CitaServiceImpl` 100 % (82/82), `MascotaServiceImpl` 100 % (33/33), `UsuarioServiceImpl` 100 % (19/19), `VentaServiceImpl` 98,0 % (49/50), `UsuarioController` 100 % (20/20) y `VentaController` 100 % (10/10). Ramas: 89 %, 75 %, 100 %, 96 % y sin ramas en los dos controladores |
| 6 | 295 (64 adicionales) | 184 unitarias y 111 de integracion; 0 fallos, errores y omisiones; BUILD SUCCESS y umbrales JaCoCo cumplidos. |
| 7 | 300 (5 adicionales) | 184 unitarias y 116 de integración; 0 fallos, errores y omisiones; BUILD SUCCESS y umbrales JaCoCo cumplidos. |
| 8 | 324 (24 adicionales) | 178 unitarias y 146 de integración; 0 fallos, errores y omisiones; BUILD SUCCESS y umbrales JaCoCo cumplidos. |
| 9 (EFT) | 332 (8 adicionales) | 183 unitarias y 149 de integración; 0 fallos, errores y omisiones; BUILD SUCCESS y umbrales JaCoCo cumplidos. |

## 7. Pruebas manuales en Postman

### Cómo configurar cada petición

1. Crea una petición nueva (**New → HTTP**) con el método y la URL indicados (De no funcionar localhost:8080, probar 127.0.0.1:8080)
2. Para autenticarte, primero haz login: `POST http://localhost:8080/api/auth/login` con Body → raw → JSON, por ejemplo `{"email": "{{correoPrueba}}", "password": "{{clavePrueba}}"}`. La respuesta trae `{"token": "..."}`.
3. En las demás peticiones, pestaña **Authorization**: tipo **Bearer Token** y pega el token (o usa una variable, ver más abajo). Para probar sin credenciales, deja el tipo en **No Auth**.
4. Para las peticiones POST con datos: pestaña **Body → raw → JSON**.
5. Presiona **Send** y revisa el código de estado (arriba a la derecha de la respuesta). Guarda una captura de cada prueba para el informe.

Se recomienda crear una **Collection** llamada "PetSalud" y guardar ahí las pruebas.

**Colección Postman disponible:** [PetSalud_Semana2.postman_collection.json](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/postman/PetSalud_Semana2.postman_collection.json) (en GitHub; descárgala con el botón **Download raw file** y luego impórtala desde Postman mediante **Import**) y contiene 35 solicitudes organizadas en 11 carpetas (`00` a `10`), correspondientes a autenticación JWT, controles sin autenticación, usuarios, mascotas, citas, expedientes, productos, ventas, notificaciones y recompensas, además de la carpeta `10 - Evidencias del informe` (Figuras 4, 8, 10, 11, 14 y 17).

La colección utiliza variables como `baseUrl`, `correoPrueba`, `clavePrueba`, `jwtToken` e identificadores de recursos. Las credenciales y los tokens no se incluyen en el archivo exportado; deben configurarse localmente. Primero se ejecuta el login para obtener un JWT y luego las solicitudes correspondientes. Algunas consultas requieren datos previamente existentes en MySQL.

Las solicitudes de las Figuras 18 y 19 permiten comprobar manualmente el rechazo de una firma JWT alterada y de un token vencido. Para la Figura 19 se requiere configurar temporalmente una vigencia de 60 segundos y reutilizar el mismo token antes y después de su expiración. No se ha validado una ejecución automática conjunta de las 35 solicitudes, por lo que deben comprobarse individualmente según sus requisitos.

### Uso del token JWT

La colección incluye la solicitud `01 - Login JWT`, ubicada en `00 - Autenticación JWT`.

Antes de ejecutarla, configura las variables de colección `correoPrueba` y `clavePrueba` con las credenciales del usuario de prueba correspondiente.

Al realizar un login exitoso, el script de Postman guarda automáticamente el JWT en la variable de colección `jwtToken`.

Las solicitudes protegidas utilizan **Authorization → Bearer Token** con el valor `{{jwtToken}}`.

Para comprobar permisos de otro rol, inicia sesión con las credenciales correspondientes y obtén un nuevo token. La vigencia normal es de 15 minutos.

Las pruebas de las Figuras 18 y 19 utilizan variables adicionales (`jwtTokenAlterado` y `jwtTokenFijo19`), descritas en sus solicitudes.

### Orden recomendado para reproducir las evidencias

Antes de comenzar, iniciar PETSALUD con la base de datos disponible, importar la colección y comprobar `baseUrl` (por defecto `http://localhost:8080`). Configurar localmente `correoPrueba` y `clavePrueba` con cuentas de prueba. Las contraseñas y tokens reales no se distribuyen con la colección. Si se necesitan usuarios de prueba, utilizar el perfil `prueba` documentado en este README.

1. **Figura 4:** registrar un usuario nuevo con el correo indicado en la solicitud. Se espera **200** y rol **CLIENTE**, aunque el cuerpo solicite ADMIN. Si el correo ya existe, elegir otro y actualizarlo también en la Figura 14.
2. **Figura 14:** repetir el registro utilizando exactamente el mismo correo de la Figura 4. Se espera **400** por correo duplicado.
3. **Figura 8:** consultar el catálogo de productos sin token. Se espera **200**.
4. **Figura 10:** configurar credenciales de un CLIENTE, ejecutar `01 - Login JWT` para actualizar `jwtToken` y probar la creación de producto. Se espera **403**.
5. **Figura 11:** cambiar las credenciales por las de un ADMIN, ejecutar nuevamente `01 - Login JWT` para reemplazar `jwtToken` y crear el producto. Se espera **200**; esta solicitud incorpora datos a la base.
6. **Figura 17:** configurar `correoPrueba` con una cuenta CLIENTE de pruebas y ejecutar una vez el login con clave incorrecta. Se espera **401**. Cinco intentos fallidos consecutivos pueden activar un bloqueo temporal de cinco minutos, por lo que no deben repetirse salvo para comprobar expresamente ese mecanismo.

Las Figuras 18 y 19 tienen instrucciones adicionales sobre firma alterada y expiración del JWT. Para repetir la Figura 19 desde cero, limpiar la variable `jwtTokenFijo19`, obtener un nuevo JWT con vigencia temporal de 60 segundos y ejecutar la solicitud antes y después del vencimiento. Restaurar posteriormente la vigencia normal de 15 minutos. Las 35 solicitudes no deben considerarse una secuencia automática de ejecución: requieren roles, datos y condiciones diferentes.

### Pruebas de seguridad

| # | Petición | Autenticación (Bearer Token del usuario indicado) | Resultado esperado |
|---|---|---|---|
| 1 | `GET http://localhost:8080/api/usuarios` | Ninguna | **401 Unauthorized** |
| 2 | `GET http://localhost:8080/api/usuarios` | `cliente@petsalud.cl` | **403 Forbidden** (rol insuficiente) |
| 3 | `GET http://localhost:8080/api/usuarios` | `admin@petsalud.cl` | **200 OK**, lista de usuarios **sin** el campo `password` |
| 4 | `POST http://localhost:8080/api/auth/login` con la contraseña de `admin@petsalud.cl` incorrecta | Ninguna | **401** ("Credenciales invalidas") y en la consola aparece `LOGIN_FALLIDO` con la IP y los fallos seguidos |
| 4a | `POST http://localhost:8080/api/auth/login` con clave incorrecta, **5 veces seguidas** (usa `cliente@petsalud.cl`) | Ninguna | Intentos 1 a 5: **401**. En el 5.º aparece `CUENTA_BLOQUEADA` en la consola y en `logs/petsalud.log` |
| 4b | `GET http://localhost:8080/api/usuarios` | Bearer Token del admin con un carácter alterado | **401** (firma inválida) |
| 4c | El mismo login (ahora **con la clave correcta**) inmediatamente después | Ninguna | **429 Too Many Requests**, con encabezado `Retry-After` y el mensaje de cuenta bloqueada |
| 4d | El mismo login con la clave correcta pasados **5 minutos** | Ninguna | **200 OK** con token (bloqueo terminado) |
| 5 | `GET http://localhost:8080/api/productos` | Ninguna | **200 OK** (el catálogo es público) |
| 6 | `POST http://localhost:8080/api/productos` | `cliente@petsalud.cl` | **403 Forbidden** |
| 7 | `POST http://localhost:8080/api/productos` | `admin@petsalud.cl` | **200 OK**, producto creado |
| 8 | `GET http://localhost:8080/api/expedientes/mascota/1` | `cliente@petsalud.cl` | **403 Forbidden** (solo personal) |
| 9 | `GET http://localhost:8080/api/expedientes/mascota/1` | `vet@petsalud.cl` | Autorizado: **200 OK** (lista vacía si no hay datos) |
| 10 | `GET http://localhost:8080/api/mascotas/{id}` de una mascota de **otro** cliente | `cliente@petsalud.cl` | **403 Forbidden** (no puede ver datos ajenos); con una mascota propia: **200** |
| 11 | `GET http://localhost:8080/api/ventas/usuario/{id}` con el id de **otro** usuario | `cliente@petsalud.cl` | **403 Forbidden**; con su propio id: **200** |
| 12 | `GET http://localhost:8080/api/recompensas/{id}` de otro cliente, y `DELETE http://localhost:8080/api/recompensas/{id}` | `cliente@petsalud.cl` | **403 Forbidden** en ambas (eliminar y crear recompensas es solo del ADMIN) |
| 13 | `GET http://localhost:8080/api/mascotas/{id}` de un cliente | `vet@petsalud.cl` | **200 OK**: el veterinario puede consultar para la atención clínica |
| 14 | `POST http://localhost:8080/api/expedientes?mascotaId={id}&veterinarioId={id de otro usuario}` | `vet@petsalud.cl` | **403 Forbidden**; con su **propio** `veterinarioId`: **200** |

> Para las pruebas 10 a 14 se necesitan datos: registra una mascota con `POST /api/mascotas/propietario/{idDelCliente}` y usa el id que devuelve. Para ver ids de usuarios, consulta `GET /api/usuarios` como `admin@petsalud.cl`.

Body de la prueba 7:

```json
{
  "nombre": "Alimento perro 15 kg",
  "descripcion": "Alimento premium",
  "precio": 24990,
  "stock": 20,
  "categoria": "Alimentos"
}
```

### Bloqueo por intentos fallidos (lockout)

Tras **5 intentos de login fallidos** con el mismo correo y desde la misma IP, esa combinación queda bloqueada **5 minutos**:

- Intentos 1 a 5 con clave incorrecta: **401 Unauthorized**.
- Desde el 6.º intento, durante el bloqueo, el login responde **429 Too Many Requests** (con `Retry-After` en segundos), aunque la clave sea correcta. Los intentos durante el bloqueo no lo extienden.
- Pasados los 5 minutos, la combinación de correo e IP queda desbloqueada. Un login correcto antes del 5.º fallo reinicia el contador, y los fallos más antiguos que 5 minutos no se acumulan.
- El bloqueo es por correo + IP (sin distinguir mayúsculas en el correo) y se guarda en memoria: se reinicia si se reinicia la aplicación.
- Para una demostración rápida, arranca con 1 minuto de bloqueo: `.\mvnw.cmd clean spring-boot:run "-Dspring-boot.run.profiles=prueba" "-Dspring-boot.run.arguments=--login.lock-minutes=1"`.
- Usa `cliente@petsalud.cl` para probar, para no bloquear la cuenta del admin que necesitas en las demás pruebas.

### Prueba de registro y escalada de privilegios

1. `POST http://localhost:8080/api/usuarios/registro`, sin autenticación (**No Auth**), con este body. Se envía `"rol": "ADMIN"` a propósito:

```json
{
  "email": "prueba@correo.cl",
  "password": "Clave1234",
  "nombre": "Prueba",
  "apellido": "Cliente",
  "telefono": "+56911112222",
  "direccion": "Santiago",
  "rol": "ADMIN"
}
```

2. Resultado esperado: **200 OK** y la respuesta muestra `"rol": "CLIENTE"` (el sistema ignora el rol enviado) y no incluye `password`.
3. Comprobación: haz login con `prueba@correo.cl` / `Clave1234` y usa el token en `GET http://localhost:8080/api/usuarios`: debe dar **403**, porque es CLIENTE.
4. Repetir el mismo registro devuelve **400 Bad Request** porque el email ya existe.

### Comprobar el cifrado de contraseñas en MySQL

```sql
USE petsalud_db;
SELECT email, password, rol FROM usuarios;
```

La columna `password` muestra un hash que empieza con `$2a$`, nunca el texto original.

### Colección de amenazas (Semana 3)

Descarga desde GitHub e importa [PetSalud_Semana3_Amenazas.postman_collection.json](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/postman/PetSalud_Semana3_Amenazas.postman_collection.json) (si ya estaba importada, elige **Replace**). Configura la variable `clavePrueba` con la clave del perfil `prueba` y ejecuta la colección completa con el **Collection Runner** (clic derecho > **Run collection**). La carpeta `00 - Preparación` deja todo listo sin ingresar valores a mano: inicia sesión con los tres roles (`tokenCliente`, `tokenVet` y `tokenAdmin`), obtiene los IDs de los usuarios y busca la mascota `MascotaPrueba` y su expediente de prueba; si no existen, los crea en la base. Cada solicitud trae una prueba con el código esperado.

En la primera ejecución se crean la mascota y el expediente (24 solicitudes, 35 pruebas). En las siguientes, las dos solicitudes de creación se omiten y no se duplican datos (31 pruebas).

| Carpeta | Solicitudes | Resultado esperado |
|---|---|---|
| 00 - Preparación | Logins por rol, IDs de usuarios, mascota y expediente de prueba (se crean solo si no existen) | 200 |
| 01 - SQL Injection | Login, registro, búsqueda por categoría e id de ruta con inyección | 401 en el login y 400 en el resto |
| 02 - XSS | Script o HTML en mascota, diagnóstico y motivo de cita; cabeceras de la respuesta | 400 y cabeceras `Content-Security-Policy`, `nosniff` y `DENY` |
| 03 - CSRF | Cookie sin Bearer, login sin `Set-Cookie` y preflight CORS desde otro sitio | 401, sin cookie y 403 |
| 04 - Roles con @PreAuthorize | Cliente envía notificación, veterinario elimina expediente, gerente envía notificación | 403, 403 y 200 |
| 05 - Monitoreo | JWT con la firma alterada | 401 y `JWT_INVALIDO` en el log |

### Documentación OpenAPI y Swagger (Semana 7)

La API incorpora Springdoc OpenAPI 2.6.0 y Swagger UI. Se documentaron los 12 endpoints asignados de mascotas y citas, incluyendo operaciones, parámetros, ejemplos, esquemas, respuestas HTTP y autenticación JWT. También se documentó `POST /api/auth/login`, el punto de partida para obtener el token.

Con la aplicación iniciada según la sección 3, están disponibles:

| Recurso | Dirección |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| Especificación OpenAPI JSON | http://localhost:8080/v3/api-docs |

#### Autenticación en Swagger UI

1. Iniciar sesión mediante `POST /api/auth/login` con un usuario de prueba.
2. Copiar el JWT obtenido.
3. En Swagger UI, seleccionar **Authorize** e ingresar el token sin el prefijo `Bearer`.
4. Seleccionar la operación, presionar **Try it out**, completar los datos y ejecutar mediante **Execute**.
5. Comprobar el código HTTP y el cuerpo de respuesta.

El acceso a la documentación es público, pero las operaciones protegidas mantienen las reglas de autenticación, roles y propiedad de los recursos.

#### Mantener la documentación al día

La documentación vive en las anotaciones de los controladores y de los DTO; el archivo `openapi.json` es solo una copia exportada. `OpenApiContratoIntegrationTest` recorre todas las operaciones de la API y falla si alguna pierde su resumen, descripción o las respuestas exigidas por el contrato; también verifica los esquemas HATEOAS de las ocho entidades. La misma clase de pruebas comprueba que `openapi.json` coincida con la API en sus rutas y métodos HTTP. Esa comparación no revisa el resto del contenido de la especificación (descripciones, parámetros, esquemas o ejemplos), por lo que `openapi.json` debe volver a exportarse cada vez que cambie la documentación. Para volver a exportarlo, con la aplicación iniciada:

```powershell
Invoke-WebRequest -Uri http://localhost:8080/v3/api-docs -OutFile openapi.json
```

Para ejecutar solo esa prueba (necesita H2, no MySQL): `.\mvnw.cmd verify "-Dit.test=OpenApiContratoIntegrationTest" "-Djacoco.skip=true"`.

#### Exportación e importación en Postman

Archivos disponibles en el repositorio:

- [Especificación OpenAPI JSON](openapi.json).
- [Colección Postman Semana 7](postman/PetSalud_Semana7_OpenAPI.postman_collection.json).
- [Colección de pruebas de contrato](postman/PetSalud_Semana7_Contrato.postman_collection.json).

La especificación contiene 28 rutas y 43 operaciones. Se documentaron detalladamente los 12 endpoints asignados de mascotas y citas, además del endpoint de autenticación.

La colección generada desde OpenAPI contiene 43 solicitudes y se distribuye en formato Postman Collection v2.1.

Para utilizarla:

1. Importar la colección mediante **Import** en Postman.
2. Verificar `baseUrl`, configurada inicialmente como `http://localhost:8080`.
3. Configurar localmente `emailPrueba` y `passwordPrueba` con las credenciales del usuario de prueba.
4. Ejecutar **POST Iniciar sesión**. Si la respuesta es 200, el script guarda automáticamente el JWT en `bearerToken`. Si el login falla, se elimina el token anterior.
5. Ejecutar la operación deseada, completando sus parámetros y cuerpo cuando corresponda. Los 12 endpoints protegidos de citas y mascotas utilizan automáticamente `bearerToken`.
6. Para cambiar de rol, modificar las credenciales y ejecutar nuevamente el login.

Las demás operaciones protegidas que aún no tienen documentado el esquema de seguridad requieren configurar su autorización en Postman.

Las variables `emailPrueba`, `passwordPrueba` y `bearerToken` se distribuyen vacías. `passwordPrueba` también se utiliza en la solicitud de registro de usuario.

Utilizar identificadores existentes y datos destinados exclusivamente a pruebas. Las 43 solicitudes no constituyen una secuencia automática de ejecución.

#### Validación automatizada del contrato con Postman

La colección `PetSalud_Semana7_Contrato.postman_collection.json` complementa las pruebas de integración de Maven. Consulta `/v3/api-docs` y contrasta los códigos HTTP y los cuerpos de respuesta con la especificación OpenAPI.

Para ejecutarla:

1. Iniciar el backend con el perfil `prueba`, utilizando una base de datos destinada a pruebas.
2. Importar la colección de contrato en Postman.
3. Verificar `baseUrl` y configurar localmente la variable `clave` con la contraseña de los usuarios del perfil `prueba`.
4. Ejecutar la colección completa en orden mediante Collection Runner.

La variable `clave` se distribuye vacía.

La validación realizada con Newman cubrió las 54 respuestas documentadas de citas, mascotas y autenticación, con 292 aserciones aprobadas y cero fallos.

Durante esta validación se detectaron seis atributos de Usuario y Mascota que admitían valores nulos, pero no estaban documentados como tales. Se incorporó `@Schema(nullable = true)` para corregir la especificación sin modificar el comportamiento de la API.

## 8. Monitoreo de actividad sospechosa (Semana 3)

`ActividadSospechosaService` escribe un evento por línea en el logger `SEGURIDAD`, en la consola y en `logs/petsalud.log`. Cada línea trae fecha, hora, IP, usuario, método y ruta. Nunca registra contraseñas ni tokens, y reemplaza los saltos de línea para que nadie pueda falsificar líneas del log.

| Evento | Cuándo |
|---|---|
| `LOGIN_OK` / `LOGIN_FALLIDO` | Login correcto o incorrecto (incluye fallos seguidos) |
| `CUENTA_BLOQUEADA` / `LOGIN_RECHAZADO_BLOQUEO` | Quinto fallo seguido / intento durante el bloqueo |
| `JWT_INVALIDO` | Token alterado, vencido, de otro emisor o audiencia |
| `SIN_AUTENTICACION` / `ACCESO_DENEGADO` | Respuestas 401 / 403 |
| `ENTRADA_RECHAZADA` | Datos que no pasan la validación (solo los nombres de los campos) |
| `OPERACION` | POST, PUT o DELETE exitoso, con el usuario que lo hizo |
| `RAFAGA_SOLICITUDES` | Más de 200 solicitudes desde una IP en 15 minutos |

Ejemplo real ([docs/semana3/evidencias/log-seguridad.txt](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/docs/semana3/evidencias/log-seguridad.txt)):

```text
WARN ACCESO_DENEGADO usuario=vet@petsalud.cl ip=127.0.0.1 DELETE /api/expedientes/1
WARN JWT_INVALIDO ip=127.0.0.1 GET /api/productos/stock-bajo motivo=SignatureException
WARN CUENTA_BLOQUEADA usuario=otro.cliente@petsalud.cl ip=127.0.0.1 minutos=5 motivo=posible_fuerza_bruta
```

## 9. Limitaciones conocidas y mejoras planificadas

- **CSRF desactivado:** la credencial viaja solo en el header `Authorization`, que el navegador no agrega por su cuenta, y la API no usa cookies ni sesión. Se complementa con CORS restringido a `cors.allowed-origins`. Si algún día el token se guarda en una cookie, hay que reactivar CSRF.
- **Citas (estado y permisos):** `EstadoCita` restringe los valores a Agendada, Cancelada y Completada, conservando su representacion en JSON y mediante el conversor JPA. Las citas son agendadas por el CLIENTE propietario o el ADMIN.
- **Citas (disponibilidad):** la disponibilidad compara la fecha y hora exactas; el modelo no registra la duración de una cita.
- **Citas (cancelacion):** desde la Semana 6, `cancelarCita()` conserva el registro con estado Cancelada y libera el horario. La reactivacion se rechaza si el horario esta ocupado. Desde la EFT, una cita Completada solo puede conservar su estado; las transiciones a Agendada o Cancelada mediante PUT y la cancelación mediante DELETE se rechazan con HTTP 400. La cancelación repetida de una cita Cancelada conserva su estado.
- **JWT sin revocación ni refresh:** un token es válido hasta que expira (15 minutos); no hay lista de tokens revocados ni token de refresco.
- **Bloqueo en memoria:** el contador de intentos fallidos no se comparte entre varias instancias ni sobrevive a un reinicio. La combinación de correo + IP reduce el riesgo de bloqueo provocado desde otra IP, pero un atacante puede distribuir intentos entre distintas IP. Detrás de un proxy, debe configurarse correctamente la identificación de la IP del cliente.
- **Monitoreo en memoria:** el conteo de solicitudes por IP también vive en memoria. En producción, el archivo `logs/petsalud.log` debería enviarse a un sistema de monitoreo (IDS/IPS o SIEM).
- **Proveedores:** existe la entidad `Proveedor` y su relación con `Producto`, pero no una API específica de gestión de proveedores ni generación automática de pedidos de reposición. La venta no exige que el producto tenga proveedor.
- **Pruebas manuales:** las verificaciones con Postman complementan las pruebas automatizadas, pero no se ha comprobado exhaustivamente el funcionamiento de todos los endpoints y escenarios posibles.

### Alcance funcional pendiente del caso PETSALUD

| Requerimiento | Alcance implementado | Funcionalidad pendiente |
|---|---|---|
| Inventario por sucursal | Gestión de productos, existencias, consulta de stock bajo y descuento de stock durante las ventas. | Gestión diferenciada de existencias por sucursal. |
| Pedidos a proveedores | Relación Producto-Proveedor y consulta de stock bajo. | Generación automática de pedidos de reposición. |
| Reportes | Registro y consulta de ventas, cantidades y totales. | Reportes estadísticos de demanda y tendencias de productos y servicios. |
| Recordatorios | Notificaciones generadas por el administrador, con consulta y control de lectura. | Generación automática de recordatorios de controles, vacunas y desparasitaciones. |
| Fidelización | Asignación de puntos y recompensas por el administrador y consulta por usuario. | Asignación automática vinculada a compras o servicios. |

Estas funcionalidades pendientes se reconocen como limitaciones de la versión entregada y no se presentan como implementadas.

### Mejoras planificadas

Como mejora futura, evaluar `@Version` en `Producto` y probar dos ventas simultaneas del ultimo producto. La concurrencia de citas ya se aborda mediante bloqueo pesimista y transacciones; se valido sobre H2 y queda pendiente su comprobacion en MySQL real.

## 10. Historial de entregas por semana

Resumen cronológico de lo que aportó cada entrega. El detalle de las pruebas está en la sección 6 y el material histórico (informes, evidencias y colecciones de Postman) en GitHub, según la tabla del inicio.

### Semana 2: base de la API

API REST con autenticación JWT, roles y servicios de usuarios, mascotas, citas, expedientes, productos, ventas, notificaciones y recompensas, con 55 pruebas automáticas y una colección de Postman de 35 solicitudes (ver sección 7).

### Semana 3 (rama `semana3-seguridad`): seguridad

| Criterio de la pauta | Qué se agregó | Dónde |
|---|---|---|
| 1 y 7. Análisis e informe | Amenazas, requerimientos, matriz de roles, estrategias, guía y explicación técnica | [INFORME_SEMANA3.md](https://github.com/GabrielaGoycochea/backend2_S1/blob/main/docs/semana3/INFORME_SEMANA3.md) |
| 2. Configuración | Monitoreo de actividad sospechosa con log en archivo, cabeceras de seguridad y CORS restringido | `ActividadSospechosaService`, `AuditoriaRequestFilter`, `SecurityConfig` |
| 3. JWT | El token incluye y exige la audiencia (`aud=petsalud-api`) además del emisor | `JwtUtil` |
| 4. Roles | `@PreAuthorize` en los 43 endpoints; eliminar expedientes queda solo para ADMIN | `ReglasAcceso`, controladores |
| 5. Amenazas | DTO validados (sin `<`, `>`, comillas ni asignación masiva) y pruebas de SQL Injection, XSS y CSRF | `dto/`, `AmenazasComunesTest`, `InyeccionSqlRepositorioTest`, colección Postman de la Semana 3 |
| 6. GitHub | Este README, el informe y las evidencias | [docs/semana3](https://github.com/GabrielaGoycochea/backend2_S1/tree/main/docs/semana3) |

Resultado: **97 pruebas automáticas sin fallos** (42 nuevas) y 23 pruebas manuales contra la API con base de datos real ([docs/semana3/evidencias](https://github.com/GabrielaGoycochea/backend2_S1/tree/main/docs/semana3/evidencias)).

### Semana 4 (rama `semana4-pruebas`): pruebas unitarias de ventas y usuarios

| Requerimiento | Qué se agregó | Dónde |
|---|---|---|
| Gestión de ventas | Solo se registra una venta si **todos** los productos tienen stock (un stock nulo cuenta como sin stock); el stock se descuenta únicamente cuando la venta completa es válida. El total es la suma de los precios | `VentaServiceImpl` |
| Validación de usuarios | El usuario titular de la venta debe tener nombre, apellido, email y dirección, y rol `ADMIN` o `CLIENTE` (un `VETERINARIO` recibe acceso denegado) | `VentaServiceImpl` |
| Relación Producto-Proveedor | Nueva entidad `Proveedor` y relación `@ManyToOne` desde `Producto` | `Proveedor`, `Producto` |
| Simulación de dependencias | Mockito reemplaza los repositorios y `AutorizacionService`; no se usa MySQL | `VentaServiceImplTest`, `UsuarioServiceImplTest` |
| Cobertura | JaCoCo genera el informe y `verify` falla si `VentaServiceImpl` o `UsuarioServiceImpl` bajan de 80 % de líneas | `pom.xml` |

Herramientas: JUnit 5, Mockito (ambas incluidas en `spring-boot-starter-test`, versiones administradas por Spring Boot) y JaCoCo 0.8.12.

### Semana 5: citas, usuarios y mascotas (ramas `Semana5-Backend2-gaby` y `Semana5_Monica_PruebasUnitarias`)

| Requerimiento | Qué se agregó | Dónde |
|---|---|---|
| Cita con estado inicial | Toda cita nueva queda con estado `Agendada` | `CitaServiceImpl` |
| Horario ocupado | No se agenda una cita si el veterinario ya tiene otra en esa misma fecha y hora (las canceladas no cuentan) | `CitaServiceImpl`, `CitaRepository` |
| Relación mascota-veterinario | La mascota debe tener propietario registrado (error claro en lugar de un error 500) y el usuario asignado debe tener rol `VETERINARIO` | `CitaServiceImpl`, `MascotaServiceImpl` |
| Datos del usuario | Email y nombre obligatorios y con formato válido; el registro público siempre asigna rol `CLIENTE`; la base de datos exige rol y email único | `UsuarioDatosValidosTest`, `UsuarioServiceImplTest`, `UsuarioRepositoryRestriccionesIntegrationTest` |
| Relación usuario-mascota | Un `CLIENTE` tiene su lista de mascotas guardada en la base; nombre y especie de la mascota válidos | `MascotaRepositoryRelacionIntegrationTest`, `MascotaRequestValidacionTest`, `MascotaServiceImplTest` |
| Cobertura | La regla de JaCoCo (80 % de líneas por clase) ahora incluye también `CitaServiceImpl` y `MascotaServiceImpl` | `pom.xml` |

### Semana 5: capa web y retroalimentación de la Semana 4 (rama `semana5-jorge-controladores`)

| Recomendación o hallazgo | Qué se agregó | Dónde |
|---|---|---|
| Pruebas de `UsuarioController` con `@WebMvcTest` | 16 pruebas con la seguridad real: registro (200 y 400), consultas (200, 404, 401 y 403), actualización (200, 400, 404 y 403) y eliminación (204 y 403) | `UsuarioControllerTest` |
| `VentaController` con pocas pruebas | 3 pruebas de endpoints y 4 de permisos (401, 403 por `@PreAuthorize`, 403 por la regla de la Semana 4 y 200) | `VentaControllerTest`, `VentaControllerSeguridadTest` |
| Controladores en la regla de JaCoCo | `UsuarioController` y `VentaController` (ambos en 100 % de líneas) | `pom.xml` |
| PUT de un usuario inexistente respondía 400 | Responde 404, igual que GET. `RecursoNoEncontradoException` extiende `IllegalArgumentException` y el manejador global la traduce a 404 | `RecursoNoEncontradoException`, `GlobalExceptionHandler`, `UsuarioServiceImpl` |
| `StackOverflowError` en `toString` y `hashCode` de usuarios con mascotas (Lombok `@Data` en relaciones bidireccionales) | Listas inversas fuera de `toString`, `equals` y `hashCode`; la contraseña tampoco aparece en `toString` | `Usuario`, `Mascota`, `RelacionesBidireccionalesTest` |
| Integración continua | GitHub Actions ejecuta `mvnw verify` en cada push y pull request y publica los reportes | `.github/workflows/pruebas-backend.yml` |

### Semana 6: pruebas unitarias e integracion

Aportes de la rama `Semana6_Monica_PruebasUnitarias`:

- Separacion de pruebas unitarias mediante Surefire y de integracion mediante Failsafe, utilizando `@Tag("integration")`.
- Aplicacion de TDD: fase RED y GREEN para corregir la eliminacion del historial al cancelar citas.
- Implementacion de `EstadoCita` con compatibilidad de representacion JPA y JSON.
- Bloqueo pesimista y transacciones para prevenir reservas simultaneas y reactivaciones en horarios ocupados.
- Validacion del rol VETERINARIO al registrar expedientes medicos.
- Ampliacion de pruebas funcionales, relaciones JPA y seguridad HTTP de citas, mascotas y expedientes.

#### Resultados parciales de Monica verificados el 28 de noviembre de 2026

| Clase | Instrucciones | Lineas | Ramas |
|---|---:|---:|---:|
| CitaServiceImpl | 97.75 % | 98.94 % | 85.14 % |
| ExpedienteMedicoServiceImpl | 100 % | 100 % | 100 % |
| MascotaServiceImpl | 100 % | 100 % | 100 % |
| VentaServiceImpl | 95.50 % | 98.00 % | 96.43 % |
| UsuarioServiceImpl | 100 % | 100 % | 100 % |
| CitaController | 100 % | 100 % | N/A |
| ExpedienteMedicoController | 100 % | 100 % | N/A |
| MascotaController | 100 % | 100 % | N/A |
| VentaController | 100 % | 100 % | N/A |
| UsuarioController | 100 % | 100 % | N/A |
| AuthController | 92.52 % | 93.55 % | 66.67 % |

Resultado local: **274 pruebas aprobadas**, sin fallos, errores ni omisiones. Cobertura general: 81.32 % de lineas (640 de 787).

Las pruebas de integracion utilizan H2; las pruebas HTTP utilizan MockMvc y servicios simulados. La validacion de concurrencia en MySQL real queda pendiente.

### Semana 6: falso negativo en ventas (rama `semana6-jorge-ventas`)

`VentaServiceImpl` tenía 98 % de líneas y 96 % de ramas cubiertas, y aun así tenía dos defectos que ninguna prueba detectaba. Aparecieron al ejecutar el servicio contra H2, sin mocks. Las 6 pruebas que describen los defectos se vieron fallar con el código anterior antes de corregirlo.

| Hallazgo | Por qué no fallaba ninguna prueba | Corrección |
|---|---|---|
| Comprar dos veces el mismo producto (`[10, 10]`) respondía "Algunos productos no fueron encontrados" | `findAllById` devuelve un producto por ID, pero en `VentaServiceImplTest` el mock devolvía lo que la prueba le indicaba | Cada ID repetido es una unidad: se valida y descuenta el stock y el total se calcula por unidades |
| Se guardaba una venta sin productos con total 0 | No había caso con lista vacía | La lista vacía o nula responde 400 |

Pruebas: 5 nuevas en `VentaServiceImplTest` (4 de los defectos, con el mock imitando a JPA, y 1 que protege la validación de productos inexistentes) y 2 en `VentaUnidadesIntegrationTest` (`@Tag("integration")`, H2). `VentaServiceImpl` queda con 65 de 65 líneas. Resultado local con la rama de Mónica como base: **281 pruebas** (175 unitarias y 106 de integración), sin fallos, y umbrales de JaCoCo cumplidos.

### Semana 6: resultados consolidados del equipo

Version grupal validada localmente el 29 de noviembre de 2026 mediante `.\mvnw.cmd clean verify`.

- Monica: separacion de pruebas, TDD de cancelacion, enum compatible con JPA y JSON, concurrencia mediante bloqueo pesimista, pruebas funcionales y HTTP.
- Gabriela: validacion de expedientes completos, pruebas unitarias complementarias de citas y expedientes, consistencia de mascotas y prueba HTTP de registros incompletos.
- Jorge: correccion de ventas vacias y unidades repetidas, con cinco pruebas unitarias y dos de integracion.
- Ajustes de integracion: rechazo de identificadores nulos en ventas y autenticacion JWT parametrizada para CLIENTE, VETERINARIO y ADMIN.

Documentacion de los ciclos originales de TDD y su contextualizacion grupal: [TDD Semana 6](docs/semana6/TDD_ciclos.md).

#### Resultados finales

| Tipo de prueba | Ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Unitarias - Surefire | 184 | 0 | 0 | 0 |
| Integracion - Failsafe | 111 | 0 | 0 | 0 |
| **Total** | **295** | **0** | **0** | **0** |

**BUILD SUCCESS. All coverage checks have been met.**

#### Cobertura consolidada


| Clase | Instrucciones | Lineas | Ramas |
|---|---:|---:|---:|
| CitaServiceImpl | 97.75 % | 98.94 % | 86.49 % |
| ExpedienteMedicoServiceImpl | 100.00 % | 100.00 % | 100.00 % |
| MascotaServiceImpl | 100.00 % | 100.00 % | 100.00 % |
| VentaServiceImpl | 98.46 % | 100.00 % | 100.00 % |
| UsuarioServiceImpl | 100.00 % | 100.00 % | 100.00 % |
| CitaController | 100.00 % | 100.00 % | N/A |
| ExpedienteMedicoController | 100.00 % | 100.00 % | N/A |
| MascotaController | 100.00 % | 100.00 % | N/A |
| VentaController | 100.00 % | 100.00 % | N/A |
| UsuarioController | 100.00 % | 100.00 % | N/A |
| AuthController | 92.52 % | 93.55 % | 66.67 % |

Cobertura general: instrucciones 83.20 %, lineas 82.06 % y ramas 79.37 %.

#### Autenticacion y autorizacion

JwtLoginFlowTest comprueba el inicio de sesion con correo y clave, la generacion y validacion de JWT y el acceso protegido: CLIENTE obtiene 403; VETERINARIO y ADMIN obtienen 200. Los tres roles inician sesion correctamente. Se utiliza Spring Security real con usuarios simulados mediante Mockito.

#### Alcance y limitaciones

Las pruebas de persistencia y concurrencia se ejecutan sobre H2. Las pruebas HTTP utilizan MockMvc. Queda pendiente validar la concurrencia sobre MySQL real y evaluar el control de concurrencia de ventas mediante @Version. El umbral automatico de JaCoCo corresponde a las clases configuradas en pom.xml, no a la totalidad del proyecto.

### Semana 7: documentación OpenAPI y Swagger

Implementación grupal de la Semana 7:

| Requerimiento | Implementación |
|---|---|
| Configuración de OpenAPI | Springdoc OpenAPI 2.6.0 en `pom.xml` y configuración general en `OpenApiConfig` |
| Documentación de mascotas | Cinco endpoints documentados en `MascotaController` y esquemas en `MascotaRequest` |
| Documentación de citas | Siete endpoints documentados en `CitaController` |
| Seguridad | Esquema JWT `bearerAuth` y acceso a la documentación mediante `SecurityConfig`, conservando las reglas de autorización existentes |
| Documentación del login | `POST /api/auth/login` con ejemplo de solicitud y respuestas 200, 400, 401 y 429 (con el header `Retry-After`) |
| Esquema de errores reutilizable | `ErrorRespuesta` en `components`, usado por los errores 400 de citas, mascotas y login |
| Prueba de contrato | `OpenApiContratoIntegrationTest` (5 pruebas de integración): la documentación se publica y declara el esquema JWT; el login, las citas y las mascotas conservan resumen, descripción y respuestas; los errores 400 usan `ErrorRespuesta`; y las rutas y los métodos HTTP de `openapi.json` coinciden con los de la API (no se compara el resto del contenido) |
| Validación en Swagger UI | 12 de 12 endpoints asignados comprobados |
| Exportación OpenAPI | Archivo `openapi.json` |
| Validación en Postman | Importación de OpenAPI, comprobación de los 12 endpoints asignados y autenticación automática mediante JWT |
| Consistencia de esquemas | Seis atributos opcionales de Usuario y Mascota documentados con `nullable = true` |
| Validación funcional del contrato | Colección de contrato ejecutada con Newman: 54 de 54 respuestas documentadas comprobadas, 292 aserciones y cero fallos |

#### Pruebas de regresión

Validación local del 6 de diciembre de 2026 mediante `.\mvnw.cmd clean verify`, sobre la versión consolidada de la Semana 7.

| Tipo de prueba | Ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Unitarias - Surefire | 184 | 0 | 0 | 0 |
| Integración - Failsafe | 116 | 0 | 0 | 0 |
| **Total** | **300** | **0** | **0** | **0** |

**BUILD SUCCESS. All coverage checks have been met.**

#### Cobertura de líneas

| Clase | Cobertura | Mínimo exigido |
|---|---:|---:|
| VentaServiceImpl | 100 % | 80 % |
| UsuarioServiceImpl | 100 % | 80 % |
| CitaServiceImpl | 98.94 % | 80 % |
| MascotaServiceImpl | 100 % | 80 % |
| UsuarioController | 100 % | 80 % |
| VentaController | 100 % | 80 % |

Cobertura general: 82,48 % de instrucciones, 82,53 % de líneas y 78,05 % de ramas, sobre 47 clases analizadas. La regla del 80 % se aplica solo a las seis clases de la tabla, no al total del proyecto, y todas la cumplen.

Se mantienen todas las pruebas automatizadas de las semanas anteriores, las reglas de cobertura y la integración continua. A las 295 pruebas previas se suman las 5 pruebas de contrato: 300 en total.

### Semana 8: HATEOAS y documentación avanzada con OpenAPI

Implementación consolidada del Grupo 2: Mónica Figueroa, Gabriela Goycochea y Jorge Guillén.

Se mantiene la arquitectura Spring Boot por capas, los mecanismos de autenticación JWT, las reglas de autorización y las funcionalidades desarrolladas durante las semanas anteriores.

#### Implementación y alcance

| Requerimiento | Implementación |
|---|---|
| Dependencias | springdoc-openapi-starter-webmvc-ui 2.6.0 y spring-boot-starter-hateoas |
| Contrato OpenAPI | OpenAPI 3.0.1, 28 rutas y 45 operaciones |
| Documentación detallada | 33 operaciones de las seis entidades solicitadas, más el login |
| HATEOAS | 28 operaciones con EntityModel o CollectionModel |
| Formatos de respuesta | application/hal+json y application/json |
| Seguridad | JWT, autorización por roles y propiedad de recursos |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Contrato exportado | openapi.json, generado desde /v3/api-docs |

| Entidad | Operaciones documentadas | Operaciones HATEOAS |
|---|---:|---:|
| Mascota | 5 | 4 |
| Cita | 8 | 7 |
| Expediente médico | 5 | 4 |
| Producto | 7 | 6 |
| Venta | 4 | 4 |
| Recompensa | 4 | 3 |
| **Total** | **33** | **28** |

Las cinco operaciones DELETE devuelven HTTP 204 sin cuerpo.

#### Retroalimentación de la Semana 7

- Se incorporó RecursoNoEncontradoException para distinguir recursos inexistentes (HTTP 404) de solicitudes inválidas (HTTP 400).
- GlobalExceptionHandler utiliza respuestas tipadas mediante ErrorRespuesta.
- OpenApiContratoIntegrationTest comprueba la respuesta HTTP 404 real y su correspondencia con el esquema documentado.
- Los DTO de respuesta y UsuarioResumen evitan exponer datos personales innecesarios en los recursos relacionados.
- Se mantiene la autorización existente y se documentan los errores correspondientes.

#### Enlaces HATEOAS

| Recurso | Relaciones disponibles según permisos y datos |
|---|---|
| Cita | self, mascota, citas-mascota, citas-veterinario, actualizar-estado, cancelar, citas y expedientes-mascota |
| Mascota | self, citas-mascota, mascotas-propietario |
| Expediente médico | self, mascota, expedientes-mascota, citas-mascota |
| Producto | self, productos, productos-categoria |
| Venta | self, ventas-usuario, productos y producto |
| Recompensa | self, recompensas-usuario |

Los enlaces se construyen dinámicamente mediante linkTo y methodOn. Los listados utilizan CollectionModel con enlace self y withFallbackType para conservar información del tipo de recurso. En colecciones vacías, HAL puede omitir _embedded.

El enlace expedientes-mascota de una cita se ofrece exclusivamente a ADMIN y VETERINARIO. El enlace cancelar se presenta únicamente cuando la cita está Agendada y el usuario tiene autorización. Venta genera un enlace producto por cada producto distinto.

OpenApiConfig documenta el esquema Links, que admite enlaces individuales o listas, y proporciona ejemplos de solicitudes, respuestas y enlaces para las seis entidades. Los ejemplos son ilustrativos; los enlaces efectivos dependen del rol y de los datos de cada recurso.

Se documentaron también los campos anulables de Producto y Recompensa, incluyendo la referencia al proveedor.

#### Resultados consolidados de pruebas

Validación local realizada el 13 de diciembre de 2026 mediante Maven Wrapper sobre la versión integrada de los tres integrantes.

| Tipo de prueba | Ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Unitarias - Surefire | 178 | 0 | 0 | 0 |
| Integración - Failsafe | 146 | 0 | 0 | 0 |
| **Total** | **324** | **0** | **0** | **0** |

**BUILD SUCCESS. All coverage checks have been met.**

Las pruebas de persistencia se ejecutan sobre H2 y las pruebas HTTP automatizadas utilizan MockMvc. La aplicación integrada también se ejecutó con MySQL para validar el contrato y las respuestas reales mediante Swagger UI y Postman.

#### Cobertura JaCoCo

| Clase | Cobertura de líneas | Mínimo exigido |
|---|---:|---:|
| VentaServiceImpl | 100 % | 80 % |
| UsuarioServiceImpl | 100 % | 80 % |
| CitaServiceImpl | 96,20 % | 80 % |
| MascotaServiceImpl | 100 % | 80 % |
| UsuarioController | 100 % | 80 % |
| VentaController | 100 % | 80 % |

Cobertura general sobre 55 clases analizadas:

| Indicador | Semana 7 | Semana 8 |
|---|---:|---:|
| Líneas | 82,53 % | 88,32 % |
| Instrucciones | 82,48 % | 89,02 % |
| Ramas | 78,05 % | 75,15 % |

Las seis clases sujetas al umbral obligatorio cumplen el mínimo del 80 % y superan la meta interna del 95 % de cobertura de líneas. El umbral obligatorio no se aplica a la cobertura global.

#### Validación del contrato OpenAPI

Se comparó estructuralmente el archivo openapi.json con el contrato publicado por la aplicación integrada en /v3/api-docs.

Resultado: HTTP 200, 28 rutas, 45 operaciones, 33 operaciones de las seis entidades y 28 operaciones con HATEOAS. Se encontraron cero diferencias entre ambos contratos.

#### Colecciones Postman

| Colección | Finalidad |
|---|---|
| [Semana 8 - OpenAPI](postman/PetSalud_Semana8_OpenAPI.postman_collection.json) | Importación directa del contrato validado: 45 solicitudes, autenticación JWT automática, 40 solicitudes protegidas y 5 públicas |
| [Semana 8 - HATEOAS](postman/PetSalud_Semana8_HATEOAS.postman_collection.json) | Validación de contratos, enlaces dinámicos, permisos por rol y navegación |
| [Semana 7 - Contrato actualizado](postman/PetSalud_Semana7_Contrato.postman_collection.json) | Regresión de Citas, Mascotas y Autenticación, adaptada al formato HAL y a los errores 404 |

Resultados obtenidos por Jorge mediante Newman sobre la rama incorporada a la integración:

| Colección | Respuestas documentadas verificadas | Aserciones | Fallos |
|---|---:|---:|---:|
| Semana 8 - HATEOAS | 115/115 | 875 | 0 |
| Semana 7 - Contrato | 64/64 | 335 | 0 |
| **Total de aserciones** | | **1210** | **0** |

Las dos colecciones cubren conjuntamente 143 combinaciones distintas de operación y código HTTP documentadas: 139 de las seis entidades y 4 de autenticación, sin duplicar las respuestas de Citas.

La colección OpenAPI fue importada y comprobada adicionalmente sobre la aplicación integrada: inicio de sesión HTTP 200, almacenamiento automático del JWT y consulta GET /api/citas HTTP 200 con enlaces HATEOAS.

Las credenciales y los tokens se configuran localmente en Postman y no se incluyen en los archivos distribuidos. Las colecciones de contrato deben ejecutarse en orden sobre un entorno de pruebas, nunca sobre producción.

#### Alcance y limitaciones

- UsuarioController y NotificacionController aparecen en la especificación autogenerada, pero quedan fuera de la documentación detallada y HATEOAS exigidos para las seis entidades.
- HATEOAS complementa la autorización, pero no sustituye las validaciones del controlador y del servicio.
- La ausencia del enlace cancelar en citas Canceladas o Completadas no implica que se haya modificado la regla de negocio histórica de cancelación directa.
- Las pruebas H2 no sustituyen las pruebas de concurrencia sobre MySQL real.
- La cobertura de respuestas documentadas no equivale a probar todas las combinaciones posibles de datos.

#### Mantenibilidad

Se conserva la integración continua y se recomienda actualizar el contrato exportado, los ejemplos, las colecciones Postman y las pruebas automatizadas cada vez que se modifiquen rutas, esquemas, permisos o enlaces HATEOAS.


### Semana 9 (EFT): cierre de la documentación y de HATEOAS en toda la API

Se cierra la limitación declarada en la Semana 8: `UsuarioController` y `NotificacionController` ahora quedan documentados con OpenAPI y con enlaces HATEOAS, igual que las seis entidades anteriores. Con esto, todos los controladores de la API tienen `@Tag`, `@Operation` y `@ApiResponses`.

| Controlador | Operaciones | Enlaces HATEOAS |
|---|---:|---|
| Usuario | 5 | `self`, `actualizar`, `eliminar`, `usuarios`; el registro público devuelve `iniciar-sesion` |
| Notificación | 6 | `self`, `marcar-leida` (solo si está pendiente), `eliminar`, `notificaciones-usuario`, `no-leidas` |

Decisiones de diseño:

- Los listados de usuarios y notificaciones pasan a `CollectionModel` (HAL: `_embedded.usuarios` y `_embedded.notificaciones`), igual que el resto de la API. Cambia la forma del JSON de esos dos listados; se actualizaron `UsuarioControllerTest` y `NotificacionControllerTest`.
- Los enlaces de usuarios solo apuntan a operaciones del ADMIN, igual que el acceso al recurso. El registro es público y solo ofrece el enlace al login.
- La contraseña sigue sin devolverse en ninguna respuesta (`WRITE_ONLY` en la entidad).
- `OpenApiConfig` incorpora ejemplos de respuesta con `_links` para ambas entidades y un ejemplo de solicitud para notificaciones.

#### Ajustes finales de la EFT

- Se corrigió el ejemplo OpenAPI del registro público para mostrar únicamente el enlace `iniciar-sesion`.
- Se completó la documentación de los permisos del administrador en Notificación, sin modificar las reglas de seguridad.
- Se adaptaron las colecciones de amenazas, contrato y HATEOAS al formato HAL.
- Se actualizó la URL de Swagger UI en la colección HATEOAS para acceder directamente al recurso final.

#### Correcciones finales y aplicación de TDD

- Se centralizó la validación de las transiciones de citas completadas en `CitaServiceImpl`, aplicándola tanto a la actualización de estado como a la cancelación.
- Fase RED: 42 pruebas de `CitaServiceImplTest`, con tres fallos esperados que permitieron identificar el defecto.
- Fase GREEN: las 42 pruebas unitarias finalizaron correctamente después de implementar la regla de negocio.
- Se actualizaron las descripciones y ejemplos HTTP 400 de OpenAPI y se ocultó el enlace `actualizar-estado` en citas completadas.
- Las 21 pruebas de `CitaControllerTest` finalizaron sin fallos, incluyendo tres casos nuevos de respuesta HTTP 400.
- Se unificaron las dos pruebas de documentación y HATEOAS en `todasLasOperaciones_tienenDocumentacionCompletaYContratosHateoas()`, sin excluir controladores. Las seis pruebas de `OpenApiContratoIntegrationTest` finalizaron correctamente.
- Se adaptó la colección de contrato de Semana 7 para utilizar citas independientes en los escenarios de finalización y cancelación.
- Se incorporaron cuatro solicitudes y 17 aserciones a la colección HATEOAS de Semana 8 para comprobar los rechazos HTTP 400, la conservación del estado y los enlaces disponibles.

Las correcciones se validaron mediante la regresión completa de Maven y las tres colecciones de Postman ejecutadas sobre la versión final del backend el 17 de diciembre de 2026.

#### Resultados de pruebas automatizadas

| Tipo de pruebas | Ejecutadas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Unitarias (Surefire) | 183 | 0 | 0 | 0 |
| Integración (Failsafe) | 149 | 0 | 0 | 0 |
| **Total** | **332** | **0** | **0** | **0** |

La ejecución de `clean verify` finalizó con BUILD SUCCESS. JaCoCo analizó 55 clases y confirmó el cumplimiento de todos los umbrales configurados.

| Indicador de cobertura global | Semana 8 | EFT |
|---|---:|---:|
| Líneas | 88,32 % | 88,69 % |
| Instrucciones | 89,02 % | 89,52 % |
| Ramas | 75,15 % | 74,95 % |

Las seis clases sujetas al umbral obligatorio del 80 % de cobertura de líneas también superan la meta interna del 95 %.

| Clase | Líneas cubiertas | Cobertura |
|---|---:|---:|
| `CitaServiceImpl` | 81/84 | 96,43 % |
| `MascotaServiceImpl` | 33/33 | 100 % |
| `UsuarioController` | 37/37 | 100 % |
| `UsuarioServiceImpl` | 19/19 | 100 % |
| `VentaController` | 37/37 | 100 % |
| `VentaServiceImpl` | 67/67 | 100 % |

#### Validación del contrato OpenAPI y HATEOAS

- OpenAPI 3.0.1: 28 rutas y 45 operaciones documentadas, correspondientes a las ocho entidades y autenticación.
- 36 operaciones con representaciones HATEOAS y 8 operaciones documentadas con respuesta HTTP 204.
- El archivo `openapi.json` se exportó directamente desde `/v3/api-docs`. La comparación estructural confirmó que únicamente cambiaron las descripciones y respuestas del PUT y DELETE de citas, sin diferencias en rutas, métodos HTTP ni esquemas.

#### Validación con Postman Collection Runner

| Colección | Aserciones aprobadas | Fallos |
|---|---:|---:|
| [Semana 7 - Contrato](postman/PetSalud_Semana7_Contrato.postman_collection.json) | 341 | 0 |
| [Semana 8 - HATEOAS](postman/PetSalud_Semana8_HATEOAS.postman_collection.json) | 937 | 0 |
| [Semana 3 - Amenazas](postman/PetSalud_Semana3_Amenazas.postman_collection.json) | 31 | 0 |
| **Total** | **1309** | **0** |

Las tres ejecuciones definitivas finalizaron sin fallos, errores ni aserciones omitidas según Collection Runner, utilizando una base MySQL independiente y el perfil de pruebas.

La cantidad de aserciones puede variar según los registros existentes y las comprobaciones dinámicas de las colecciones. En la colección de seguridad no fue necesario crear nuevamente la mascota ni el expediente de prueba: ambas solicitudes de preparación se omitieron mediante `pm.execution.skipRequest()`, por lo que se ejecutaron 31 aserciones en lugar de las 35 de la validación anterior.

La colección HATEOAS verificó los rechazos HTTP 400 al intentar modificar o cancelar una cita completada, la conservación de su estado y la ausencia de los enlaces de actualización y cancelación.

#### Colección OpenAPI definitiva

[PETSALUD - EFT - OpenAPI](postman/PetSalud_EFT_OpenAPI.postman_collection.json)

La colección generada desde el contrato definitivo contiene 45 solicitudes: 40 protegidas mediante JWT y 5 públicas. Se verificó la coincidencia de todas las operaciones con OpenAPI, sin diferencias. Las variables de credenciales y token se distribuyen vacías. Se actualizaron las descripciones y los ejemplos HTTP 400 de las dos operaciones de citas, además de los ejemplos HTTP 200 y 404 correspondientes. Esta colección se proporciona para la exploración del contrato y no se ejecutó íntegramente como suite de regresión; los resultados de Collection Runner corresponden exclusivamente a las tres colecciones indicadas anteriormente.

Se mantiene la arquitectura, la seguridad, las funcionalidades existentes y la configuración de integración continua del proyecto.
