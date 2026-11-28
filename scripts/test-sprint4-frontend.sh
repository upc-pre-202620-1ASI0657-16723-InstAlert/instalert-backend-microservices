#!/bin/sh
# Execute inside node:24-bookworm-slim with frontend mounted at /workspace.
set -eu
npm ci --no-audit --no-fund
for suite in app-language account emergencies sprint3 contacts reports dashboard maps communities profile; do
  npm run "test:$suite"
done
npm run build
