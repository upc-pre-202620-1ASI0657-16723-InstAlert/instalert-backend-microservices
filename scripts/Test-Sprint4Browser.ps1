param()
$ErrorActionPreference='Stop'
$backendRoot=Split-Path $PSScriptRoot -Parent
$browserRoot=[IO.Path]::GetFullPath((Join-Path $backendRoot '../frontend/e2e'))
if (-not (Test-Path -LiteralPath (Join-Path $browserRoot 'package-lock.json'))) { throw 'Missing frontend/e2e package-lock.json' }
& docker run --rm --shm-size=256m --mount "type=bind,source=$browserRoot,target=/work" --mount 'type=volume,source=sprint4-e2e-node-modules,target=/work/node_modules' -w /work mcr.microsoft.com/playwright:v1.64.1-noble sh -lc 'npm ci --no-audit --no-fund && npx playwright test'
if($LASTEXITCODE -ne 0){throw 'Browser journeys failed. Inspect frontend/e2e/artifacts.'}
