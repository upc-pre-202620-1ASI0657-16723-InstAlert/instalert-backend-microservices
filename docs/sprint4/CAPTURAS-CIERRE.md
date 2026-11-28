# Capturas del cierre local — Sprint 4 (28/11/2026)

Las imágenes se generaron durante la ejecución aprobada de Chromium con cuentas sintéticas. No se fotografiaron formularios con contraseñas. Las capturas manuales de clases y patrones del archivo CAPTURAS.md siguen siendo complementarias; sus instrucciones históricas de resultados deben sustituirse por esta guía.

| Archivo en capturas/ | Contenido | Apartado sugerido |
|---|---|---|
| 01-dashboard-en.png | Dashboard e i18n inglés | 5.3.4.2 Development Evidence |
| 02-profile-en.png | Perfil actualizado y mensaje de éxito | 5.3.4.2 y 5.3.4.3 |
| 03-trusted-contacts-en.png | Contacto aceptado y preferencias | 5.3.4.3 Testing Suite Evidence |
| 04-community-support-en.png | Solicitud de apoyo resuelta por el propietario | 5.3.4.3 |
| 05-create-report-en.png | Formulario válido, mapa visible y PDF seleccionado | 5.3.4.2 |
| 05b-rejected-date-recovery-en.png | Rechazo esperado por fecha futura y botón disponible para corregir | 5.3.4.3 |
| 06-report-evidence-en.png | Reporte publicado y archivo disponible para descarga | 5.3.4.3 |
| 07-location-confirmation-en.png | Confirmación de ubicación y precisión sintética | 5.3.4.3 |
| 08-active-alert-en.png | Alerta activa registrada | 5.3.4.3 |
| 09-authorized-monitoring-en.png | Permiso recibido y consulta de monitoreo | 5.3.4.3 |
| 09b-authorized-alert-details-en.png | Detalle de la alerta real recuperada con autorización | 5.3.4.3 |
| 10-cancelled-history-en.png | Cancelación confirmada e historial | 5.3.4.3 |
| 11-cancellation-inbox-en.png | Aviso de cancelación recibido y leído por la otra cuenta | 5.3.4.3 |
| 12-dashboard-es.png | Dashboard en español | 5.3.4.2 |
| 12-comunidades-es.png | Comunidades en español | 5.3.4.2 |
| 12-avisos-es.png | Avisos y contactos en español | 5.3.4.2 |
| 12-perfil-es.png | Perfil en español | 5.3.4.2 |
| 12-reportes-es.png | Reportes en español | 5.3.4.2 |
| 12-boton-panico-es.png | Botón de pánico y última alerta en español | 5.3.4.2 |

Para los resúmenes de ejecución, abrir `RESULTADOS.md`, `logs/browser-e2e.log`, `logs/closure-frontend-tests.log` y los XML de `reportes-junit/`. Para mostrar Docker, el stack permanece levantado y `docker-status.json` registra su estado. Estos resultados corresponden a ejecución local y pertenecen a 5.3.4.3/5.3.4.6; no son evidencia de despliegue en Azure ni de un workflow remoto del Sprint 4.

El rechazo de la fecha futura es una prueba negativa deliberada, no un fallo pendiente. La misma prueba publica después con una fecha válida y descarga el PDF. Los ejemplos de ubicación son sintéticos y no representan una emergencia real. Cada figura debe acompañarse de un texto que explique esta condición.
