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
    '1.16.37': ('974d3e82aaa82bc4de4ef76834aade5e2888464929b6b208730a5d88bd6a4b76', ('auto', 'pro', 'both')),
    '1.16.41': ('46b4244778e6062e4f8e7bc77d8430facb14ddab8eccc22ddcd9c31ceee6ce07', ('auto', 'restore', 'folders-restore')),
    '1.16.40': ('c10be8a630bd00537a050510b525dbc105abfb9710da519580f4cd1414ae00cb', ('auto', 'restore', 'folders-restore')),
    '1.16.39': ('917d65b2dc0cd8ac7c911b948f8e2b20548fdf40fde3478f3b44a24a9ba30032', ('auto', 'restore', 'folders-restore')),
    '1.16.38': ('5418283952b13848eb1891b0f01e3acba98e29d017b933b2e034c99a5df5f0df', ('auto', 'restore', 'folders-restore')),
}
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--version', choices=releases)
selected = parser.parse_args().version
for release, (expected, modes) in releases.items():
    if selected and selected != release:
        continue
    apk = out / f'Niagara_Launcher_v{release}-release.apk'
    if not apk.exists() or hashlib.sha256(apk.read_bytes()).hexdigest() != expected:
        url = f'https://github.com/NiagaraLauncher/Niagara-Issues/releases/download/v{release}/{apk.name}'
        with urllib.request.urlopen(url, timeout=120) as response:
            apk.write_bytes(response.read())
    assert hashlib.sha256(apk.read_bytes()).hexdigest() == expected, f'Official APK digest mismatch for {release}'
    for mode in modes:
        subprocess.run(['java', '-Xmx3g', '-cp', os.pathsep.join(map(str, [classes, desktop])),
                        'VerifyNiagaraMpp', str(apk), str(mpp), str(out/release/mode), mode], check=True)
