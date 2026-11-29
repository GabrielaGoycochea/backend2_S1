# TDD y pruebas de regresión — Semana 6

Durante esta semana utilizamos las pruebas automatizadas para identificar defectos, corregir comportamientos y comprobar que las mejoras no afectaran las funcionalidades existentes.

La siguiente tabla presenta las pruebas y soluciones que forman parte de la versión consolidada del proyecto.

| Escenario | Pruebas implementadas | Solución |
|---|---|---|
| Estados de citas | `EstadoCitaTest` y `CitaServiceImplTest` | Enum EstadoCita, conversor JPA, compatibilidad JSON y rechazo de estados inválidos. |
| Cancelación de citas | `CitaServiceImplTest.cancelarCita_propietario_conservaHistorial` y `CitaAgendamientoIntegrationTest` | Cambio de estado a CANCELADA, conservación del historial y liberación del horario. |
| Concurrencia de citas | `CitaAgendamientoIntegrationTest` | Bloqueo pesimista, transacciones READ_COMMITTED y validación de disponibilidad al agendar o reactivar citas. |
| Expedientes médicos completos | `ExpedienteMedicoServiceImplSecurityTest` y `ExpedienteMedicoControllerTest` | Validación de descripción, diagnóstico, tratamiento y rol del veterinario. |
| Consistencia de mascotas | `MascotaConsistenciaIntegrationTest` | Verificación de que las citas y expedientes correspondan a la mascota consultada. |
| Defectos en ventas | `VentaServiceImplTest` y `VentaUnidadesIntegrationTest` | Validación de ventas vacías, unidades repetidas, existencias e identificadores nulos. |

## Aplicación de TDD

En la cancelación de citas aplicamos las fases RED y GREEN. Inicialmente, la prueba falló porque el servicio eliminaba el registro en lugar de conservarlo. Posteriormente, modificamos el comportamiento para actualizar su estado y guardar la cita, comprobando que la prueba finalizara correctamente.

Las ramas `Semana6_pruebasTDD_rojo` y `Semana6_pruebasTDD_verde` conservan los ciclos explorados durante el desarrollo. Algunas soluciones fueron adaptadas durante la integración grupal.

Las pruebas de regresión de ventas también permitieron detectar defectos que no habían sido identificados anteriormente, pese a la elevada cobertura del servicio.

## Ejecución y resultados

- Pruebas unitarias: `.\mvnw.cmd test`
- Suite completa y cobertura: `.\mvnw.cmd clean verify`

La versión consolidada obtuvo 184 pruebas unitarias y 111 pruebas de integración, alcanzando un total de 295 pruebas aprobadas, sin fallos, errores ni omisiones y cumpliendo los umbrales de cobertura de JaCoCo.

Las pruebas de persistencia y concurrencia se realizaron sobre H2. La validación de concurrencia sobre MySQL real se mantiene como una recomendación de mejora.
