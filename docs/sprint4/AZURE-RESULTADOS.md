# Sprint 4 — resultados de preparación para Azure

Fecha: 28/11/2026. Estado: preparación y verificación locales concluidas. No se publicaron cambios en GitHub, no se ejecutó el nuevo workflow remoto y no se crearon recursos Azure.

## Resultados comprobados

| Verificación | Resultado y alcance |
|---|---|
| Java: chassis, Account, Emergencies, Incidents, Communities y Gateway | 92 pruebas aprobadas; cero fallos y cero omitidas. Incidents incluye 5 pruebas nuevas del adaptador Azure. |
| Integración del SDK Blob con Azurite | 1 prueba aprobada adicional: bytes, no sobrescritura y limpieza idempotente. |
| Frontend Angular/Vitest | 70 pruebas aprobadas en 10 suites. |
| Compilación de producción frontend | Correcta; advertencias conocidas de estilos de Reportes (190 bytes sobre el presupuesto de aviso) y Leaflet CommonJS. |
| Navegador Chromium | 7 recorridos aprobados: 6 recorridos de usuario y 1 de documentación de las cuatro APIs. |
| Almacenamiento y recuperación por HTTP | 12 comprobaciones aprobadas sobre Docker + Azurite. |
| Preparación de MySQL | Inicializador ejecutado dos veces sin errores; cuatro usuarios con acceso exclusivo a su base y rechazo entre esquemas. |
| Infraestructura | 3 plantillas Bicep compiladas, invariantes de seguridad/configuración verificadas y sintaxis Bash correcta. |
| Contrato de release | 6 pruebas aprobadas: digest y SHA completos, conjunto completo, correspondencia servicio/imagen y registro autorizado. |
| Workflow GitHub Actions | Actionlint 1.7.12 sin errores. Se ejecutaron localmente las pruebas y compilaciones del job de verificación; no el job de publicación/despliegue. |
| Smoke HTTP | 7 comprobaciones aprobadas: frontend, documentación, cuatro contratos y rechazo de acceso anónimo a Account. |
| Imagen del inicializador | Contiene CA del sistema para TLS con verificación; la identidad del certificado Azure se comprobará en cloud. |

No sumar recorridos, assertions, compilaciones y pruebas unitarias como si fueran una sola suite homogénea. Las suites Java incluyen escenarios BDD dentro de sus propios resultados.

## Flujos de navegador

1. Registro, cierre de sesión, login, dashboard ES/EN y actualización persistente del perfil.
2. Invitación, aceptación de contactos de confianza y preferencias de recepción.
3. Creación de comunidad, incorporación, solicitud de apoyo y resolución.
4. Reporte con PDF, rechazo de fecha futura y recuperación del formulario, descarga y cambios de estado.
5. Confirmación de ubicación, alerta, autorización de monitoreo, recepción, cancelación y aviso leído.
6. Cambio ES→EN→ES de todas las rutas ciudadanas y conservación del estilo oscuro.
7. Swagger carga Account, Emergencies, Incidents y Communities desde el mismo origen del frontend. La comprobación espera el título de cada contrato antes de guardar su captura.

## Almacenamiento y recuperación

Se comprobaron readiness saludable, carga AVAILABLE, descarga idéntica, rechazo de otra cuenta y rechazo de acceso anónimo directo al blob. La evidencia permaneció disponible al reiniciar Incidents y Azurite sin borrar volúmenes. Con Azurite detenido, la carga respondió 503, el intento quedó FAILED y la descarga existente respondió indisponibilidad. Readiness cambió a 503 y volvió a 200 al recuperar el almacenamiento; el archivo original conservó sus bytes.

La prueba encontró y permitió corregir un timeout del transporte Azure que hacía responder al Gateway 502 antes del 503 del servicio. Se utiliza transporte HTTP JDK con límites explícitos y un único intento por operación, y se excluye la dependencia Netty conflictiva. La durabilidad del outbox de notificaciones es una capacidad distinta de la persistencia de evidencias.

El inicializador MySQL ahora utiliza TLS también en Docker. Solo se desactiva la verificación del certificado para el MySQL autofirmado del ensayo aislado; en Azure se exige verificación de certificado e identidad. Su segunda ejecución no elimina los datos ni las tablas. No se efectuó una restauración de backups Azure.

Durante las verificaciones Docker sufrió una interrupción de recursos al ejecutar varias herramientas juntas. Se recuperó el motor conservando los volúmenes y se repitieron las suites pendientes en secuencia. Los logs finales del paquete corresponden a ejecuciones correctas.

