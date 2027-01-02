"""Check generated metadata and bundle contents before releasing."""
from pathlib import Path
import json, zipfile
root=Path(__file__).resolve().parents[1]
patches=json.loads((root/'patches-list.json').read_text())['patches']
names=[p['name'] for p in patches]
assert len(patches)>=47, f'Expected at least 47 patches, found {len(patches)}'
assert len(names)==len(set(names)), 'Duplicate patch names'
packages={c['packageName'] for p in patches for c in (p.get('compatiblePackages') or [])}
expected={'bitpit.launcher','com.google.android.gm','com.oceanwing.battery.cam','com.google.android.inputmethod.latin','com.songsterr','com.musicleague.app','ca.walmart.ecommerceapp','com.wongnai.android','com.neave.zoomearth','com.pushpress.memberportal','com.pushpress.psp3','com.openwith.app','com.rosteam.gpsemulator','com.thaidigitalplatform.tagthai'}
assert 'app.morphe.manager' not in packages, 'Manager must not be a patch target'
assert expected.issubset(packages), f'Missing expected apps: {expected - packages}'
amazon=next(p for p in patches if p['name']=='Aeroplan shopping')
assert amazon['default'] is False, 'Untested Aeroplan shopping must remain opt-in'
assert len(amazon['compatiblePackages']) == 1
amazon_target=amazon['compatiblePackages'][0]
assert amazon_target['packageName'] == 'com.amazon.mShop.android.shopping'
assert amazon_target['apkFileType'] == 'APKM'
assert [t['version'] for t in amazon_target['targets']] == ['32.21.0.100', '32.20.2.100', '32.20.0.100', '32.19.0.100']
assert all(t['isExperimental'] and t['minSdk'] == 31 for t in amazon_target['targets'])
assert amazon['options'] == [], 'Aeroplan account values belong only in device settings'
walmart_aeroplan=next(p for p in patches if p['name']=='Aeroplan shopping for Walmart Canada')
assert not walmart_aeroplan['default'] and len(walmart_aeroplan['compatiblePackages']) == 1
wa=walmart_aeroplan['compatiblePackages'][0]
assert wa['packageName']=='ca.walmart.ecommerceapp' and [t['version'] for t in wa['targets']]==['26.41.4','26.41.3','26.41.2','26.31']
assert wa['targets'][0]['versionCodes'] == {'ARM64_V8A': 26410415}
niagara=next(p for p in patches if p['name']=='Automatic app folders')
assert not niagara['default']
assert niagara['compatiblePackages'][0]['packageName']=='bitpit.launcher'
assert [t['version'] for t in niagara['compatiblePackages'][0]['targets']]==['1.16.43', '1.16.42', '1.16.41', '1.16.40', '1.16.39', '1.16.38', '1.16.37']
assert niagara['compatiblePackages'][0]['targets'][0]['isExperimental']
niagara_pro=next(p for p in patches if p['name']=='Enable Niagara Pro')
assert niagara_pro['default'] is False and niagara_pro['options']==[]
assert len(niagara_pro['compatiblePackages'])==1
niagara_pro_target=niagara_pro['compatiblePackages'][0]
assert niagara_pro_target['packageName']=='bitpit.launcher' and niagara_pro_target['apkFileType']=='APK'
assert [t['version'] for t in niagara_pro_target['targets']]==['1.16.37']
assert all(t['isExperimental'] and t['minSdk']==26 for t in niagara_pro_target['targets'])
restore = next(p for p in patches if p['name'] == 'Restore Niagara Pro membership')
assert not restore['default'] and len(restore['compatiblePackages']) == 1
restore_target = restore['compatiblePackages'][0]
assert restore_target['packageName'] == 'bitpit.launcher'
assert [(t['version'], t['isExperimental']) for t in restore_target['targets']] == [('1.16.43', True), ('1.16.42', True), ('1.16.41', True), ('1.16.40', True), ('1.16.39', True), ('1.16.38', True)]
legacy_zoom=next(p for p in patches if p['name']=='Remove LiteAPKS nag')
assert legacy_zoom['default'] is False, 'LiteAPKs popup patch must be opt-in'
assert len(legacy_zoom['compatiblePackages']) == 1
assert [t['version'] for t in legacy_zoom['compatiblePackages'][0]['targets']] == ['6.3.3', '6.1']
assert all(t['isExperimental'] for t in legacy_zoom['compatiblePackages'][0]['targets'])
zoom_names={'Enable Zoom Earth Pro features','Remove Zoom Earth ads','100 Zoom Earth favourites','Quiet Zoom Earth prompts','Allow Zoom Earth patched installation','Remove Zoom Earth LiteAPKs promotions'}
zoom=[p for p in patches if p['name'] in zoom_names]
assert len(zoom)==6
for p in zoom:
    assert not p['default'] and len(p['compatiblePackages'])==1
    target=p['compatiblePackages'][0]
    assert target['packageName']=='com.neave.zoomearth'
    assert [t['version'] for t in target['targets']]==['6.3.3']
    min_sdk=32 if p['name']=='Allow Zoom Earth patched installation' else 26
    assert all(t['minSdk']==min_sdk and t['isExperimental'] for t in target['targets'])
