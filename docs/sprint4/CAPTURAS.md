> Actualización 28/11/2026: para resultados, frontend y figuras del cierre utilizar CAPTURAS-CIERRE.md y RESULTADOS.md. Las cantidades y el estado detenido descritos abajo corresponden a la ejecución histórica del 16/11/2026.

# Capturas manuales — Sprint 4

No se tomaron capturas automáticamente. Abrir el worktree backend del Sprint 4 en WebStorm. Usar Soft Wraps y un tamaño de texto legible; dividir las clases largas en dos capturas.

| Captura | Archivo exacto | Parte que enfocar | Dónde colocar |
|---|---|---|---|
| Biblioteca: circuito | [CircuitBreaker.java](D:/ProyectoArquitectura/.sprint4/backend/libraries/microservice-chassis/src/main/java/com/instalert/chassis/CircuitBreaker.java:10) | Líneas 10–94. Si no cabe, dos capturas. | 5.1.3 |
| Biblioteca: aislamiento | [Bulkhead.java](D:/ProyectoArquitectura/.sprint4/backend/libraries/microservice-chassis/src/main/java/com/instalert/chassis/Bulkhead.java:7) | Líneas 7–29. Si no cabe, dos capturas. | 5.1.3 |
| Biblioteca: composición | [Specification.java](D:/ProyectoArquitectura/.sprint4/backend/libraries/microservice-chassis/src/main/java/com/instalert/chassis/Specification.java:7) | Líneas 7–29. Si no cabe, dos capturas. | 5.1.3 |
| Uso real: monitoreo | [HttpEmergencyStateClient.java](D:/ProyectoArquitectura/.sprint4/backend/services/ms-communities/src/main/java/com/instalert_backend/communities/infrastructure/clients/HttpEmergencyStateClient.java:12) | Líneas 12–50. Si no cabe, dos capturas. | 5.1.3 |
| DDD: autorización y estado | [Incident.java](D:/ProyectoArquitectura/.sprint4/backend/services/ms-incidents/src/main/java/com/instalert_backend/incidents/domain/model/aggregates/Incident.java:102) | Líneas 102–124. Si no cabe, dos capturas. | 5.1.4 |
| DDD: coordinación | [IncidentCommands.java](D:/ProyectoArquitectura/.sprint4/backend/services/ms-incidents/src/main/java/com/instalert_backend/incidents/application/usecases/IncidentCommands.java:32) | Líneas 32–96. Si no cabe, dos capturas. | 5.1.4 |
| DDD: persistencia tras puerto | [ReportStore.java](D:/ProyectoArquitectura/.sprint4/backend/services/ms-incidents/src/main/java/com/instalert_backend/incidents/domain/repositories/ReportStore.java:7) | Líneas 7–17. Si no cabe, dos capturas. | 5.1.4 |
| DDD: contactos | [TrustLink.java](D:/ProyectoArquitectura/.sprint4/backend/services/ms-communities/src/main/java/com/instalert_backend/communities/domain/model/aggregates/TrustLink.java:8) | Líneas 8–38. Si no cabe, dos capturas. | 5.1.4 |
| DDD: avisos transaccionales | [NotificationUseCases.java](D:/ProyectoArquitectura/.sprint4/backend/services/ms-communities/src/main/java/com/instalert_backend/communities/application/usecases/NotificationUseCases.java:81) | Líneas 81–95. Si no cabe, dos capturas. | 5.1.4 |
| Prueba: límites de arquitectura | [ArchitectureBoundaryTest.java](D:/ProyectoArquitectura/.sprint4/backend/services/ms-incidents/src/test/java/com/instalert_backend/ArchitectureBoundaryTest.java:8) | Líneas 8–33. Si no cabe, dos capturas. | 5.3.4.3 |
| Prueba: privacidad tras eliminar | [IncidentsIntegrationTest.java](D:/ProyectoArquitectura/.sprint4/backend/services/ms-incidents/src/test/java/com/instalert_backend/IncidentsIntegrationTest.java:152) | Líneas 152–166. Si no cabe, dos capturas. | 5.3.4.3 |

Para el circuito, mostrar primero el enum y `enter()`, y en otra captura `finish()` y `execute()`. No es necesario que toda la clase quepa en una sola imagen.

## Resultados para las figuras de ejecución

1. Abrir `RESULTADOS.md` de esta carpeta y mostrar las tablas completas: colocar en 5.3.4.3.
2. Abrir `reportes-junit/microservice-chassis/com.instalert.chassis.ChassisTest.txt`: mostrar `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0` y el nombre de la suite. Colocar junto a la librería en 5.1.3 y referenciar desde 5.3.4.3.
3. Abrir `docker-backend-tests.log`: buscar `Tests run:` y el `BUILD SUCCESS` del módulo correspondiente. Usar además los reportes de `ms-incidents` (25) y `ms-communities` (20). Colocar en 5.3.4.3.
4. Abrir `docker-frontend-tests.log`: enfocar los tres resúmenes `Tests 8 passed`, `Tests 8 passed`, `Tests 5 passed`; la compilación final se puede capturar aparte. Colocar en 5.3.4.3.
5. Abrir `sprint4-resilience.json`: mostrar el target, `passed: 11` y las comprobaciones de indisponibilidad y recuperación. Colocar en 5.1.4 o 5.3.4.6.
6. Abrir `docker-postman-final.log`: ir al final y enfocar `requests 55 / failed 0` y `assertions 78 / failed 0`. Colocar en 5.3.4.3 o en evidencia de pruebas funcionales.
7. Abrir `docker-containers.json`: contiene el registro de los diez contenedores saludables durante la prueba. Para una captura de Docker Desktop en vivo hay que volver a iniciar Sprint 4 según `EJECUCION.md`; al cierre se restauró el entorno anterior. Colocar en 5.3.4.6.
8. Abrir `sprint3-restore.json`: mostrar las 3 y 10 tablas y la coincidencia de bytes del archivo. Colocar en 5.3.4.6; no presentarlo como rollback de producción.

No capturar `.env.docker`, JWT, contraseñas, dumps SQL ni tokens personales. No usar los registros iniciales de `diagnostico/` como resultados aprobados. Las figuras son evidencias de ejecución local; el workflow nuevo todavía no se ha publicado en GitHub.
