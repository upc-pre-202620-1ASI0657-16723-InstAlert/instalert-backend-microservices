# Sprint 4 — Librería propia y reporte de refactorización

Actualización de cierre local: 28/11/2026. Refactorización inicial: 16/11/2026. Backend base: `b759d7d`; frontend de regresión: `7dc89d7`.
Trabajo local en `feature/sprint4-ddd-library`; frontend con mejoras visuales, i18n y regresiones en `feature/sprint4-regression`. No se publicaron estos cambios ni se ejecutó un workflow remoto nuevo.

## 5.1.3. Pattern Based Custom Software Library

Se desarrolló `com.instalert:microservice-chassis:1.0.0`, un JAR Java 21 propio, sin dependencias de ejecución en Spring, JDBC o HTTP. La librería implementa un núcleo acotado del patrón Microservice Chassis: políticas de acceso componibles y mecanismos de resiliencia reutilizados por Incidents, Communities y Emergencies. No comparte las entidades de los bounded contexts ni los esquemas de sus bases de datos.

`CircuitBreaker` controla las transiciones CLOSED, OPEN y HALF_OPEN, contabiliza errores transitorios y permite una única llamada de comprobación después del tiempo de espera. `Bulkhead` limita las llamadas concurrentes por dependencia mediante permisos y rechaza la saturación sin añadir una cola de espera. `ResilientExecutor` funciona como Facade de ambos mecanismos. Las especificaciones de propietario y rol se combinan con Composite y el criterio para contabilizar fallos se proporciona como Strategy mediante un predicado.

Los adaptadores de validación de sesión de los tres servicios consumidores incorporan la librería. Communities también la utiliza para consultar el estado de Emergencies cuando existe un permiso de monitoreo válido. Ante una dependencia indisponible se devuelve 503: no se generan usuarios ni alertas de respaldo, y las reglas de autorización permanecen vigentes. Los errores de credenciales conservan 401. Las escrituras no se reintentan automáticamente desde esta librería; la entrega durable de avisos sigue a cargo del outbox existente.

[img: biblioteca — CircuitBreaker.java y ResilientExecutor.java]

Figura [N]. Librería propia Microservice Chassis: control de fallos y composición de resiliencia.

[img: integración — HttpEmergencyStateClient.java y dependencia Maven en ms-communities/pom.xml]

Figura [N]. Consumo real de la librería desde un adaptador de Communities.

## 5.1.4. Framework Pattern Driven Refactoring Report

### Problema y objetivo

Los controladores y servicios de transición de Incidents y Communities concentraban reglas de negocio, acceso SQL y coordinación de dependencias. Algunos agregados heredaban de una clase vinculada a Spring Data. Este acoplamiento dificultaba probar las reglas de forma aislada y sustituir un adaptador sin modificar el flujo HTTP. Las llamadas síncronas a Account y la consulta de monitoreo tampoco contaban con Circuit Breaker o Bulkhead.

### Cambios implementados

| Área | Antes | Después | Archivos representativos |
|---|---|---|---|
| Reportes | SQL y coordinación en el controlador REST | Controlador → comandos/consultas → puerto → adaptador JDBC | `IncidentsController`, `IncidentCommands`, `IncidentQueries`, `ReportStore`, `JdbcReportStore` |
| Autorización de reportes | Comprobaciones en adaptadores | Regla de propietario/administrador aplicada por el agregado con especificaciones | `Incident.authorizeMutation`, `Policies` |
| Evidencias | Multipart, archivos y SQL en una clase | Política de contenido, caso de uso y puertos separados para metadatos y almacenamiento | `EvidenceContent`, `EvidenceUseCases`, `EvidenceMetadata`, `EvidenceStorage` |
| Comunidades y apoyo | SQL y reglas concentrados en REST | Casos de uso y repositorio; visibilidad y pertenencia en el agregado | `CommunityCommands`, `CommunityQueries`, `Community`, `CommunityStore` |
| Contactos y avisos | Persistencia y reglas en una fachada | `TrustLink` y `EmergencyNotice` + caso de uso transaccional + adaptador | `NotificationUseCases`, `NotificationStore`, `JdbcNotificationStore` |
| Monitoreo | Controlador con SQL y cliente HTTP | Permiso explícito + puerto de consulta + cliente resiliente | `MonitoringPermission`, `MonitoringUseCases`, `EmergencyStateClient`, `HttpEmergencyStateClient` |
| Fallos de dependencias | Solo timeout de la llamada HTTP | Timeout + Circuit Breaker + Bulkhead, sin fallback de datos privados | `AccountSecurityConfiguration`, `ResilientExecutor` |
| Dependencia del dominio | Agregados dependientes de infraestructura Spring Data | Dominio de Incidents y Communities sin imports Spring, JPA ni SQL | `Incident`, `Community`, `ArchitectureBoundaryTest` |