eufy=[p for p in patches if any(c['packageName']=='com.oceanwing.battery.cam' for c in p.get('compatiblePackages') or [])]
assert len(eufy)==3
assert {p['name'] for p in eufy} == {'Hide Eufy Discover, Smart and Shop', 'Hide Eufy promotions', 'Auto-confirm Eufy mobile-data streaming'}
for p in eufy:
    assert not p['default']
    assert p['compatiblePackages'][0]['apkFileType']=='APKM'
    assert [t['version'] for t in p['compatiblePackages'][0]['targets']]==['6.1.50_33652', '6.1.40_33274', '6.1.32_32827', '6.1.30_32823', '6.1.20_31181']
    assert all(t['isExperimental'] and t['minSdk']==29 for t in p['compatiblePackages'][0]['targets'])
gmail=next(p for p in patches if p['name']=='Gmail account visibility')
assert not gmail['default'] and len(gmail['compatiblePackages']) == 1
gmail_target=gmail['compatiblePackages'][0]
assert gmail_target['packageName']=='com.google.android.gm' and gmail_target['apkFileType']=='APKM'
assert [t['version'] for t in gmail_target['targets']]==['2026.10.26.1012468012.Release']
assert all(t['isExperimental'] and t['minSdk']==29 for t in gmail_target['targets'])
gboard=next(p for p in patches if p['name']=='Disable Gboard floating and one-handed modes')
assert not gboard['default'] and len(gboard['compatiblePackages'])==1
assert gboard['description'].find('original Gboard APK') >= 0
gboard_target=gboard['compatiblePackages'][0]
assert gboard_target['packageName']=='com.google.android.inputmethod.latin'
assert [t['version'] for t in gboard_target['targets']]==['18.8.4.1022711984-release-arm64-v8a', '18.8.3.1022711984-release-arm64-v8a', '18.6.10.1002251336-release-arm64-v8a', '18.6.7.1002251336-release-arm64-v8a', '18.8.2.1022711984-beta-arm64-v8a', '18.8.0.1022711984-beta-arm64-v8a', '18.5.4.993608717-release-arm64-v8a']
gboard_new, gboard_release = gboard_target['targets'][:2]
assert gboard_new['versionCodes'] == {'ARM64_V8A': 176125094} and gboard_new['minSdk'] == 26
assert gboard_release['versionCodes'] == {'ARM64_V8A': 176125038} and gboard_release['minSdk'] == 26
assert all(t['isExperimental'] for t in gboard_target['targets'])
wongnai=next(p for p in patches if p['name']=='Disable Wongnai Google ads')
assert wongnai['default'] is False, 'Untested Wongnai patch must remain opt-in'
assert len(wongnai['compatiblePackages']) == 1
wongnai_target=wongnai['compatiblePackages'][0]
assert wongnai_target['packageName'] == 'com.wongnai.android'
assert [t['version'] for t in wongnai_target['targets']] == ['12.11.2', '12.11.1', '12.11.0']
assert all(t['isExperimental'] for t in wongnai_target['targets'])
pushpress=next(p for p in patches if p['name']=='Workouts: force CrossFit class')
assert pushpress['default'] is True
assert len(pushpress['compatiblePackages']) == 2
by_id = {c['packageName']: c for c in pushpress['compatiblePackages']}
psp3 = by_id['com.pushpress.psp3']
assert psp3['apkFileType'] == 'XAPK'
assert [(t['version'], t['isExperimental']) for t in psp3['targets']] == [('3.49.0', True), ('3.48.0', True)]
pushpress_target=by_id['com.pushpress.memberportal']
assert pushpress_target['packageName'] == 'com.pushpress.memberportal'
assert pushpress_target['apkFileType'] == 'XAPK'
assert [t['version'] for t in pushpress_target['targets']] == ['3.49.0', '3.48.0', '3.47.0', '3.46.0', '3.45.0', '3.44.0', '3.42.0']
assert all(t['isExperimental'] for t in pushpress_target['targets'])
songsterr=next(p for p in patches if p['name']=='Enable Songsterr premium features')
assert not songsterr['default'] and len(songsterr['compatiblePackages'])==1
song_target=songsterr['compatiblePackages'][0]
assert song_target['packageName']=='com.songsterr'
assert [t['version'] for t in song_target['targets']]==['7.1.6']
assert all(t['minSdk']==32 and t['isExperimental'] for t in song_target['targets'])
tagthai=[p for p in patches if any(c['packageName']=='com.thaidigitalplatform.tagthai' for c in p.get('compatiblePackages') or [])]
assert len(tagthai)==3
for p in tagthai:
    assert not p['default']
    assert [t['version'] for t in p['compatiblePackages'][0]['targets']]==(['4.26.3', '4.26.2', '4.26.1', '4.25.1'] if p['name'] == 'Select TAGTHAi text' else ['4.25.1'])
    assert all(t['minSdk']==28 and t['isExperimental'] for t in p['compatiblePackages'][0]['targets'])
