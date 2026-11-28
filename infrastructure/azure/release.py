"""Release contract: immutable image digests + exact source commits. No Azure credentials."""
import argparse,json,re,sys
from pathlib import Path
KEYS={'account','emergencies','incidents','communities','gateway','frontend','db-init'}
def validate(value,registry=None):
 if value.get('schemaVersion')!=1:raise ValueError('Unsupported release schema')
 for key in ['backendCommit','frontendCommit']:
  if not re.fullmatch('[0-9a-f]{40}',value.get(key,'')):raise ValueError('Pin full commit SHA: '+key)
 images=value.get('images',{})
 if set(images)!=KEYS:raise ValueError('Release must contain all seven image digests')
 for name,image in images.items():
  if not re.fullmatch(r'[a-z0-9.-]+/instalert/[a-z-]+@sha256:[0-9a-f]{64}',image):raise ValueError('Use immutable ACR digest: '+name)
  if '/instalert/'+name+'@' not in image:raise ValueError('Image does not match service: '+name)
  if registry and not image.startswith(registry+'/'):raise ValueError('Unexpected registry')
 return value
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('file');p.add_argument('--registry');a=p.parse_args()
 try:validate(json.loads(Path(a.file).read_text()),a.registry)
 except (ValueError,KeyError) as error:print(str(error),file=sys.stderr);sys.exit(1)
 print('PASS: exact commits and all image digests validated')
