# InstAlert Microservice Chassis 1.0.0

Librería propia Java 21, sin Spring, HTTP, JDBC ni dependencias de ejecución. Se construye como JAR independiente; no contiene entidades compartidas entre bounded contexts.

## Patrones y responsabilidades

- **Microservice Chassis** (PDF del curso, diapositivas 16–18): primitives comunes de autorización y resiliencia. Es un chassis acotado: no implementa tracing distribuido ni una plataforma completa de observabilidad.
- **Circuit Breaker** (diapositiva 27): `CircuitBreaker` limita llamadas tras errores transitorios consecutivos; CLOSED → OPEN → HALF_OPEN → CLOSED. Una sola llamada de prueba puede pasar tras el enfriamiento. Un resultado antiguo no puede cerrar un circuito de una generación nueva.
- **Bulkhead** (diapositiva 28): `Bulkhead` usa un semáforo para limitar llamadas concurrentes por dependencia, rechaza inmediatamente al saturarse y libera el permiso aun con excepciones. Es aislamiento por concurrencia en un proceso, no un pool ni un límite global entre réplicas.
- **Facade**: `ResilientExecutor` compone ambos mecanismos sin exponer su coordinación al adaptador HTTP.
- **Specification y Composite**: `Specification<T>`, `Policies`, `And` y `Or` componen reglas de propietario/rol sin importar Spring Security.
- **Strategy**: el predicado de fallos determina qué excepciones afectan al circuito; los errores HTTP 4xx no se contabilizan como indisponibilidad transitoria.

## Uso real

`ms-incidents`, `ms-communities` y `ms-emergencies` declaran la dependencia Maven `com.instalert:microservice-chassis:1.0.0`. Sus adaptadores de sesión Account usan el executor. Communities también lo usa en `HttpEmergencyStateClient`. Incident y Community aplican las especificaciones de autorización.

```java
var executor = new ResilientExecutor(3, Duration.ofSeconds(2), 16);
var principal = executor.execute(
    () -> accountClient.resolveSession(token),
    error -> !(error instanceof HttpClientErrorException));
```

Este ejemplo ilustra el contrato; las integraciones compilables están en `AccountSecurityConfiguration.java` de los tres consumidores. No hay reintento automático de escrituras ni fallback que invente usuarios o alertas. Si Account falla se devuelve 503 y se mantiene el acceso cerrado. Si las credenciales son inválidas se conserva 401.

## Compilación y verificación

Desde la raíz del backend:

```sh
./mvnw -B -ntp -f libraries/microservice-chassis/pom.xml install
./mvnw -B -ntp -f services/ms-incidents/pom.xml verify
./mvnw -B -ntp -f services/ms-communities/pom.xml verify
./mvnw -B -ntp -f services/ms-emergencies/pom.xml verify
```

Los Dockerfiles de los consumidores construyen e instalan el JAR antes de compilar el servicio. El workflow local se adaptó a este orden; su ejecución nueva en GitHub queda pendiente de publicar.

Configuración de los clientes Account por proceso: `ACCOUNT_FAILURE_THRESHOLD=3`, `ACCOUNT_CIRCUIT_COOLDOWN_MS=2000`, `ACCOUNT_MAX_CONCURRENCY=16`. En monitoreo se usan las propiedades Spring `chassis.monitoring.failure-threshold=3`, `chassis.monitoring.cooldown-ms=2000`, `chassis.monitoring.max-concurrency=8`. Los tiempos máximos HTTP siguen siendo 2 s de conexión y 3 s de lectura.

No es una dependencia publicada en Maven Central. La distribución es por fuente y construcción local en cada imagen. Una versión futura incompatible debe incrementar la versión del artefacto y actualizar explícitamente a sus consumidores.
