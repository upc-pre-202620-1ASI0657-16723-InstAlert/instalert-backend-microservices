param([switch]$Build)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
Push-Location $root
try {
 if(-not (Test-Path .env.docker)){ & "$PSScriptRoot/Initialize-DockerLocal.ps1" }
 $lines=@([IO.File]::ReadAllLines((Join-Path $root '.env.docker')))
 foreach($pair in @('FRONTEND_DOCKER_PORT=4202','GATEWAY_DOCKER_PORT=8087','FRONTEND_BUILD_CONTEXT=../frontend')){
  $key=$pair.Split('=')[0]
  $lines=@($lines | Where-Object { $_ -notmatch ('^'+$key+'=') })+$pair
 }
 [IO.File]::WriteAllLines((Join-Path $root '.env.docker'),$lines)
 $compose=@('compose','--env-file','.env.docker','-p','instalert-sprint4-test','-f','compose.yaml','-f','compose.sprint4-test.yaml')
 if($Build){
  $previousParallel=$env:COMPOSE_PARALLEL_LIMIT
  try{$env:COMPOSE_PARALLEL_LIMIT='1'; & docker @compose build; if($LASTEXITCODE -ne 0){throw 'Docker build failed'}}finally{$env:COMPOSE_PARALLEL_LIMIT=$previousParallel}
 }
 & docker @compose up -d --wait --wait-timeout 240
 if($LASTEXITCODE -ne 0){throw 'Docker startup failed'}
} finally {Pop-Location}
