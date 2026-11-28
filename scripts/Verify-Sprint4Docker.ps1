param([switch]$SkipPostman)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
Push-Location $root
$previousProject=$env:COMPOSE_PROJECT_NAME
$previousFiles=$env:COMPOSE_FILE
$previousUrl=$env:INTEGRATION_BASE_URL
try {
 $env:COMPOSE_PROJECT_NAME='instalert-sprint4-test'
 $env:COMPOSE_FILE='compose.yaml;compose.sprint4-test.yaml'
 $env:INTEGRATION_BASE_URL='http://127.0.0.1:4202/api/v1'
 New-Item -ItemType Directory -Force target/local-run | Out-Null
 foreach($script in @('verify_sprint3_docker.py','verify_sprint4_resilience.py','verify_sprint3_quality.py','verify_sprint3_restore.py')) {
  python "scripts/$script"
  if($LASTEXITCODE -ne 0){throw "Verification failed: $script"}
 }
 & docker compose --env-file .env.docker up -d --wait --wait-timeout 240
 if($LASTEXITCODE -ne 0){throw 'Services did not recover after restart checks'}
 if(-not $SkipPostman){
  postman collection run docs/postman/sprint3/InstAlert-Sprint3.postman_collection.json --env-var baseUrl=http://127.0.0.1:8087/api/v1 --working-dir docs/postman/sprint3 --no-report-events --reporters cli,junit --reporter-junit-export target/local-run/sprint4-postman.xml
  if($LASTEXITCODE -ne 0){throw 'Postman failed'}
 }
} finally {
 $env:COMPOSE_PROJECT_NAME=$previousProject
 $env:COMPOSE_FILE=$previousFiles
 $env:INTEGRATION_BASE_URL=$previousUrl
 Pop-Location
}
