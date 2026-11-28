# Cierre local del Sprint 4 — InstAlert

**Fecha:** 28/11/2026. **Estado:** incremento local verificado; publicación y despliegue cloud pendientes.

Se consolida la librería propia y refactorización DDD de Incidents/Communities, resiliencia de dependencias, las mejoras oscuras del frontend y el sistema i18n español/inglés de las rutas activas. El cierre añade pruebas de navegador reproducibles sobre servicios reales y corrige los problemas de guardado y mapa encontrados durante esos recorridos.

Resultados actuales: **87 pruebas Java, 70 pruebas frontend y 6 recorridos de navegador aprobados**, más compilación de producción e imagen frontend correctas. Consultar `RESULTADOS.md` para el detalle y los límites.

## Identificación de versión

Se conserva el trabajo en las ramas locales existentes. No se crean commits atribuidos a integrantes, ni etiquetas, PR, merges o pushes. `manifiesto-fuentes.json` registra las ramas, commits base y SHA-256 de cada fuente. `fuentes-sprint4-local.zip` contiene esa versión de backend y frontend sin metadatos Git, secretos ni archivos generados. El snapshot identifica el incremento aunque existan cambios sin commit.

## Reproducir

1. Descomprimir las carpetas `backend` y `frontend` como hermanas.
2. Preparar variables privadas de desarrollo según el script local; no se distribuyen credenciales existentes.
3. Desde backend: `./scripts/Start-Sprint4Docker.ps1 -Build`.
4. Ejecutar las pruebas Java y frontend descritas en `EJECUCION.md`.
5. Desde backend: `./scripts/Test-Sprint4Browser.ps1`.
6. Revisar `frontend/e2e/artifacts/report/index.html` y las capturas.

URL local de trabajo: http://localhost:4202; Gateway: http://localhost:8087/api/v1. Las pruebas de navegador crean exclusivamente cuentas y datos sintéticos nuevos. El stack debe estar saludable antes de ejecutarlas.

## Antes de nube

- Autorizar y organizar la publicación real del incremento y verificar sus ejecuciones de CI.
- Elegir y configurar la persistencia cloud de evidencias y bases de datos.
- Adaptar proxy, URLs, CORS, HTTPS y secretos al entorno elegido.
- Configurar publicación de imágenes, despliegue, comprobaciones de salud y recuperación.
- Actualizar OpenAPI y documentación con URLs reales y validar nuevamente el recorrido en ese entorno.

No usar los resultados locales como evidencia de escalabilidad, disponibilidad o recuperación de producción. Revisar el alcance pendiente de recuperación de contraseña y de operaciones administrativas antes de publicar el producto final.


La preparación posterior para Azure se documenta separadamente en [AZURE-RESULTADOS.md](AZURE-RESULTADOS.md) y `infrastructure/azure/README.md`. Sus pruebas amplían el cierre anterior; el paquete original del cierre mantiene su contenido histórico.
