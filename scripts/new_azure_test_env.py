"""Create ignored local-only credentials for the isolated cloud-readiness Docker stack."""
from pathlib import Path
import argparse,secrets,os,base64
p=argparse.ArgumentParser();p.add_argument('--output',default='target/azure-test.env');p.add_argument('--frontend-context',default='../frontend');a=p.parse_args()
values={}
for service in ['ACCOUNT','EMERGENCIES','INCIDENTS','COMMUNITIES','MONOLITH']:
 for suffix in ['DB_PASSWORD','DB_ROOT_PASSWORD']:values[service+'_'+suffix]=secrets.token_urlsafe(32)
values.update(ACCOUNT_JWT_SECRET=base64.b64encode(secrets.token_bytes(48)).decode(),NOTIFICATIONS_INTERNAL_KEY=secrets.token_urlsafe(48),FRONTEND_BUILD_CONTEXT=a.frontend_context,FRONTEND_DOCKER_PORT='4210',GATEWAY_DOCKER_PORT='8088',AZURITE_DOCKER_PORT='10000')
path=Path(a.output);path.parent.mkdir(parents=True,exist_ok=True)
if path.exists():raise SystemExit('Refusing to rotate existing test database credentials. Reuse the existing env file.')
path.write_text(''.join(k+'='+v+'\n' for k,v in values.items()));os.chmod(path,0o600)
print('Created ignored local Docker configuration:',path)
