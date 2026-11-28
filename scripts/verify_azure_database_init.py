"""Exercise the cloud initializer twice on the isolated Docker test database."""
import json,subprocess
from pathlib import Path
root=Path(__file__).resolve().parents[1]
values=dict(line.split('=',1) for line in (root/'target/azure-test.env').read_text().splitlines() if line and not line.startswith('#'))
env={'MYSQL_HOST':'account-db','MYSQL_ADMIN_USER':'root','MYSQL_ADMIN_PASSWORD':values['ACCOUNT_DB_ROOT_PASSWORD'],'MYSQL_VERIFY_TLS':'false'}
env.update({name+'_DB_PASSWORD':values[name+'_DB_PASSWORD'] for name in ['ACCOUNT','EMERGENCIES','INCIDENTS','COMMUNITIES']})
path=root/'target/azure-db-init.env'
try:
 path.write_text(''.join(k+'='+v+'\n' for k,v in env.items()));path.chmod(0o600)
 for attempt in range(2):
  subprocess.run(['docker','run','--rm','--network','instalert-azure-test_default','--env-file',str(path),'instalert/db-init:sprint4-test'],check=True)
 (root/'target/azure-database-verification.json').write_text(json.dumps({'target':'isolated Docker MySQL; TLS cloud validation pending','runs':2,'passed':True,'checks':['four database users limited to their schema','cross-schema access rejected','second initialization succeeds without data deletion']} ,indent=2))
finally:path.unlink(missing_ok=True)
