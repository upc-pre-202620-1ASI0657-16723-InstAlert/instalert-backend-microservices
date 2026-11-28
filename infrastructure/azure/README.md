# InstAlert — preparación de Azure (Sprint 4)

Estado: código y configuración locales. Ningún recurso Azure se creó y ningún cambio se publicó en GitHub durante esta preparación. Los resultados reproducibles están en `docs/sprint4/AZURE-RESULTADOS.md`.

## Arquitectura y decisión

Se propone Azure Container Apps para ejecutar las mismas imágenes Docker probadas, incluido el frontend Angular servido por Nginx. Sustituye la propuesta anterior de App Service + Static Web Apps; el informe y el diagrama objetivo deben reflejar esta decisión antes de presentar el despliegue. No se afirma que Azure esté desplegado.

Solo el frontend tiene ingress público y exige HTTPS. Nginx sirve la aplicación y `/docs/`, y reenvía `/api/v1` al Gateway interno. Los cuatro microservicios y el Gateway tienen ingress interno. Las llamadas internas usan HTTP dentro del entorno Container Apps; no se afirma TLS extremo a extremo interno.

ACR Basic tiene administrador deshabilitado. Identidades administradas separan extracción de imágenes, ejecución y preparación de bases. Key Vault usa RBAC por secreto; su endpoint permite red pública autenticada, no es un endpoint privado. MySQL Flexible 8.4 y Blob usan red privada. Blob no permite acceso anónimo ni claves compartidas. Incidents accede al contenedor con su identidad y conserva la autorización de descarga en el servicio.

Por presupuesto académico, se propone un servidor MySQL con cuatro bases y cuatro usuarios independientes. Esto representa aislamiento lógico, no cuatro servidores físicos ni alta disponibilidad. El inicializador verifica rechazos de acceso entre esquemas. Cada servicio ejecuta sus migraciones Flyway.

Se mantienen outbox y entrega HTTP autenticada. No se incorporan Service Bus, push a dispositivos, proximidad o clasificación validada de riesgo por el hecho de preparar Azure.

## Qué valida el trabajo local

Docker + Azurite verifica el adaptador Blob, bytes, privacidad de acceso, autorización, errores, compensación y recuperación. No reproduce Azure RBAC, identidad administrada, certificados públicos, private endpoints ni cuotas. Bicep compila y Actionlint valida el workflow; esto no equivale a Azure what-if ni a una ejecución de GitHub Actions.

## Repetir la validación (desde backend; Bash/WSL o runner Linux)

Requiere Docker, Python 3, Node 24 y Java 21/Maven. Frontend debe estar en `../frontend`.

```bash
bash scripts/test-sprint4-backend.sh
(cd ../frontend && npm ci --no-audit --no-fund && npm test && npm run build)
docker build -f infrastructure/azure/tools.Dockerfile -t instalert/azure-tools:local .
docker run --rm -v "$PWD:/workspace" instalert/azure-tools:local bash infrastructure/azure/validate-local.sh
python3 scripts/new_azure_test_env.py --output target/azure-test.env --frontend-context ../frontend
# Si el archivo ya existe, conservarlo: las bases existentes necesitan las mismas claves.
docker compose --env-file target/azure-test.env -p instalert-azure-test -f compose.yaml -f compose.sprint4-test.yaml -f compose.azure-test.yaml up -d --build --wait --wait-timeout 300
docker build -f infrastructure/azure/db-init/Dockerfile -t instalert/db-init:sprint4-test .
python3 scripts/verify_azure_database_init.py
python3 scripts/verify_azure_storage.py
python3 infrastructure/azure/smoke.py http://127.0.0.1:4210
```

Para la integración Java activar `-Pazure-storage-it` y `AZURITE_CONNECTION_STRING` apuntando exclusivamente a devstoreaccount1 de Azurite (ver compose.azure-test.yaml). La prueba crea y elimina su propio contenedor de pruebas, nunca contenedores reales. Ejecutar Chromium con la receta del workflow `azure-release.yml`; en Windows Docker usar host.docker.internal y la configuración E2E existente, en Linux `--network host` y `E2E_DIRECT_HOST=true`.

