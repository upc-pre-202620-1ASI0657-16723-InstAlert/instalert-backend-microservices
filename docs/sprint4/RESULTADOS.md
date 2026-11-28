# Resultados verificados — cierre local del Sprint 4

Fecha de cierre: 28/11/2026 (America/Lima). Código local: backend `feature/sprint4-ddd-library`, base `b759d7d`; frontend `feature/sprint4-regression`, base `7dc89d7`. Los commits base no identifican por sí solos el incremento: el manifiesto SHA-256 y la copia de fuentes del cierre identifican los archivos exactos. Sin push, PR ni merge de este incremento.

## Ejecución actual en Docker

| Validación | Resultado |
|---|---:|
| Librería microservice-chassis | 12 pruebas Java |
| Account | 13 pruebas Java |
| Emergencies | 12 pruebas Java |
| Incidents | 25 pruebas Java |
| Communities | 20 pruebas Java |
| Gateway | 5 pruebas Java |
| **Total backend** | **87 aprobadas; 0 fallos, errores u omitidas** |
| Frontend: 10 suites Angular/Vitest | **70 aprobadas** |
| Navegador Chromium: recorridos E2E con APIs reales | **6 recorridos aprobados** |
| Compilación de producción Angular e imagen frontend | Correctas |

Los totales Java, frontend y recorridos E2E son niveles diferentes de verificación; no se presentan como escenarios equivalentes. Las pruebas Java de persistencia emplean H2. Los recorridos de navegador usan el stack MySQL real, con cuatro microservicios, Gateway y Nginx.

| Suite frontend | Aprobadas |
|---|---:|
| Idioma global, acceso, registro y administración | 6 |
| Account | 8 |
| Emergencies y Última alerta | 12 |
| Transporte Sprint 3 | 5 |
| Avisos y contactos | 7 |
| Crear reporte y evidencias | 8 |
| Dashboard | 6 |
| Mapas, Reportes y confirmación de ubicación | 9 |
| Comunidades | 6 |
| Perfil | 3 |
| **Total** | **70** |

## Recorridos del navegador

1. Registro de dos cuentas sintéticas desde el formulario; salida y login; idioma del Dashboard; edición y persistencia del teléfono del perfil tras recarga.
2. Invitación entre cuentas, aceptación de confianza y cambio de preferencia de recepción.
3. Creación de comunidad pública, unión de la segunda cuenta, solicitud de apoyo y resolución por el propietario.
4. Selección del punto del mapa; PDF adjunto; rechazo esperado de fecha futura y recuperación del botón; creación válida; cambio a resuelto y reactivación; descarga con nombre original.
5. Permiso y confirmación de coordenadas sintéticas; creación de alerta; recepción del aviso por el contacto; permiso de monitoreo y consulta de la alerta real; mantener alerta al abortar la confirmación; cancelación confirmada; historial cancelado; aviso de cancelación y marcado de lectura; tarjeta Última alerta.
6. Alternancia ES → EN → ES en Dashboard, Comunidades, Avisos, Perfil, Reportes y Botón de pánico; sin claves de traducción visibles y con contenedores oscuros.

No se interceptan ni simulan las respuestas de las APIs de aplicación. Chromium suministra coordenadas sintéticas: esto no acredita adquisición física de GPS, entrega push ni atención por autoridades. Los nombres, referencias y descripciones escritos por los usuarios no se traducen.

## Incidencias corregidas durante el cierre

- Crear reporte podía conservar visualmente “Guardando…” tras un rechazo HTTP. Se notificó la actualización de estado en los callbacks asíncronos de error y de previsualización de imagen. El recorrido comprueba un rechazo real por fecha futura, el mensaje y la posterior publicación válida.
- El mapa de Crear reporte dependía de un endpoint de teselas que devolvía “API key required”. Se sustituyó por OpenStreetMap, coherente con los otros mapas.
- El marcador predeterminado dependía de una imagen que no se cargaba. Se sustituyó por un marcador propio con `divIcon` y se conservaron arrastre y etiquetas accesibles.
- Se ajustó el contraste del texto de carga de evidencias sobre el fondo oscuro.
- El tipo estándar de alerta mostrado por el monitoreo se traduce al idioma activo; los tipos personalizados se conservan. La suite de Communities se repitió y el E2E comprueba el texto en inglés.

