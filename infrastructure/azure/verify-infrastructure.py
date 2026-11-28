"""Offline consistency checks after Bicep compilation. These are not Azure what-if validation."""
import json,re
from pathlib import Path
root=Path(__file__).resolve().parent
for name in ['foundation','apps','database-init']:
 value=json.loads((root.parents[1]/'target/azure'/(name+'.json')).read_text())
 assert value.get('$schema') and value.get('resources'),name
foundation=(root/'foundation.bicep').read_text();apps=(root/'apps.bicep').read_text();container=(root/'container-app.bicep').read_text()
for invariant in ["allowBlobPublicAccess:false","allowSharedKeyAccess:false","publicNetworkAccess:'Disabled'","enableRbacAuthorization:true","adminUserEnabled:false","backupRetentionDays:backupRetentionDays"]:assert invariant in foundation,invariant
assert 'sslMode=VERIFY_IDENTITY' in apps and "publicIngress:i == 5" in apps
assert "allowInsecure:!publicIngress" in container and '/actuator/health' in container
print('PASS: three ARM templates and network, identity, TLS, backup and image configuration invariants')
