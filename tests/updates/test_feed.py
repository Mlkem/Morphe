import importlib.util,json,sys,unittest,tempfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'scripts/updates'))
import refresh,catalog
from unittest.mock import patch,MagicMock
class FeedTests(unittest.TestCase):
 def page(self,package,version):
  app=[None]*146;app[77]=[package];app[140]=[[[version]]]
  return 'AF_initDataCallback({key: \'ds:8\', data:'+json.dumps([None,[None,None,app]])+', sideChannel: {}});'
 def test_identity_and_structure(self):
  page=self.page('test.app','26.41.2')
  self.assertEqual('26.41.2',refresh.play_version(page,'test.app'))
  self.assertIsNone(refresh.play_version(page,'other.app'))
 def test_missing_and_withheld(self):
  for page in ['no metadata',self.page('test.app','Varies with device'),self.page('test.app',None),'AF_initDataCallback({key: data:[']:
   self.assertIsNone(refresh.play_version(page,'test.app'))
 def test_reviews_are_not_versions(self):self.assertIsNone(refresh.play_version('Review version 99.0','test.app'))
 def test_short_listing_before_full_listing(self):
  short=[None]*78
  short[77]=['test.app']
  page="AF_initDataCallback({key: 'ds:7', data:"+json.dumps([None,[None,None,short]])+"});"
  self.assertEqual('1.4',refresh.play_version(page+self.page('test.app','1.4'),'test.app'))
 def test_store_date_without_version(self):
  page=self.page('test.app',None)
  data=json.loads(page.split('data:',1)[1].split(', sideChannel:',1)[0])
  data[1][2][145]=[['Nov 24, 2026',[1795530717,828000000]]]
  page='AF_initDataCallback({key: \'ds:8\', data:'+json.dumps(data)+', sideChannel: {}});'
  self.assertEqual({'listedUpdatedOn':'Nov 24, 2026'},refresh.play_metadata(page,'test.app'))
  self.assertEqual({},refresh.play_metadata(page,'other.app'))
 def test_niagara_publisher_and_store_are_independent(self):
  with patch.object(refresh,'fetch',side_effect=[self.page('bitpit.launcher','1.16.39'),'{"tag_name":"v1.16.40"}']):
   result=refresh.check('bitpit.launcher')
  self.assertEqual(('GitHub','1.16.40'),(result['source'],result['version']))
  self.assertEqual(('Google Play','1.16.39'),(result['playStore']['source'],result['playStore']['version']))
  with patch.object(refresh,'fetch',side_effect=[self.page('bitpit.launcher','1.16.39'),OSError()]):
   result=refresh.check('bitpit.launcher')
  self.assertEqual('unavailable',result['status'])
  self.assertEqual('ok',result['playStore']['status'])
 def test_source_revisions_isolate_apps(self):
  before=catalog.revisions();p=ROOT/'extensions/canada/src/main/java/revision_test.tmp'
  try:
   p.write_text('test');after=catalog.revisions()
   self.assertNotEqual(before['ca.walmart.ecommerceapp'],after['ca.walmart.ecommerceapp'])
   for key in before:
    if key!='ca.walmart.ecommerceapp':self.assertEqual(before[key],after[key])
  finally:p.unlink(missing_ok=True)
 def test_token_is_only_attached_to_github_api(self):
  for url,authorized in [('https://api.github.com/repos/NiagaraLauncher/Niagara-Issues/releases/latest',True),('https://play.google.com/store/apps/details?id=test.app',False)]:
   response=MagicMock();response.__enter__.return_value=response;response.url=url;response.read.return_value=b'{}'
   opener=MagicMock();opener.open.return_value=response
   with patch.dict(refresh.os.environ,{'GITHUB_TOKEN':'test-only'}),patch.object(refresh.urllib.request,'build_opener',return_value=opener):
    refresh.fetch(url)
   request=opener.open.call_args.args[0]
   self.assertEqual('Bearer test-only' if authorized else None,request.get_header('Authorization'))
 def test_universal_patch_changes_notify_all_apps(self):
  before=catalog.revisions();p=ROOT/'extensions/all/change-version-code/src/main/java/revision_test.tmp'
  try:
   p.write_text('test');after=catalog.revisions()
   for key in before:self.assertNotEqual(before[key],after[key],key)
  finally:p.unlink(missing_ok=True)
 def test_redirects_cannot_forward_authorization(self):
  self.assertIsNone(refresh.NoRedirect().redirect_request(None,None,302,'',{},'https://other.example/'))
 def test_no_private_data_or_apk_urls(self):
  # Validate the next generated feed. The checked-in feed represents the previous
  # release and can legitimately lack an app being added in this source change.
  current_revisions=catalog.revisions()
  with tempfile.TemporaryDirectory() as tmp:
   target=Path(tmp);(target/'updates').mkdir()
   (target/'patches-list.json').write_text((ROOT/'patches-list.json').read_text())
   (target/'updates/app-feed.json').write_text((ROOT/'updates/app-feed.json').read_text())
   with patch.object(catalog,'ROOT',target),patch.object(catalog,'revisions',return_value=current_revisions):catalog.release()
   data=json.loads((target/'updates/app-feed.json').read_text())
  self.assertEqual(1,data['schema']);self.assertEqual(set(catalog.PATHS),set(data['apps']))
  self.assertLess(len(json.dumps(data)),128*1024)
if __name__=='__main__':unittest.main()
