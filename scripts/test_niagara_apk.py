"""Apply the actual MPP to the pinned official APK and inspect every DEX method."""
import argparse
from pathlib import Path
import hashlib, json, os, subprocess, urllib.request
root=Path(__file__).resolve().parents[1]
out=root/'build/niagara-apk-validation';out.mkdir(parents=True,exist_ok=True)
from official_morphe_asset import asset
desktop=asset('morphe-desktop','1.20.0','morphe-desktop-1.20.0-all.jar')
version=json.loads((root/'patches-list.json').read_text())['version']
mpp=root/f'patches/build/libs/patches-{version}.mpp'
classes=out/'harness';classes.mkdir(exist_ok=True)
subprocess.run(['javac','-cp',str(desktop),'-d',str(classes),str(root/'tests/niagara/VerifyNiagaraMpp.java')],check=True)
releases = {
    '1.16.43': ('a63388fefad4be895a65a5c4f1fc231a0059d3cfed4f90ec505f6e84ed566fbd', ('auto',)),
    '1.16.42': ('f4b46ee20ba060bd1563b5de5541770303a6d963e2727339352d28adfc4ede68', ('auto', 'restore', 'folders-restore')),
    '1.16.37': ('974d3e82aaa82bc4de4ef76834aade5e2888464929b6b208730a5d88bd6a4b76', ('auto', 'pro', 'both')),
    '1.16.41': ('46b4244778e6062e4f8e7bc77d8430facb14ddab8eccc22ddcd9c31ceee6ce07', ('auto', 'restore', 'folders-restore')),
    '1.16.40': ('c10be8a630bd00537a050510b525dbc105abfb9710da519580f4cd1414ae00cb', ('auto', 'restore', 'folders-restore')),
    '1.16.39': ('917d65b2dc0cd8ac7c911b948f8e2b20548fdf40fde3478f3b44a24a9ba30032', ('auto', 'restore', 'folders-restore')),
    '1.16.38': ('5418283952b13848eb1891b0f01e3acba98e29d017b933b2e034c99a5df5f0df', ('auto', 'restore', 'folders-restore')),
}
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--version', choices=[*releases, '1.16.41-1648'])
parser.add_argument('--apk-1648', type=Path, help='Use a local publisher-signed 1.16.41 build 1648 APK')
args = parser.parse_args()

def verify(release, apk, digests, modes):
    if hashlib.sha256(apk.read_bytes()).hexdigest() not in digests:
        raise ValueError(f'Niagara APK digest mismatch for {release}')
    for mode in modes:
        subprocess.run(['java', '-Xmx3g', '-cp', os.pathsep.join(map(str, [classes, desktop])),
                        'VerifyNiagaraMpp', str(apk), str(mpp), str(out/release/mode), mode], check=True)

for release, (expected, modes) in releases.items():
    if args.version and args.version != release:
        continue
    apk = out / f'Niagara_Launcher_v{release}-release.apk'
    if not apk.exists() or hashlib.sha256(apk.read_bytes()).hexdigest() != expected:
        url = f'https://github.com/NiagaraLauncher/Niagara-Issues/releases/download/v{release}/{apk.name}'
        with urllib.request.urlopen(url, timeout=120) as response:
            apk.write_bytes(response.read())
    verify(release, apk, {expected}, modes)

if args.version in (None, '1.16.41-1648'):
    # Same publisher certificate and identical contents in all 2,065 ZIP entries.
    # Uptodown's file 1250500775 and the APKPure download differ in packaging.
    digests = {'8e788ec9cc58459e614172dce94723afa32c9314003d8b80d396560ff9b050d4',
               '9d72c8afab8af243a58d63ea996b3d3315edcc430e2bf3597794d7816a90b667'}
    apk = args.apk_1648 or out/'Niagara-1.16.41-1648.apk'
    if not args.apk_1648 and (not apk.exists() or hashlib.sha256(apk.read_bytes()).hexdigest() not in digests):
        url = 'https://d.apkpure.net/b/APK/bitpit.launcher?versionCode=1648'
        subprocess.run(['curl', '--fail', '--location', '--silent', '--show-error', '--retry', '3',
                        '--max-time', '120', '--output', str(apk), url], check=True)
    verify('1.16.41-1648', apk, digests, ('auto', 'restore', 'folders-restore'))
