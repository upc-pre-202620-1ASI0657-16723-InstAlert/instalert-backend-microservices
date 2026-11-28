#!/usr/bin/env bash
set -euo pipefail
bicep --version
actionlint --version
mkdir -p target/azure
for template in foundation apps database-init; do
 bicep build "infrastructure/azure/$template.bicep" --outfile "target/azure/$template.json"
done
for script in infrastructure/azure/*.sh; do bash -n "$script"; done
python3 infrastructure/azure/verify-infrastructure.py
python3 -m unittest discover -s infrastructure/azure/tests -p 'test_*.py'

actionlint -shellcheck= -pyflakes= .github/workflows/azure-release.yml

echo 'PASS: Bicep, Bash syntax, release contracts and GitHub Actions workflow validated offline'
