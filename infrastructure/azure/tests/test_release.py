import copy,importlib.util,unittest
from pathlib import Path
spec=importlib.util.spec_from_file_location('release',Path(__file__).resolve().parents[1]/'release.py');release=importlib.util.module_from_spec(spec);spec.loader.exec_module(release)
class ReleaseTests(unittest.TestCase):
 def setUp(self):self.value={'schemaVersion':1,'backendCommit':'a'*40,'frontendCommit':'b'*40,'images':{k:'demo.azurecr.io/instalert/'+k+'@sha256:'+'c'*64 for k in release.KEYS}}
 def test_valid(self):release.validate(self.value,'demo.azurecr.io')
 def test_tags_rejected(self):
  self.value['images']['frontend']='demo.azurecr.io/instalert/frontend:latest'
  with self.assertRaises(ValueError):release.validate(self.value)
 def test_wrong_image_rejected(self):
  self.value['images']['account']=self.value['images']['frontend']
  with self.assertRaises(ValueError):release.validate(self.value)
 def test_short_source_rejected(self):
  self.value['frontendCommit']='abc123'
  with self.assertRaises(ValueError):release.validate(self.value)
 def test_missing_service_rejected(self):
  del self.value['images']['gateway']
  with self.assertRaises(ValueError):release.validate(self.value)
 def test_wrong_registry_rejected(self):
  with self.assertRaises(ValueError):release.validate(self.value,'other.azurecr.io')
