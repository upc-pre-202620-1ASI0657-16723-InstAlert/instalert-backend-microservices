#!/usr/bin/env bash
set -euo pipefail
# This script is prepared only; running --apply changes Azure resources.
action="${1:---what-if}"
release="${2:?Provide an approved release.json}"
: "${AZURE_RESOURCE_GROUP:?}" "${AZURE_PREFIX:?}"
[[ "$action" == --what-if || "$action" == --apply ]] || { echo 'Use --what-if or --apply'; exit 2; }
[[ "$AZURE_PREFIX" =~ ^[a-z][a-z0-9-]{1,15}[a-z0-9]$ ]] || { echo 'Invalid resource prefix'; exit 2; }
root="$(cd "$(dirname "$0")" && pwd)"
task_tmp="$(mktemp -d)"; chmod 700 "$task_tmp"; trap 'rm -rf -- "$task_tmp"' EXIT
az deployment group show --resource-group "$AZURE_RESOURCE_GROUP" --name "$AZURE_PREFIX-foundation" --query properties.outputs --output json > "$task_tmp/outputs.json"
python3 - "$task_tmp/outputs.json" "$task_tmp/foundation.json" <<'PY'
import json,sys
from pathlib import Path
v=json.loads(Path(sys.argv[1]).read_text());Path(sys.argv[2]).write_text(json.dumps({k:x['value'] for k,x in v.items()}))
PY
registry="$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1]))["registryHost"])' "$task_tmp/foundation.json")"
python3 "$root/release.py" "$release" --registry "$registry"
python3 - "$AZURE_PREFIX" "$task_tmp/foundation.json" "$release" "$task_tmp" <<'PY'
import json,sys,os
from pathlib import Path
prefix=sys.argv[1];foundation=json.loads(Path(sys.argv[2]).read_text());release=json.loads(Path(sys.argv[3]).read_text());dest=Path(sys.argv[4])
revision=os.environ.get('AZURE_REVISION_SUFFIX','r'+release['backendCommit'][:10]+'-'+release['frontendCommit'][:8])
if not __import__('re').fullmatch('[a-z][a-z0-9-]{1,50}[a-z0-9]',revision):raise ValueError('Invalid revision suffix')
base={'prefix':{'value':prefix},'foundation':{'value':foundation}}
for name,params in [('apps',dict(base,images={'value':release['images']},revisionSuffix={'value':revision})),('init',dict(base,image={'value':release['images']['db-init']}))]:
 (dest/(name+'.parameters.json')).write_text(json.dumps({'$schema':'https://schema.management.azure.com/schemas/2019-04-01/deploymentParameters.json#','contentVersion':'1.0.0.0','parameters':params}))
PY
if [[ "$action" == --what-if ]]; then
 az deployment group what-if --resource-group "$AZURE_RESOURCE_GROUP" --template-file "$root/database-init.bicep" --parameters "@$task_tmp/init.parameters.json"
 az deployment group what-if --resource-group "$AZURE_RESOURCE_GROUP" --template-file "$root/apps.bicep" --parameters "@$task_tmp/apps.parameters.json"
 exit
fi
az deployment group create --resource-group "$AZURE_RESOURCE_GROUP" --name "$AZURE_PREFIX-db-init" --template-file "$root/database-init.bicep" --parameters "@$task_tmp/init.parameters.json" --output none
execution="$(az containerapp job start -g "$AZURE_RESOURCE_GROUP" -n "$AZURE_PREFIX-db-init" --query name -o tsv)"
status=''
for attempt in $(seq 1 60); do
 status="$(az containerapp job execution show -g "$AZURE_RESOURCE_GROUP" -n "$AZURE_PREFIX-db-init" --job-execution-name "$execution" --query properties.status -o tsv)"
 [[ "$status" != Failed ]] || { echo 'Database initialization failed; applications were not deployed'; exit 1; }
 [[ "$status" != Succeeded ]] || break
 sleep 5
done
[[ "$status" == Succeeded ]] || { echo 'Database initialization timed out'; exit 1; }
az deployment group create --resource-group "$AZURE_RESOURCE_GROUP" --name "$AZURE_PREFIX-apps" --template-file "$root/apps.bicep" --parameters "@$task_tmp/apps.parameters.json" --output none
for app in ms-account ms-emergencies ms-incidents ms-communities api-gateway frontend; do
 ready=false
 for attempt in $(seq 1 60); do
  az containerapp show -g "$AZURE_RESOURCE_GROUP" -n "$AZURE_PREFIX-$app" --query properties -o json > "$task_tmp/app.json"
  if python3 -c 'import json,sys;v=json.load(open(sys.argv[1]));sys.exit(not(v.get("latestRevisionName") and v.get("latestRevisionName")==v.get("latestReadyRevisionName")))' "$task_tmp/app.json"; then ready=true; break; fi
  sleep 5
 done
 [[ "$ready" == true ]] || { echo "Readiness failed: $app"; exit 1; }
done
url="$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1]))["frontendUrl"])' "$task_tmp/foundation.json")"
python3 "$root/smoke.py" "$url"
echo "Deployment verified: $url"
