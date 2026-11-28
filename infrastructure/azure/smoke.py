"""Read-only deployed smoke: HTTPS, readiness and all four public API contracts."""
import json,sys,urllib.request,urllib.error,ssl
from urllib.parse import urlparse
url=sys.argv[1].rstrip('/')
if urlparse(url).scheme!='https' and not url.startswith(('http://localhost:','http://127.0.0.1:')):raise SystemExit('Cloud verification requires HTTPS')
for path in ['/healthz','/docs/','/docs/specs/account.json','/docs/specs/emergencies.json','/docs/specs/incidents.json','/docs/specs/communities.json']:
 with urllib.request.urlopen(url+path,timeout=25) as response:
  if response.status!=200:raise RuntimeError('Smoke failed: '+path)
  if path.endswith('.json'):
   spec=json.load(response)
   if not spec.get('openapi') or not spec.get('paths'):raise RuntimeError('Invalid API contract')
 print('PASS',path)
try:urllib.request.urlopen(url+'/api/v1/account/me',timeout=15)
except urllib.error.HTTPError as error:
 if error.code!=401:raise
else:raise RuntimeError('Unauthenticated account access must be rejected')
print('PASS unauthenticated API access rejected')
