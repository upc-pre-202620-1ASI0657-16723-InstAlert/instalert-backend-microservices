# Guía de explicación de patrones — Sprint 4

## ¿Qué construimos nosotros?

El JAR `com.instalert:microservice-chassis:1.0.0`. Sus clases propias implementan Circuit Breaker, Bulkhead y especificaciones componibles. `ResilientExecutor` ofrece una fachada para usarlos juntos. No es un nombre nuevo para copiar los modelos de negocio a una carpeta común: los agregados de cada contexto permanecen en su servicio.

## ¿Dónde se usa realmente?

1. `AccountSecurityConfiguration` de Incidents, Communities y Emergencies: limita las llamadas a la validación de sesión en Account.
2. `HttpEmergencyStateClient` de Communities: protege la consulta REST del estado de Emergencies.
3. `Incident.authorizeMutation` y `Community.ownedBy`: aplican especificaciones de propietario y administrador.
4. Los tres `pom.xml` declaran la dependencia; sus Dockerfiles construyen el JAR antes de empaquetar el servicio.

## ¿Por qué Circuit Breaker si ya hay timeout?

El timeout acota una llamada individual. El circuito evita continuar enviando llamadas a una dependencia que ya falló repetidamente. Tras el enfriamiento, una prueba controla la recuperación. Las pruebas unitarias verifican las transiciones y la exclusión de pruebas simultáneas. La prueba Docker verifica indisponibilidad y recuperación observables a través de la API; por sí sola no expone el estado interno del circuito ni mide la reducción de llamadas upstream.

## ¿Por qué Bulkhead?

Una dependencia lenta puede ocupar muchos hilos de solicitudes. El semáforo acota cuántas llamadas entran simultáneamente a esa dependencia; las demás se rechazan. Las pruebas con concurrencia comprueban el rechazo y la liberación del permiso. No debe afirmarse que este límite se comparte entre varias réplicas o que se realizó una prueba de carga de producción.

## ¿Qué hicimos de DDD?

El dominio de Incidents y Communities ya no importa Spring ni SQL. Reglas de propiedad, pertenencia, contactos, contenido de evidencias y permisos se representan mediante agregados y objetos de valor. Los casos de uso coordinan transacciones y puertos; los adaptadores JDBC, HTTP y de archivos resuelven la infraestructura. Las pruebas de arquitectura detectan una reintroducción de esas dependencias. Account y Emergencies conservan su diseño previo; no se atribuye esta refactorización a sus modelos completos.

## ¿Usamos CQRS?

Solo separación lógica de comandos y consultas en clases diferentes, usando la misma base. No hay Event Sourcing ni un almacén de lectura independiente. Explicar siempre esta limitación.

## ¿El outbox es una Saga o un broker?

No. El outbox guarda la alerta y el evento en una transacción local y entrega el evento mediante HTTP autenticado con reintentos. Communities deduplica y persiste los avisos. No hay una cadena de transacciones con acciones de compensación ni un broker incorporado en este incremento.

## ¿Por qué no aplicamos todos los patrones del PDF?

Son alternativas para problemas diferentes. No se necesita un BFF con un único cliente web, Leader Election sin un coordinador distribuido, ni Saga para cada operación CRUD. La matriz del reporte identifica qué patrones se heredaron, cuáles se añadieron y cuáles no corresponden al alcance.

## ¿Qué pruebas mostrar?

- JAR: `ChassisTest` y su reporte de 12 pruebas.
- Reglas y límites: `IncidentDomainTest`, `CommunityDomainTest`, `ArchitectureBoundaryTest`.
- Privacidad: `IncidentsIntegrationTest.deletedReportAlsoHidesItsPrivateEvidence`.
- Recuperación real: `verify_sprint4_resilience.py` y `sprint4-resilience.json`.
- Regresión de integración: 29 comprobaciones funcionales, colección Postman y suites Angular.

Los resultados deben citarse desde `RESULTADOS.md`; los números no representan personas atendidas ni capacidad de producción.