gps=next(p for p in patches if p['name']=='Enable GPS Emulator Pro')
assert gps['default'] is False, 'GPS Emulator must remain opt-in'
assert len(gps['compatiblePackages']) == 1
gps_target=gps['compatiblePackages'][0]
assert gps_target['packageName'] == 'com.rosteam.gpsemulator'
assert [t['version'] for t in gps_target['targets']] == ['3.44', '3.36']
assert all(t['minSdk'] == 29 for t in gps_target['targets'])
assert 'Enable Pro file-type handling' not in names, 'Do not restore the stale cross-version selection'
openwith=next(p for p in patches if p['name']=='Enable Pro file-type handling (1.2.1 and 1.4 only)')
assert openwith['default'] is False, 'Open with must remain opt-in'
assert len(openwith['compatiblePackages']) == 1
openwith_target=openwith['compatiblePackages'][0]
assert openwith_target['packageName'] == 'com.openwith.app'
assert [t['version'] for t in openwith_target['targets']] == ['1.2.1', '1.4', '1.5']
assert all(t['minSdk'] == 32 for t in openwith_target['targets'])
playstore=next(p for p in patches if p['name']=='Disable Play Store updates')
assert playstore['default'] is False, 'Play Store update blocker must be opt-in'
assert playstore['compatiblePackages'] is None, 'Play Store update blocker must remain universal'
assert playstore['options'] == [], 'Play Store update blocker should not show extra UI options'
# Keep each verified ARM64 selection visible in the combined source. A universal
# patch on its own cannot supply the package/version metadata Manager needs.
tested_updates = next(p for p in patches if p['name'] == 'Disable Play Store updates for tested app versions')
assert tested_updates['default'] is False
assert len(tested_updates['compatiblePackages']) == 2
for package, version, code, file_type in [
        ('com.rosteam.gpsemulator', '3.44', 344, 'APKM'),
        ('com.openwith.app', '1.5', 23, 'XAPK')]:
    compat = next(c for c in tested_updates['compatiblePackages'] if c['packageName'] == package)
    assert compat['apkFileType'] == file_type
    assert any(t['version'] == version and t['versionCodes'] == {'ARM64_V8A': code}
               and t['isExperimental'] for t in compat['targets']), (package, version)
    if package == 'com.openwith.app':
        assert any(t['version'] == version and 'Play Store update setting only' in (t.get('description') or '')
                   for t in compat['targets']), 'Explain limited support in the 1.5 version picker'