El script de fallos controla exclusivamente el proyecto `instalert-azure-test`; reinicia Incidents y Azurite, detiene Azurite y lo recupera mediante finally. No borrar volúmenes para probar persistencia. En equipos con poca RAM ejecutar las suites en secuencia, con las aplicaciones detenidas durante compilación; iniciar solo Azurite para su integración Java.

## Preparación de la suscripción (pendiente, no ejecutada)

1. Elegir suscripción, región disponible, presupuesto y alertas de costo. Confirmar disponibilidad MySQL 8.4/SKU y cuotas de Container Apps. Los recursos no son gratuitos por estar sin tráfico; minReplicas=1 y private endpoints pueden generar costo.
2. Usar Azure CLI 2.79.0 o posterior, extensión estable containerapp y Bicep v0.49.2. Registrar proveedores Microsoft.App, ContainerRegistry, KeyVault, DBforMySQL, Network, OperationalInsights y ManagedIdentity según permisos de la suscripción.
3. Preparar siete secretos en un JSON privado fuera de Git: `mysql-admin-password`, `account-db-password`, `emergencies-db-password`, `incidents-db-password`, `communities-db-password`, `account-jwt-secret`, `notifications-internal-key`. Contraseñas y clave interna: al menos 32 caracteres aleatorios. JWT: Base64 estándar de al menos 32 bytes aleatorios (48 recomendado), no Base64 URL-safe. Usar credenciales exclusivas de este entorno.
4. Exportar AZURE_RESOURCE_GROUP, AZURE_LOCATION, AZURE_PREFIX y AZURE_BOOTSTRAP_SECRETS_FILE. Revisar `foundation.bicep` y ejecutar **solo con autorización de despliegue** `bash infrastructure/azure/bootstrap.sh --apply`. Crea el grupo y la infraestructura; imprime what-if antes de aplicarlo. Esperar la propagación de permisos RBAC antes de lanzar la primera release. La identidad de bootstrap necesita permisos para crear recursos y asignar roles. El pipeline de aplicación no ejecuta bootstrap.
5. Crear una aplicación/identidad de federación para GitHub OIDC con issuer `https://token.actions.githubusercontent.com`, audience `api://AzureADTokenExchange` y subject exacto `repo:upc-pre-202620-1ASI0657-16723-InstAlert/instalert-backend-microservices:environment:azure-demo`. No usar comodines. Conceder Contributor al grupo y AcrPush al registro según el mínimo necesario; no darle Owner ni acceso general a los secretos. Verificar permisos de uso de las identidades y de lectura de outputs del deployment.
6. Crear GitHub Environment `azure-demo` con revisores y restricciones a main/release/*. Variables: AZURE_CLIENT_ID, AZURE_TENANT_ID, AZURE_SUBSCRIPTION_ID, AZURE_RESOURCE_GROUP, AZURE_PREFIX. Si frontend es privado, crear FRONTEND_READ_TOKEN como secreto del repositorio backend (el job verify no usa el environment), de solo lectura para el repositorio frontend; github.token no accede automáticamente a otro repositorio privado.

No incluir archivos .env, JSON de secretos, datos privados, dumps o sesiones en commits, imágenes ni artefactos del pipeline. Guardar las claves en un gestor y eliminar copias temporales cuando ya no sean necesarias.

## Release de la misma versión probada

Consolidar ambos repositorios antes de ejecutar el workflow. `frontend_commit` exige SHA completo. El backend usa github.sha de la ejecución. La opción predeterminada `validate-only` no inicia sesión en Azure. Ejecuta pruebas, construye imágenes, prueba esas imágenes y guarda el conjunto. El job protegido posterior carga esas mismas imágenes; no recompila. `publish-and-plan` publica en ACR y ejecuta what-if; por tanto también modifica ACR. `deploy` ejecuta inicialización, despliega y comprueba revisión preparada y smoke HTTPS.

`release.json` registra los dos SHA y siete digests; rechaza tags, imágenes de otro servicio o registro y conjuntos incompletos. Conservarlo como evidencia y referencia de reversión. Los cambios locales sin commit todavía no constituyen una release identificable por SHA. No generar un manifiesto de publicación para este árbol sin commits.

## Migración de datos y evidencias existentes

Un despliegue nuevo crea esquemas vacíos. No copia automáticamente los datos locales. Antes de migrar datos reales: detener escrituras, respaldar las cuatro bases y el volumen incident-evidence, verificar restauración en un entorno aislado, restaurar datos y tablas Flyway sin alterar UUID de cuentas, vínculos ni claves de deduplicación. Copiar cada evidencia AVAILABLE al blob `incidents/<UUID>` preservando su identificador y sus bytes; comparar SHA-256 y tamaño antes de habilitar el proveedor azure. No marcar una evidencia disponible sin su objeto. La selección del adaptador no migra archivos por sí sola. Conservar backup hasta validar el corte. No sobrescribir objetos con contenido distinto ni ejecutar el corte mientras el monolito pueda escribir.

## Validación en Azure antes de declarar listo el despliegue

- What-if y aprovisionamiento real sin errores; DNS privado y TLS VERIFY_IDENTITY de MySQL.
- Acceso administrado a Blob y Key Vault, acceso anónimo y otros servicios rechazado, secretos no expuestos.
- Frontend HTTPS, API y cuatro contratos accesibles por su origen; backend sin ingress público.
- Repetir los siete recorridos de navegador con cuentas sintéticas en la URL desplegada y revisar i18n. El smoke del pipeline es de solo lectura y no sustituye estos recorridos completos en cloud.
- Logs correlacionados sin cuerpos, JWT ni claves; readiness refleja dependencia de DB/Blob y liveness no reinicia por caída de una dependencia.
- Verificar persistencia tras cambio de revisión; probar recuperación y medir latencia/errores sin atribuir a Azurite resultados de Azure.
- Restauración puntual de MySQL en servidor nuevo (no restauración destructiva del actual), recuperación Blob mediante versiones/soft-delete y comprobación funcional. Retención: MySQL 7 días por defecto, ajustable hasta 35; Blob 14 días. Backups configurados no significan restauración probada.

## Reversión

Guardar la release anterior. `bash infrastructure/azure/rollback.sh --apply ruta/release-anterior.json` reutiliza sus digests y genera otro sufijo de revisión. Reejecuta el inicializador de usuarios: las mismas claves vigentes deben ser válidas. No revierte migraciones SQL ni borra datos. Usar cambios de esquema compatibles con ambas versiones; una migración destructiva requiere plan independiente, backup verificado y ventana de mantenimiento. Un cambio de JWT invalida sesiones; coordinar rotaciones.

## Evidencias para el informe

Capturas locales: siete pruebas de navegador, Swagger de los cuatro servicios, resumen de almacenamiento y resultados de infraestructura. Después de publicar/autorización: ejecución Actions verde con sus SHA, artefacto release.json, revisión ACA lista, HTTPS y verificación de recuperación. No usar capturas locales como evidencia de un despliegue público ya realizado.

Referencias: [Azure Blob Java](https://learn.microsoft.com/en-us/azure/storage/blobs/storage-java-how-to-use-blob-storage), [OIDC GitHub](https://learn.microsoft.com/en-us/azure/developer/github/connect-from-azure-openid-connect), [identidades ACA](https://learn.microsoft.com/en-us/azure/container-apps/managed-identity), [TLS MySQL](https://learn.microsoft.com/en-us/azure/mysql/flexible-server/how-to-connect-tls-ssl).
