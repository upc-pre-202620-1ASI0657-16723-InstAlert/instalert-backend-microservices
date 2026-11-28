"""Package final local Azure readiness evidence; never includes .env or sessions."""
from pathlib import Path
import hashlib,json,re,shutil,subprocess,zipfile,html
root=Path(__file__).resolve().parents[1];work=root.parents[1];front=root.parent/'frontend'
dest=work/'Entregables/Azure-Preparacion-2026-11-28'
checks=json.loads((root/'target/azure-storage-verification.json').read_text(encoding='utf-8'))
assert checks['passed']==12
browser=json.loads((front/'e2e/artifacts/results.json').read_text(encoding='utf-8'))
assert browser['stats']['expected']==7 and not any(browser['stats'][k] for k in ['unexpected','flaky','skipped'])
assert json.loads((root/'target/azure-database-verification.json').read_text())['passed']
assert 'validated offline' in (root.parent/'azure-infrastructure-tests.log').read_text(encoding='utf-8')
dest.mkdir(parents=True,exist_ok=True)
def copy(source,target):
 target=dest/target;target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(source,target)
for name in ['azure-backend-tests.log','azure-blob-integration-tests.log','azure-frontend-tests.log','azure-browser-tests.log','azure-storage-tests.log','azure-infrastructure-tests.log','azure-db-init-tests.log','azure-http-smoke.log','azure-ca-verification.log','azure-restore-local.log','azure-restored-http-smoke.log']:
 source=root.parent/name
 text=source.read_text(encoding='utf-8',errors='replace')
 text=re.sub(r'gh[pousr]_[A-Za-z0-9_]+','[REDACTED_TOKEN]',text)
 text=re.sub(r'eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+','[REDACTED_SESSION]',text)
 path=dest/'logs'/name;path.parent.mkdir(exist_ok=True);path.write_text(text,encoding='utf-8')
for name in ['azure-java-summary.json','azure-storage-verification.json','azure-database-verification.json']:
 copy(root/'target'/name,Path('reports')/name)
copy(front/'e2e/artifacts/results.json',Path('reports/browser-results.json'))
for image in (front/'e2e/artifacts/screenshots').glob('*.png'):copy(image,Path('screenshots')/image.name)
copy(root/'docs/sprint4/AZURE-RESULTADOS.md',Path('docs/AZURE-RESULTADOS.md'))
published=dest/'docs/AZURE-RESULTADOS.md';published.write_text(published.read_text(encoding='utf-8').replace('../../infrastructure/azure/README.md','GUIA-AZURE.md'),encoding='utf-8')
for template in (root/'target/azure').glob('*.json'):copy(template,Path('config/compiled-arm')/template.name)
copy(root/'infrastructure/azure/README.md',Path('docs/GUIA-AZURE.md'))
for source in (root/'infrastructure/azure').rglob('*'):
 if source.is_file() and '__pycache__' not in source.parts:copy(source,Path('config/backend')/source.relative_to(root))
for name in ['.github/workflows/azure-release.yml','compose.azure-test.yaml','scripts/new_azure_test_env.py','scripts/verify_azure_storage.py','scripts/verify_azure_database_init.py']:
 copy(root/name,Path('config/backend')/name)
for name in ['Dockerfile','nginx.conf','docker/19-runtime-config.envsh','scripts/build-docs.mjs','public/docs/index.html','e2e/azure-docs.spec.cjs']:
 copy(front/name,Path('config/frontend')/name)
manifest={}
for name,repo in [('backend',root),('frontend',front)]:
 command=['git','-c','safe.directory='+repo.as_posix(),'-C',str(repo)]
 files=subprocess.check_output(command+['ls-files','--cached','--others','--exclude-standard','-z']).decode('utf-8').split('\0')
 hashes={}
 for relative in sorted(set(files)):
  source=repo/relative
  if relative and source.is_file() and not source.name.startswith('.env'):
   hashes[relative]=hashlib.sha256(source.read_bytes()).hexdigest()
 manifest[name]={'baseCommit':subprocess.check_output(command+['rev-parse','HEAD']).decode().strip(),'branch':subprocess.check_output(command+['branch','--show-current']).decode().strip(),'localFilesSha256':hashes}
(dest/'SOURCE-SHA256.json').write_text(json.dumps(manifest,indent=2,ensure_ascii=False),encoding='utf-8')
summary={'scope':'Local Docker + Azurite only; no GitHub publication or Azure resources','java':92,'blobIntegration':1,'frontend':70,'browserJourneys':7,'storageChecks':12,'releaseContractTests':6,'bicepTemplates':3,'databaseInitializerRuns':2,'httpSmokeChecks':7}
(dest/'RESULTS.json').write_text(json.dumps(summary,indent=2),encoding='utf-8')
links=''.join('<li><a href="screenshots/'+html.escape(image.name)+'">'+html.escape(image.name)+'</a></li>' for image in sorted((dest/'screenshots').glob('*.png')))
(dest/'index.html').write_text('<!doctype html><html lang="es"><meta charset="utf-8"><title>InstAlert — Azure readiness</title><style>body{background:#111418;color:#eee;font:16px system-ui;max-width:1000px;margin:40px auto;padding:20px}a{color:#5ce6b4}pre{background:#1c222b;padding:20px}</style><h1>InstAlert — preparación local de Azure</h1><p>28/11/2026. Pruebas locales aprobadas. Publicación y despliegue público pendientes.</p><pre>'+html.escape(json.dumps(summary,indent=2))+'</pre><p><a href="docs/AZURE-RESULTADOS.md">Resultados y texto para el informe</a> · <a href="docs/GUIA-AZURE.md">Guía de despliegue y reversión</a></p><h2>Capturas reales de Chromium</h2><ul>'+links+'</ul><p>Configuración en config/, reportes en reports/ y logs saneados en logs/. SOURCE-SHA256.json identifica los archivos de ambos árboles locales; el código completo permanece en los repositorios locales.</p></html>',encoding='utf-8')
package=dest.with_suffix('.zip')
with zipfile.ZipFile(package,'w',zipfile.ZIP_DEFLATED) as archive:
 for source in sorted(dest.rglob('*')):
  if source.is_file():archive.write(source,source.relative_to(dest).as_posix())
with zipfile.ZipFile(package) as archive:assert archive.testzip() is None
print('Packaged:',package);print('Files:',len(list(dest.rglob('*'))));print('Archive SHA256:',hashlib.sha256(package.read_bytes()).hexdigest())

package.with_suffix('.zip.sha256').write_text(hashlib.sha256(package.read_bytes()).hexdigest()+'  '+package.name+'\n',encoding='utf-8')
