"""Destructive fault injection is restricted to the isolated emulator project."""
import json,os,subprocess,time,urllib.request,urllib.error,uuid
from datetime import datetime,timezone
from pathlib import Path
import verify_notifications_local as api
root=Path(__file__).resolve().parents[1]
api.base=os.environ.get('AZURE_TEST_API','http://127.0.0.1:4210/api/v1')
from urllib.parse import urlparse
if urlparse(api.base).hostname not in ('localhost','127.0.0.1'):raise ValueError('Only the isolated local emulator is allowed')
checks=[]
def check(name,condition=True):
 assert condition,name
 checks.append(name);print('PASS: '+name,flush=True)
def compose(*args):
 subprocess.run(['docker','compose','--env-file','target/azure-test.env','-p','instalert-azure-test','-f','compose.yaml','-f','compose.sprint4-test.yaml','-f','compose.azure-test.yaml',*args],cwd=root,check=True,stdout=subprocess.DEVNULL)
def request(path,token=None,data=None,expected=200,content=None):
 headers={}
 if token:headers['Authorization']='Bearer '+token
 if content:headers['Content-Type']=content
 try:
  with urllib.request.urlopen(urllib.request.Request(api.base+path,data=data,headers=headers),timeout=25) as r:status,body=r.status,r.read()
 except urllib.error.HTTPError as e:status,body=e.code,e.read()
 assert status==expected,(path,status,expected)
 return body
def readiness(expected):
 result=subprocess.run(['docker','exec','instalert-azure-test-ms-incidents-1','curl','--max-time','8','-s','-o','/dev/null','-w','%{http_code}','http://127.0.0.1:8084/actuator/health/readiness'],check=True,capture_output=True,text=True)
 assert result.stdout==str(expected),('readiness',result.stdout,expected)
def main():
 readiness(200);check('Database and Blob readiness healthy')
 owner,stranger=api.register('blob-owner'),api.register('blob-stranger')
 report=api.call('POST','/incidents',{'type':'Storage verification','severity':'LOW','address':'Synthetic test coordinates','description':'Azurite recovery test','latitude':-12.04,'longitude':-77.04,'timeReported':datetime.now(timezone.utc).isoformat()},owner['token'],expected=201)
 path='/incidents/'+str(report['id'])+'/evidences'
 pdf=b'%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF'
 boundary='test'+uuid.uuid4().hex
 multipart=('--'+boundary+'\r\nContent-Disposition: form-data; name="file"; filename="proof.pdf"\r\nContent-Type: application/pdf\r\n\r\n').encode()+pdf+('\r\n--'+boundary+'--\r\n').encode()
 evidence=json.loads(request(path,owner['token'],multipart,201,'multipart/form-data; boundary='+boundary))
 eid=evidence['id'];download=path+'/'+eid
 check('Upload transitions metadata to AVAILABLE',evidence['state']=='AVAILABLE')
 check('Owner download preserves exact bytes',request(download,owner['token'])==pdf)
 request(path,stranger['token'],expected=403);request(download,stranger['token'],expected=403);check('Other account cannot list or download evidence')
 try:urllib.request.urlopen('http://127.0.0.1:10000/devstoreaccount1/incident-evidence/incidents/'+eid)
 except urllib.error.HTTPError as e:check('Unsigned direct blob access denied',e.code in (403,409))
 else:raise AssertionError('Blob was publicly accessible')
 compose('restart','azurite','ms-incidents');time.sleep(8)
 for attempt in range(35):
  try:
   if request(download,owner['token'])==pdf:break
  except (AssertionError,urllib.error.URLError):time.sleep(2)
 else:raise AssertionError('Restart did not recover evidence')
 check('Evidence survives storage and service restart')
 try:
  compose('stop','azurite')
  request(path,owner['token'],multipart,503,'multipart/form-data; boundary='+boundary);check('Storage outage rejects upload with 503')
  rows=api.call('GET',path,token=owner['token']);check('Failed upload retained as FAILED metadata',any(x['state']=='FAILED' for x in rows))
  request(download,owner['token'],expected=503);check('Storage outage is not reported as missing evidence')
  readiness(503);check('Readiness detects storage outage')
 finally:
  compose('start','azurite')
 for attempt in range(25):
  try:
   if request(download,owner['token'])==pdf:break
  except (AssertionError,urllib.error.URLError):time.sleep(2)
 else:raise AssertionError('Storage recovery failed')
 check('Original evidence readable after receiver recovery')
 readiness(200);check('Readiness returns healthy after recovery')
 (root/'target/azure-storage-verification.json').write_text(json.dumps({'target':'Docker + Azurite, not Azure','passed':len(checks),'checks':checks,'reportId':report['id'],'evidenceId':eid,'checkedAt':datetime.now(timezone.utc).isoformat()},indent=2))
if __name__=='__main__':main()
