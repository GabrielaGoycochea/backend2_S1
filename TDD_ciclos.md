> **Nota de integración grupal:** Este documento conserva los ciclos TDD originales desarrollados en las ramas `Semana6_pruebasTDD_rojo` y `Semana6_pruebasTDD_verde`. La implementación consolidada mantiene los objetivos de estos ciclos, pero resuelve algunos de ellos con soluciones técnicas diferentes. Por eso la sección "Dónde quedó cada ciclo en la versión consolidada" indica las clases y pruebas que existen en esta versión; las clases `CitaCancelacionIntegrationTest` y `CitaRestriccionHorarioIntegrationTest`, y el campo `Cita.horarioActivo`, existen solo en las ramas originales.

# TDD en la Semana 6: ciclos rojo, verde y refactor

En cada ciclo primero se escribió la prueba (que debía fallar), después se hizo la implementación mínima para que pasara, y al final se limpió el código sin cambiar el comportamiento.

## Ciclos originales (ramas `Semana6_pruebasTDD_rojo` y `Semana6_pruebasTDD_verde`)

| Ciclo | Rojo: prueba escrita primero | Verde: implementación mínima | Refactor |
|---|---|---|---|
| 1. Estados cerrados | `EstadoCitaTest`: acepta `Agendada`, `cancelada` o `" Completada "`; rechaza `Pendiente`, vacío y nulo | `EstadoCita.desdeTexto` | Se eliminan las constantes de texto (`"Agendada"`, `"Cancelada"`) de `CitaServiceImpl` |
| 2. Cancelar por estado | `CitaServiceImplTest.cancelarCita_propietario_cambiaElEstadoYConservaElRegistro` y `CitaCancelacionIntegrationTest` ("cancelo y reagendo en el mismo horario") | `cancelarCita`: `setEstado(CANCELADA)` y `save`, sin `deleteById` | Las pruebas de error de cancelación pasan a verificar que no se guarda nada |
| 3. Restricción de horario | `CitaRestriccionHorarioIntegrationTest` y `CitaServiceImplTest.agendarCita_choqueDeHorarioEnLaBase_lanzaError` | `Cita.horarioActivo` (columna única, nula si la cita está cancelada) y `guardarSinChoqueDeHorario` | El mismo método protege el agendamiento y la reactivación de una cita |
| 4. Expediente completo | `ExpedienteMedicoServiceImplTest`: faltan descripción, diagnóstico o tratamiento; el firmante no es veterinario | `validarRegistroCompleto` y la comprobación de rol en `ExpedienteMedicoServiceImpl` | `ExpedienteMedicoServiceImplSecurityTest` usa un registro completo y un veterinario con rol |

## Cómo reproducir el rojo y el verde

1. **Rojo.** Cambiar a la rama `Semana6_pruebasTDD_rojo` (`git checkout Semana6_pruebasTDD_rojo`) y ejecutar `.\mvnw.cmd test`. Fallan las pruebas nuevas de `EstadoCitaTest`, `CitaServiceImplTest` y `ExpedienteMedicoServiceImplTest`. Con `.\mvnw.cmd verify` también fallan las de `CitaCancelacionIntegrationTest` y `CitaRestriccionHorarioIntegrationTest`.
2. **Verde.** Cambiar a la rama `Semana6_pruebasTDD_verde` y ejecutar `.\mvnw.cmd clean verify`. Debe terminar en `BUILD SUCCESS`.
3. **Refactor.** Cualquier limpieza posterior va en un commit aparte, con la suite en verde.

Los commits de esas ramas quedan en el historial de GitHub como evidencia del ciclo. La versión consolidada se valida con `.\mvnw.cmd clean verify` sobre la rama de integración.

## Dónde quedó cada ciclo en la versión consolidada

| Ciclo | Pruebas en esta versión | Implementación consolidada |
|---|---|---|
| 1. Estados cerrados | `EstadoCitaTest`: `conservaContratoJpaYJson`, `rechazaEstadoInvalido`, `reconoceEstadosSinDistinguirMayusculas` | `EstadoCita` con `desdeTexto`, conversor JPA y `@JsonValue`/`@JsonCreator`; el estado se guarda y se devuelve como `Agendada`, `Cancelada` o `Completada` |
| 2. Cancelar por estado | `CitaServiceImplTest.cancelarCita_propietario_conservaHistorial` y `CitaAgendamientoIntegrationTest.horarioConCitaCancelada_puedeVolverAAgendarse` | `CitaServiceImpl.cancelarCita`: pasa la cita a `CANCELADA` y la guarda, sin borrarla |
| 3. Restricción de horario | `CitaServiceImplTest.agendarCita_horarioOcupado_lanzaError` y, en `CitaAgendamientoIntegrationTest`, `segundaCitaEnHorarioOcupado_seRechazaYSoloQuedaUna`, `solicitudesSimultaneas_soloUnaReserva` y `reactivarCitaCancelada_horarioOcupado_seRechaza` | Bloqueo pesimista (`buscarPorIdConBloqueo`) y transacción con aislamiento `READ_COMMITTED`; el horario se verifica al agendar y al reactivar una cita. No hay columna única en la base |
| 4. Expediente completo | `ExpedienteMedicoServiceImplSecurityTest` (`agregarRegistro_faltaUnDato_lanzaError`, `agregarRegistro_registroNulo_lanzaError`, `usuarioSinRolVeterinario_rechazaRegistro`) y `ExpedienteMedicoControllerTest` (`descripcionVacia_responde400`, `agregarRegistro_incompleto_responde400`) | `ExpedienteMedicoServiceImpl.validarRegistroCompleto` y la comprobación del rol `VETERINARIO` |
| Complementarias | `CitaServiceImplTest`: `actualizarEstadoCita_estadoInvalido_lanzaError`, `actualizarEstadoCita_ignoraMayusculas`, `agendarCita_mascotaDeOtroCliente_lanzaAccesoDenegado` y `agendarCita_propietarioSinId_lanzaError`; `MascotaConsistenciaIntegrationTest` (citas y expedientes de una mascota, con H2) | Sin cambios de código: refuerzan lo ya implementado |

## Integración final del equipo

- Estados: enum EstadoCita con conversor JPA y compatibilidad JSON.
- Cancelación: cambio de estado sin eliminar el historial, con evidencia RED y GREEN del trabajo de Mónica.
- Concurrencia: bloqueo pesimista y pruebas de integración de solicitudes simultáneas y reactivación en horario ocupado.
- Expedientes: validación de registros completos aportada por Gabriela, con pruebas unitarias y HTTP complementarias.
- Mascotas y citas: incorporación de pruebas complementarias de consistencia, validación y autorización aportadas por Gabriela.
- Venta: corrección de unidades repetidas y ventas vacías aportada por Jorge, con pruebas unitarias y de integración. Se añade la validación de identificadores nulos.

Los resultados definitivos corresponden a la ejecución consolidada de la rama de integración, no a la suma de ejecuciones parciales.