## Configuración preparada

- Adaptador local o Azure Blob para Incidents; Azure utiliza identidad administrada, sin claves de almacenamiento ni SAS públicos.
- Container Apps con frontend HTTPS público y Gateway/microservicios internos. ACR, Key Vault, MySQL privado y Blob con private endpoint definidos en Bicep.
- Cuatro bases/usuarios en un servidor MySQL por presupuesto académico: aislamiento lógico, no cuatro servidores independientes.
- Health probes, correlación HTTP, secretos externos y configuración runtime del proxy y de Swagger.
- Workflow manual coordinador: valida ambas versiones exactas, conserva las imágenes probadas, publica digests y prepara plan/despliegue protegido. El modo predeterminado validate-only no usa Azure.
- Reversión con manifiesto anterior; no revierte automáticamente migraciones SQL.

La decisión de Container Apps sustituye el objetivo anterior App Service + Static Web Apps. Actualizar el diagrama de despliegue y la sección 5.2.4 antes de presentar la arquitectura final. Guía técnica: [infrastructure/azure/README.md](../../infrastructure/azure/README.md).

## Evidencias y capturas

El paquete de evidencias contiene logs finales, reportes JSON, capturas PNG y un manifiesto SHA-256 de los archivos locales del código. No incluye secretos, sesiones ni archivos .env. La huella del árbol local no sustituye un commit: todavía hay cambios sin consolidar y el SHA base no identifica por sí solo esta versión.

- `logs/azure-storage-tests.log` y `reports/azure-storage-verification.json`: 12 checks de persistencia, autorización y recuperación.
- `logs/azure-browser-tests.log` y `reports/browser-results.json`: 7 recorridos aprobados.
- `screenshots/azure-docs-account.png`, `azure-docs-emergencies.png`, `azure-docs-incidents.png`, `azure-docs-communities.png`: contratos cargados en Swagger local.
- `screenshots/05-create-report-en.png`, `05b-rejected-date-recovery-en.png`, `06-report-evidence-en.png`: reporte y evidencia.
- `screenshots/08-active-alert-en.png`, `10-cancelled-history-en.png`, `11-cancellation-inbox-en.png`: alerta, cancelación y recepción.
- `logs/azure-infrastructure-tests.log`: Bicep, Bash, contratos de release y Actionlint.
- `logs/azure-db-init-tests.log`: inicialización repetida e independencia de usuarios.
- `logs/azure-frontend-tests.log` y `azure-backend-tests.log`: suites y compilación; el detalle actualizado de Incidents y su integración está en `azure-blob-integration-tests.log`.

## Texto para el informe — preparación de despliegue del Sprint 4

Durante el Sprint 4 se preparó el despliegue de InstAlert en Azure mediante infraestructura como código y un workflow de release. Se incorporó un adaptador de Azure Blob Storage para las evidencias de Incidents, manteniendo las verificaciones de propiedad y el acceso privado a los archivos. La configuración objetivo utiliza Azure Container Apps, Azure Container Registry, Key Vault, MySQL y almacenamiento Blob privado.

[img: resumen de pruebas locales y 12 comprobaciones de almacenamiento]

La validación local incluyó 92 pruebas Java, 70 pruebas del frontend, una integración adicional del SDK con Azurite y siete recorridos de navegador. Se verificó la persistencia tras reinicios, el rechazo de accesos no autorizados y la recuperación del almacenamiento. También se compilaron las plantillas Bicep y se validó la estructura del workflow con Actionlint.

[img: resultados de infraestructura y captura de Swagger de los cuatro servicios]

Estas evidencias corresponden a Docker y Azurite. La ejecución remota del nuevo workflow, la publicación de imágenes y la validación del entorno público se realizarán después de consolidar y autorizar la versión. La configuración preparada no constituye evidencia de un despliegue Azure ya realizado.

## Pendiente exclusivamente de la etapa cloud/publicación

Configurar suscripción, región y presupuesto; OIDC y revisores; secretos reales; consolidar ambos repositorios para obtener los SHA finales; ejecutar CI remoto y what-if; desplegar; verificar RBAC, DNS privado, certificados, cuotas, flujos reales y restauración de backups en Azure. El paso de archivos históricos del volumen local a Blob requiere el procedimiento de migración descrito en la guía y comparación de hashes: cambiar de adaptador no copia archivos.

Las operaciones administrativas completas en navegador y recuperación de contraseña siguen fuera del alcance aprobado por el usuario. Push, proximidad y clasificación validada de riesgo tampoco se presentan como implementados.
