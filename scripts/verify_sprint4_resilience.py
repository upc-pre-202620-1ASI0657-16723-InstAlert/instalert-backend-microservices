"""Sprint 4 resilience checks. Synthetic users; tokens remain in memory."""
import json, os, subprocess, time
from datetime import datetime, timezone, timedelta
from pathlib import Path
import verify_notifications_local as api
ROOT=Path(__file__).resolve().parents[1]
api.base=os.environ.get('INTEGRATION_BASE_URL','http://127.0.0.1:4202/api/v1')
DC=['docker','compose','--env-file','.env.docker']
checks=[]
def dc(*args):
 return subprocess.check_output(DC+list(args),cwd=ROOT,text=True)
def check(name,ok=True):
 assert ok,name
 checks.append(name);print('PASS:',name,flush=True)
def ready(service):
 for _ in range(100):
  if 'healthy' in dc('ps','--format','{{.Health}}',service): return
  time.sleep(1)
 raise AssertionError(service+' did not recover')
def recovered(path,token):
 for _ in range(50):
  try:return api.call('GET',path,token=token)
  except Exception:time.sleep(1)
 raise AssertionError('Dependency circuit did not recover')
def main():
 assert os.environ.get('COMPOSE_PROJECT_NAME')=='instalert-sprint4-test','Set isolated Sprint 4 Compose project before stopping services'
 owner,recipient=api.register('sprint4-owner'),api.register('sprint4-recipient')
 a,b=owner['token'],recipient['token']
 link=api.call('POST','/communities/contacts',{'accountId':recipient['accountId']},a,expected=201)['id']
 api.call('PUT','/communities/contacts/'+link+'/accept',{},b,expected=204)
 api.call('POST','/communities/monitoring-grants',{'accountId':recipient['accountId'],'scope':'EMERGENCY_STATUS','expiresAt':(datetime.now(timezone.utc)+timedelta(hours=1)).isoformat()},a,expected=201)
 alert,_,_=api.create(owner)
 path='/communities/monitoring/'+owner['accountId']
 check('Authorized monitoring returns actual alert',any(x['id']==alert['id'] for x in api.call('GET',path,token=b)))
 try:
  dc('stop','ms-emergencies')
  for _ in range(4):api.call('GET',path,token=b,expected=503)
  check('Unavailable Emergencies returns 503 without fabricated monitoring data')
  api.call('GET',path,token=a,expected=403)
  check('Dependency outage does not bypass monitoring consent')
 finally:dc('start','ms-emergencies')
 ready('ms-emergencies')
 check('Monitoring circuit recovers to actual alert',any(x['id']==alert['id'] for x in recovered(path,b)))
 try:
  dc('stop','ms-account')
  for resource in ['/incidents','/communities','/emergencies']:
   for _ in range(4):api.call('GET',resource,token=a,expected=503)
   check(resource+' rejects access while Account is unavailable')
 finally:dc('start','ms-account')
 ready('ms-account')
 for resource in ['/incidents','/communities','/emergencies']:
  recovered(resource,a);check(resource+' recovers authenticated access')
 api.call('GET','/incidents',token='invalid-jwt',expected=401)
 check('Invalid credentials remain unauthorized after recovery')
 report={'checkedAt':datetime.now(timezone.utc).isoformat(),'target':api.base,'passed':len(checks),'checks':checks,'scope':'Real container stop/start; process-local resilience; no production capacity claim'}
 (ROOT/'target/local-run/sprint4-resilience.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
 print('Passed',len(checks),'resilience checks')
if __name__=='__main__':main()
