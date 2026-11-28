#!/usr/bin/env bash
set -euo pipefail
[[ "${1:-}" == --apply ]] || { echo 'Provide --apply and the previous approved release.json'; exit 2; }
: "${2:?Provide previous immutable release manifest}"
export AZURE_REVISION_SUFFIX="rollback-$(date -u +%Y%m%d%H%M%S)"
exec bash "$(dirname "$0")/deploy.sh" --apply "$2"