assert pushpress_target['targets'][0]['versionCodes'] == {'ARM64_V8A': 1850681661}
native_banner=next(p for p in patches if p['name']=='Hide tab bar ad banner and reserved space')
assert not native_banner['default']
assert [(t['version'], t['versionCodes']) for t in native_banner['compatiblePackages'][0]['targets']] == [('2.0.0', {'ARM64_V8A': 515})]
music_libs=next(p for p in patches if p['name']=='Extract native libraries for merged XAPK')
assert music_libs['default'] is True, 'Music League split-install repair must be enabled by default'
assert len(music_libs['compatiblePackages']) == 1
music_target=music_libs['compatiblePackages'][0]
assert music_target['packageName'] == 'com.musicleague.app'
assert music_target['apkFileType'] == 'XAPK'
assert any(t['version'] == '1.4.11' and t['isExperimental'] for t in music_target['targets'])
merge=next(p for p in patches if p['name']=='Merge XAPK only')
assert merge['default'] is False and merge['compatiblePackages'] is None
for p in patches:
    if 'Hermes hide' in p['name']: assert p['default'] is False
    for c in p.get('compatiblePackages') or []:
        if c['packageName'] in {'ca.walmart.ecommerceapp','com.pushpress.memberportal','com.pushpress.psp3','com.openwith.app','com.rosteam.gpsemulator','com.thaidigitalplatform.tagthai'}:
            assert all(t['isExperimental'] for t in c['targets']), 'Unverified target must stay experimental'
bundles=[p for p in (root/'patches/build/libs').glob('*.mpp')
         if not any(kind in p.name for kind in ('-sources', '-javadoc'))]
