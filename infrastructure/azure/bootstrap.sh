#!/usr/bin/env bash
set -euo pipefail
# Manual first provisioning. Never called by the normal application release workflow.
[[ "${1:-}" == --apply ]] || { echo 'Review README.md and run with --apply to create Azure resources'; exit 2; }
: "${AZURE_RESOURCE_GROUP:?}" "${AZURE_LOCATION:?}" "${AZURE_PREFIX:?}" "${AZURE_BOOTSTRAP_SECRETS_FILE:?}"
root="$(cd "$(dirname "$0")" && pwd)"
task_params="$(mktemp)"; chmod 600 "$task_params"; trap 'rm -f -- "$task_params"' EXIT
python3 - "$AZURE_BOOTSTRAP_SECRETS_FILE" "$AZURE_PREFIX" "$task_params" <<'PY'
import json,sys,re,base64
from pathlib import Path
secrets=json.loads(Path(sys.argv[1]).read_text());prefix=sys.argv[2]
if not re.fullmatch('[a-z][a-z0-9-]{1,15}[a-z0-9]',prefix):raise ValueError('Invalid prefix')
names=['mysql-admin-password','account-db-password','emergencies-db-password','incidents-db-password','communities-db-password','account-jwt-secret','notifications-internal-key']
for name in names:
 if not isinstance(secrets.get(name),str) or len(secrets[name])<32:raise ValueError('Use at least 32 characters: '+name)
 if secrets[name].startswith('REPLACE'):raise ValueError('Replace all sample secrets')
if len(base64.b64decode(secrets['account-jwt-secret'],validate=True))<32:raise ValueError('JWT secret must be standard Base64 encoding at least 32 random bytes')
Path(sys.argv[3]).write_text(json.dumps({'parameters':{'prefix':{'value':prefix},'bootstrapSecrets':{'value':secrets},'mysqlAdministratorPassword':{'value':secrets['mysql-admin-password']}}}))
PY
az group create -n "$AZURE_RESOURCE_GROUP" -l "$AZURE_LOCATION" --output none
az deployment group what-if -g "$AZURE_RESOURCE_GROUP" --template-file "$root/foundation.bicep" --parameters "@$task_params"
az deployment group create -g "$AZURE_RESOURCE_GROUP" --name "$AZURE_PREFIX-foundation" --template-file "$root/foundation.bicep" --parameters "@$task_params" --output none
echo 'Foundation created. Configure OIDC and publish an approved application release next.'
