# Reproducir y capturar el Sprint 4

## Copias de trabajo

- Backend: `D:\ProyectoArquitectura\.sprint4\backend`
- Frontend: `D:\ProyectoArquitectura\.sprint4\frontend`
- Evidencias: `D:\ProyectoArquitectura\Entregables\Sprint4-Refactorizacion`

Las carpetas originales de TrabajoParcial no se sustituyeron. Los cambios se prepararon en worktrees para preservar su estado local. La rama nueva no se publicó.

## Ejecutar el entorno

Docker Desktop debe estar iniciado. La máquina de esta verificación tiene aproximadamente 3 GB asignados a Docker; no ejecutar a la vez el entorno anterior y el de Sprint 4. Detener temporalmente los contenedores anteriores conserva sus datos; no usar `down -v`.

Desde PowerShell en la raíz del backend:

```powershell
./scripts/Start-Sprint4Docker.ps1 -Build
./scripts/Verify-Sprint4Docker.ps1
```

El primer script inicializa secretos locales si faltan y fija los puertos 4202/8087 y el contexto `../frontend`. El segundo fija explícitamente el proyecto `instalert-sprint4-test`, ejecuta las regresiones funcionales, las caídas de dependencias, la carga acotada, el ensayo de restauración y la colección Postman. Usa Python, Docker CLI y Postman CLI en PATH. Los JWT de las verificaciones Python solo permanecen en memoria.

Aplicación: `http://localhost:4202`; Gateway: `http://localhost:8087/api/v1`.

Los resultados generados por los scripts heredados conservan su nombre `sprint3-*.json`: son regresiones del Sprint 3 ejecutadas sobre el código nuevo; sus fechas y target identifican esta ejecución del Sprint 4.

## Pruebas Java dentro de Docker

```powershell
docker run --rm --mount 'type=bind,source=D:\ProyectoArquitectura\.sprint4\backend,target=/workspace' --mount 'type=volume,source=sprint4-maven-cache,target=/root/.m2' -w /workspace maven:3.9-eclipse-temurin-21 sh scripts/test-sprint4-backend.sh
```

En esta ejecución se reutilizó la caché local Maven mediante un bind mount a `.m2/repository`. El volumen del ejemplo permite reproducirlo sin depender de la ruta del usuario; puede requerir descargar las dependencias la primera vez. Los reportes quedan en `target/surefire-reports` de cada módulo.

## Pruebas frontend dentro de Docker

```powershell
docker run --rm --mount 'type=bind,source=D:\ProyectoArquitectura\.sprint4\frontend,target=/workspace' --mount 'type=volume,source=sprint4-frontend-node-modules,target=/workspace/node_modules' --mount 'type=bind,source=D:\ProyectoArquitectura\.sprint4\backend,target=/backend,readonly' -w /workspace node:24-bookworm-slim sh -lc 'sh /backend/scripts/test-sprint4-frontend.sh'
```

El cierre incluye mejoras de estilo oscuro e i18n español/inglés en las rutas activas, pruebas de formularios y pruebas de navegador. La refactorización inicial del 16/11 y el cierre visual del 28/11 se identifican por separado en RESULTADOS.md.

## Detener solo Sprint 4 y restaurar el entorno anterior

```powershell
docker compose --env-file .env.docker -p instalert-sprint4-test -f compose.yaml -f compose.sprint4-test.yaml stop
```

Después se pueden iniciar los contenedores previos conservados. En la sesión de trabajo se guardó la lista exacta en `D:\ProyectoArquitectura\.sprint4\previous-containers.json`; restaurarla no requiere recrear ni borrar sus volúmenes.

## Informe

- `REPORTE-REFACTORIZACION.md`: texto de 5.1.3 y 5.1.4, matriz de patrones, alcance y límites.
- `GUIA-DEFENSA-PATRONES.md`: respuestas breves sobre los patrones y dónde están usados.
- `RESULTADOS.md`: cifras verificadas y archivos que las sustentan.
- `CAPTURAS.md`: archivos y líneas para las capturas manuales.

La modificación del workflow es local. No presentar una ejecución antigua de GitHub Actions como evidencia de esta refactorización; la nueva ejecución remota se realizará después de autorizar la publicación.

## Pruebas completas con navegador Chromium — cierre local

Con el stack Sprint 4 saludable, desde el backend:

```powershell
./scripts/Test-Sprint4Browser.ps1
```

El runner usa la imagen oficial `mcr.microsoft.com/playwright:v1.64.1-noble` y el paquete `@playwright/test` de la misma versión, fijado en `frontend/e2e/package-lock.json`. Referencia técnica: https://playwright.dev/docs/docker.

El navegador abre `http://localhost:4202` y consulta las APIs reales a través de Nginx y Gateway; no se sustituyen respuestas de aplicación. El hostname localhost se resuelve hacia el host Docker exclusivamente en el navegador de pruebas, conservando el origen permitido y sin cambiar CORS del producto. Las coordenadas son sintéticas y suministradas por Chromium, por lo que no prueban un GPS físico.

Cada ejecución registra dos cuentas sintéticas con identificador único y contraseñas aleatorias mantenidas solo en memoria. Se prueban alta, login, perfil, consentimiento de contactos, comunidad y apoyo, reporte con PDF, descarga, monitoreo y cancelación. No usar datos personales reales para reproducirlas. No se borran cuentas o datos preexistentes. Las pruebas dejan sus datos sintéticos en la base local.

Resultados: `frontend/e2e/artifacts/results.json`; informe navegable: `frontend/e2e/artifacts/report/index.html`; capturas: `frontend/e2e/artifacts/screenshots`. No publicar contextos de error de ejecuciones fallidas: pueden incluir el formulario sintético. El paquete de cierre contiene únicamente la ejecución aprobada y capturas revisadas.

El entorno queda levantado al finalizar. No ejecutar la sección de parada salvo que se quiera detenerlo expresamente.