La separación de comandos y consultas es lógica y utiliza la misma base del servicio. No representa CQRS con almacenes físicos separados ni Event Sourcing. Se conservan rutas y respuestas funcionales utilizadas por Angular y las pruebas existentes. Una corrección adicional oculta las evidencias de un reporte eliminado: su propietario también obtiene 404 después de la eliminación lógica, conservándose los archivos para la política de retención.

La extracción mantiene una base exclusiva por servicio, identificadores y migraciones existentes. Los avisos conservan su transacción local de deduplicación, destinatarios y bandeja. Los eventos de cancelación consultan los destinatarios originales, incluso si cambian posteriormente sus preferencias.

Se mantienen adaptadores heredados necesarios para compatibilidad. Esta refactorización no implica la eliminación completa del monolito ni una reescritura de todas las clases de Account y Emergencies. Account conserva su implementación existente; Emergencies incorpora resiliencia al cliente Account y conserva su outbox. La independencia de framework comprobada aquí corresponde al dominio de Incidents y Communities y al JAR propio.

[img: DDD Incidents — IncidentCommands.java, ReportStore.java y JdbcReportStore.java]

Figura [N]. Separación de casos de uso y persistencia de reportes.

[img: DDD Communities — NotificationUseCases.java y TrustLink.java]

Figura [N]. Reglas del vínculo de confianza y coordinación transaccional de avisos.

### Justificación de patrones del PDF del curso

| Patrón y diapositiva | Aplicación verificable | Alcance y decisión |
|---|---|---|
| Descomposición por capacidad/subdominio, 6–10 | Account, Emergencies, Incidents y Communities; rutas y esquemas exclusivos | Existente de los Sprints 1–3; Sprint 4 refina límites internos |
| Una instancia por contenedor, 13 | Dockerfiles y Compose | Ejecución local; no equivale a alta disponibilidad |
| Microservice Chassis, 16–18 | `libraries/microservice-chassis` | Nuevo núcleo reusable de políticas y resiliencia; no se afirma tracing completo |
| Configuración externa, 18 y 31 | Variables de entorno para DB, claves internas y parámetros de resiliencia | Los secretos permanecen fuera del repositorio |
| Remote Procedure Invocation, 19–22 | REST entre Gateway, Account, Emergencies y Communities | HTTP autenticado; no se incorpora gRPC |
| API Gateway, 23–26 | Servicio `api-gateway`; bloquea rutas internas | Existente, verificado como regresión |
| Circuit Breaker, 27 | Sesión Account y monitoreo de Emergencies | Nuevo; estados y prueba de recuperación |
| CQRS, 28 | Clases de comandos y consultas de Incidents y Communities | Separación lógica limitada, misma base; sin proyecciones de lectura independientes |
| Bulkhead, 28 | Permisos por cliente mediante semáforo | Nuevo; límite local de concurrencia por proceso |
| Eventos y Database per Service, 30 | Outbox de Emergencies, receptor idempotente de Communities, cuatro MySQL separados | Persistencia y entrega HTTP existentes; no se afirma broker de mensajes |
| Retry, 31 | Worker del outbox mantiene eventos PENDING y reintenta con el mismo ID | Existente, verificado tras detener y recuperar receptor |
| Strangler Fig, 32 | Extracción gradual y desactivación de escritores heredados | Estrategia de migración previa; no se crea otro bounded context |
| Saga, 27 | No incorporada | Los flujos actuales no requieren una transacción distribuida compensable; el outbox no es una Saga |
| BFF, registro de servicios, Sidecar, API Composition, Leader Election | No incorporados en este incremento | Un consumidor Angular, DNS de Compose, sin agregación nueva ni coordinador de líderes; añadirlos sin necesidad aumentaría complejidad |

Referencia: PDF docente `SI657 Patrones de Microservicios (1).pdf`, numeración por página/diapositiva del archivo suministrado.

### Verificación y límites

Los resultados exactos de esta ejecución están en `RESULTADOS.md` y sus archivos de evidencia. Se distinguen las pruebas de reglas y contratos con H2 de las verificaciones reales con MySQL y contenedores. La carga local acotada no certifica escalabilidad de producción. El aislamiento de concurrencia y el circuito son mecanismos por proceso; sus estados no se comparten entre réplicas. El despliegue público, Service Bus y Blob Storage continúan como trabajo posterior.

[img: pruebas Java y frontend en Docker — resumen de RESULTADOS.md y registros]

Figura [N]. Regresión automatizada del incremento del Sprint 4.

[img: verificación funcional y de recuperación — registros Docker]

Figura [N]. Verificación del entorno y recuperación de las dependencias.

### Reversión

El código previo permanece en el commit base y las imágenes previas no se sobrescribieron: las imágenes nuevas usan `sprint4-test`. La verificación se ejecuta con proyecto Compose `instalert-sprint4-test`, puertos 4202/8087 y volúmenes separados. No se alteran los esquemas ni archivos del entorno anterior. Para revertir el código antes de publicar se puede volver al worktree previo. Esta separación y el ensayo de restauración no equivalen a una prueba de reversión de producción ni autorizan borrar volúmenes.