El runner también se corrigió para usar el origen local permitido, no pulsar el selector de idioma mientras un modal lo cubre, esperar la confirmación del permiso antes de cambiar de cuenta y reconocer mensajes con iconos. Estos fueron ajustes de la automatización, distintos de los defectos del producto descritos arriba. Solo la ejecución final aprobada se utiliza como evidencia de cierre.

## Evidencias actuales

Carpeta: `D:/ProyectoArquitectura/Entregables/Sprint4-CierreLocal-2026-11-28`.

- `CIERRE-LOCAL.md`: estado, alcance y siguientes pasos.
- `RESULTADOS.md`: este resultado actualizado.
- `logs/closure-backend-tests.log`: seis módulos Java, ejecución actual.
- `logs/closure-frontend-tests.log`: diez suites y build actual.
- `logs/browser-e2e.log`: los seis recorridos aprobados.
- `logs/closure-communities-final.log`: regresión de la última traducción de monitoreo (6 aprobadas, ya incluidas en el total de 70).
- `logs/closure-frontend-build.log`: construcción y actualización de frontend.
- `reportes-junit/`: resultados XML de los módulos Java.
- `navegador/results.json`, `navegador/report/index.html`: reporte Playwright aprobado.
- `capturas/` y `CAPTURAS-CIERRE.md`: figuras con indicación de apartado.
- `docker-status.json`: estado final de los contenedores.
- `manifiesto-fuentes.json` y `fuentes-sprint4-local.zip`: snapshot reproducible sin secretos ni dependencias generadas.

## Evidencia histórica conservada

La ejecución del 16/11/2026 documentó 29 verificaciones HTTP funcionales, 11 de caída y recuperación, 55 solicitudes/78 aserciones Postman, restauración aislada de 3 tablas de Incidents y 10 de Communities, restauración de 1 archivo y una carga de 24 lecturas con concurrencia 4 (p95 80.92 ms). Esos datos permanecen en `Entregables/Sprint4-Refactorizacion`; no se presentan como nuevas ejecuciones del 28/11. No se repitieron las interrupciones ni la restauración al cerrar los cambios visuales.

## Límites y pendientes

Este es un cierre local verificado, no un despliegue productivo. Continúan pendientes almacenamiento cloud de evidencias, configuración de red/HTTPS/secretos, publicación de imágenes y CD, ejecución remota del CI del código nuevo y documentación pública del entorno cloud. Recuperación de contraseña, push a dispositivos, proximidad y clasificación validada de zonas de riesgo no se consideran implementados por estas pruebas.

La administración se valida en las pruebas de componentes y traducciones; los seis recorridos E2E se centran en usuarios ciudadanos y no certifican cada operación administrativa. La carga de teselas depende del proveedor externo y de la conexión. Persisten advertencias de presupuesto CSS de Reportes/Comunidades y de Leaflet CommonJS; no impiden la compilación, pero no se ocultan.

El entorno Sprint 4 permanece levantado con sus datos. Las cuentas y datos sintéticos de pruebas quedan identificados con `E2E` y un sufijo único. No se borraron datos previos. El cierre no incorpora contraseñas, JWT, `.env`, dumps SQL ni archivos del chat.


## Preparación posterior para Azure

El cierre local anterior se conserva como referencia de esa ejecución. La preparación posterior incorpora el adaptador Blob, configuración de Azure y workflow de release. Los resultados y límites de esta verificación adicional están en [AZURE-RESULTADOS.md](AZURE-RESULTADOS.md). El código de despliegue preparado no equivale a recursos creados ni a una ejecución remota de GitHub Actions.