assert bundles, 'No MPP generated'
for p in bundles:
    with zipfile.ZipFile(p) as z:
        files=z.namelist()
        assert len(files)==len(set(files))
        assert z.read('classes.dex').startswith(b'dex\n')
        assert any(f.endswith('.class') for f in files)
        assert 'ca/mlkem/amazon/AeroplanPatchKt.class' in files
        assert b'Lca/mlkem/amazon/AeroplanPatchKt;' in z.read('classes.dex')
        amazon_extension=z.read('extensions/amazon-aeroplan.mpe')
        assert amazon_extension.startswith(b'dex\n')
        for name in ['AeroplanBridge','AeroplanActivity','ProfileStore','SessionRules','AutofillScript','NativeAmazon','ReviewActivity','ReferralVisit','OrderLog']:
            assert ('Lca/mlkem/amazon/'+name+';').encode() in amazon_extension
        assert 'aeroplan/mlkem_aeroplan_review.js' in files
        assert b'Lkotlin/' not in amazon_extension
        assert b'Lca/mlkem/niagara/restore/RestoreMembershipActivity;' in z.read('extensions/niagara-restore.mpe')
        assert 'ca/mlkem/niagara/AutoFoldersPatchKt.class' in files
        assert 'ca/mlkem/niagara/ProPatchKt.class' in files
        assert b'Lca/mlkem/niagara/ProPatchKt;' in z.read('classes.dex')
        assert b'Lca/mlkem/niagara/AutoFolders;' in z.read('extensions/niagara-auto-folders.mpe')
        assert b'Lca/mlkem/niagara/NativeContinuation;' in z.read('extensions/niagara-auto-folders.mpe')
        assert 'ca/mlkem/eufy/EufyPatchesKt.class' in files
        assert b'Lca/mlkem/eufy/CameraOnly;' in z.read('extensions/eufy-camera-only.mpe')
        assert 'ca/mlkem/gboard/DisableFloatingKeyboardPatchKt.class' in files
        assert b'Lca/mlkem/gboard/DisableFloatingKeyboardPatchKt;' in z.read('classes.dex')
        assert 'me/mikem/songsterr/SongsterrPremiumPatchKt.class' in files
        assert b'Lme/mikem/songsterr/SongsterrPremiumPatchKt;' in z.read('classes.dex')
        assert 'me/mikem/zoomearth/ZoomEarth633PatchesKt.class' in files
        assert b'Lme/mikem/zoomearth/ZoomEarth633PatchesKt;' in z.read('classes.dex')
        assert 'me/mikem/zoomearth/ZoomEarthStartupPatchKt.class' in files
        assert b'Lme/mikem/zoomearth/ZoomEarthStartupPatchKt;' in z.read('classes.dex')
        assert 'me/mikem/zoomearth/ZoomEarthLiteApksPatchKt.class' in files
        assert b'Lme/mikem/zoomearth/ZoomEarthLiteApksPatchKt;' in z.read('classes.dex')
        assert 'ca/mlkem/tagthai/TagthaiPatchesKt.class' in files
        assert b'Lca/mlkem/tagthai/TagthaiPatchesKt;' in z.read('classes.dex')
        assert b'Lca/mlkem/tagthai/TextSelection;' in z.read('extensions/tagthai-text.mpe')
        assert 'ca/mlkem/gps/GpsEmulatorProPatch.class' in files
        assert b'Lca/mlkem/gps/GpsEmulatorProPatch;' in z.read('classes.dex')
        assert 'ca/mlkem/openwith/OpenWithProPatch.class' in files
        assert b'Lca/mlkem/openwith/OpenWithProPatch;' in z.read('classes.dex')
        assert 'app/morphe/patches/all/misc/updates/DisablePlayStoreUpdatesPatchKt.class' in files
        assert b'Lapp/morphe/extension/all/versioncode/DisablePlayStoreUpdatesPatch;' in z.read('extensions/all/versioncode/change-version-code.mpe')
        assert z.read('extensions/all/versioncode/change-version-code.mpe').startswith(b'dex\n')
        assert 'updates/revisions.properties' in files
        assert b'Lca/mlkem/updates/UpdateProvider;' in z.read('extensions/startup-updates.mpe')
        for name in ['extensions/startup-updates.mpe','extensions/gmail-accounts.mpe','extensions/canada.mpe','extensions/pushpress-crossfit-only.mpe','extensions/tagthai-text.mpe','extensions/eufy-camera-only.mpe']:
            assert z.read(name).startswith(b'dex\n'), name
            assert b'Lkotlin/' not in z.read(name), f'Unexpected Kotlin runtime in Java extension: {name}'
        assert 'extensions/manager-apkmirror.mpe' not in files
        assert not any(f.startswith(('kotlin/','app/morphe/patcher/')) for f in files)
        assert not any(f.endswith(('.key','.keystore','.jks','.apk','.xapk')) for f in files)
        manifest=z.read('META-INF/MANIFEST.MF').decode()
        metadata=json.loads((root/'patches-list.json').read_text())
        assert f"Version: {metadata['version']}" in manifest, 'Bundle/catalog version mismatch'
print(f'Verified {len(patches)} patches, {len(packages)} apps, plus universal merge-only.')

