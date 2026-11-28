#!/usr/bin/env bash
set -euo pipefail
: "${AZURE_RESOURCE_GROUP:?}" "${AZURE_PREFIX:?}" "${BACKEND_COMMIT:?}" "${FRONTEND_COMMIT:?}"
root="$(cd "$(dirname "$0")" && pwd)"
[[ "$BACKEND_COMMIT" =~ ^[0-9a-f]{40}$ && "$FRONTEND_COMMIT" =~ ^[0-9a-f]{40}$ ]] || { echo 'Use full commit SHAs'; exit 2; }
task_tmp="$(mktemp -d)"; trap 'rm -rf -- "$task_tmp"' EXIT
az deployment group show -g "$AZURE_RESOURCE_GROUP" -n "$AZURE_PREFIX-foundation" --query properties.outputs -o json > "$task_tmp/foundation.json"
registry_name="$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1]))["registryName"]["value"])' "$task_tmp/foundation.json")"
registry="$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1]))["registryHost"]["value"])' "$task_tmp/foundation.json")"
az acr login -n "$registry_name"
for name in account emergencies incidents communities gateway frontend db-init; do
 if [[ "$name" == frontend ]]; then source_commit="$FRONTEND_COMMIT"; else source_commit="$BACKEND_COMMIT"; fi
 local_image="instalert/$name:sprint4-test"
 remote="$registry/instalert/$name:$source_commit"
 local_id="$(docker image inspect "$local_image" --format '{{.Id}}')"
 docker tag "$local_image" "$remote"
 docker push "$remote"
 docker image inspect "$remote" --format '{{json .RepoDigests}}' > "$task_tmp/digests.json"
 digest="$(python3 -c 'import json,sys;v=json.load(open(sys.argv[1]));print(next(x for x in v if x.startswith(sys.argv[2]+"/instalert/")))' "$task_tmp/digests.json" "$registry")"
 docker pull "$digest"
 [[ "$(docker image inspect "$digest" --format '{{.Id}}')" == "$local_id" ]] || { echo 'Pushed image differs from tested image'; exit 1; }
 printf '%s' "$digest" > "$task_tmp/$name.digest"
done
python3 - "$task_tmp" "$BACKEND_COMMIT" "$FRONTEND_COMMIT" <<'PY'
import json,sys,datetime
from pathlib import Path
root=Path(sys.argv[1]);value={'schemaVersion':1,'backendCommit':sys.argv[2],'frontendCommit':sys.argv[3],'builtAt':datetime.datetime.now(datetime.timezone.utc).isoformat(),'images':{p.stem:p.read_text() for p in root.glob('*.digest')}}
Path('target/azure-release').mkdir(parents=True,exist_ok=True);Path('target/azure-release/release.json').write_text(json.dumps(value,indent=2)+'\n')
PY
python3 "$root/release.py" target/azure-release/release.json --registry "$registry"
