"""Build the app-updates MPP with JDK 21, Kotlin 2.4.0, R8 9.6.3 and Android API 35."""
import argparse
import hashlib
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[2]
KOTLIN = ROOT / "patches/src/main/kotlin"
VERSION = "1.0.0-beta.3"
INPUTS = {
    "desktop": "679f579b3ad743ac0ca697ef71e57430d00be59411b04494afd1845c43fb79f0",
    "baseline": "16d6f8832b7cb43b5aa02708bb5c83bff73dbf790cb6bcf92b78967580a148a1",
}
SELECTION = [
    "app/canada/patches/*.kt", "ca/mlkem/amazon/ReviewManifest.kt", "ca/mikem/pushpress/patches/*.kt",
    "ca/mlkem/eufy/*.kt", "ca/mlkem/updates/*.kt", "app/morphe/patches/all/misc/updates/*.kt",
    "me/mikem/musicleague/Constants.kt", "me/mikem/musicleague/DisableAdSdkManifestPatch.kt",
    "me/mikem/musicleague/HideNativeBannerPatch.kt",
    "ca/mlkem/niagara/AutoFoldersPatch.kt", "ca/mlkem/niagara/NiagaraBuilds.kt",
    "ca/mlkem/niagara/FolderBindings38.kt", "ca/mlkem/tagthai/TextSelectionPatch.kt",
    "ca/mlkem/tagthai/OriginalInput.kt",
]
UNCHANGED = ["amazon-aeroplan.mpe", "pushpress-crossfit-only.mpe", "startup-updates.mpe",
             "all/versioncode/change-version-code.mpe", "niagara-auto-folders.mpe", "tagthai-text.mpe"]


def jar_classes(directory, output):
    with ZipFile(output, "w", ZIP_DEFLATED) as archive:
        for path in sorted(directory.rglob("*.class")):
            archive.write(path, path.relative_to(directory))


def build(args, work):
    for name, expected in INPUTS.items():
        if hashlib.sha256(getattr(args, name).read_bytes()).hexdigest() != expected:
            raise ValueError(f"Unexpected {name} input")
    javac = ["java", "-m", "jdk.compiler/com.sun.tools.javac.Main"]
    java = ["java", "-XX:ActiveProcessorCount=4", "-Xmx2g"]
    def dex(jar, name, api):
        dest = work / name
        dest.mkdir()
        subprocess.run(java + ["-cp", str(args.r8), "com.android.tools.r8.D8", "--release",
            "--min-api", str(api), "--lib", str(args.android), "--classpath", str(args.desktop),
            "--output", str(dest), str(jar)], check=True)
        return dest / "classes.dex"

    classes = work / "classes"
    classes.mkdir()
    sources = sorted({p for pattern in SELECTION for p in KOTLIN.glob(pattern)})
    sources.append(KOTLIN / "ca/mlkem/appupdates/TestedPlayStoreUpdates.kt")
    subprocess.run(java + ["-cp", str(args.kotlin_lib / "*"), "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler",
        "-no-stdlib", "-no-reflect", "-language-version", "2.2", "-api-version", "2.2",
        "-Xcontext-parameters", "-jvm-target", "11", "-classpath", str(args.desktop),
        "-d", str(classes), *map(str, sources)], check=True)
    patch_jar = work / "patches.jar"
    jar_classes(classes, patch_jar)
    patch_dex = dex(patch_jar, "patch-dex", 26)

    extensions = {}
    for name, resource in (("canada", "canada.mpe"), ("eufy", "eufy-camera-only.mpe")):
        dest = work / name
        dest.mkdir()
        java_sources = sorted((ROOT / "extensions" / name / "src/main/java").rglob("*.java"))
        subprocess.run(javac + ["-source", "8", "-target", "8", "-Xlint:-options", "-cp", str(args.android), "-d", str(dest),
                                *map(str, java_sources)], check=True)
        jar = work / (name + ".jar")
        jar_classes(dest, jar)
        extensions[resource] = dex(jar, name + "-dex", 28)

    import sys
    sys.path.insert(0, str(ROOT / "scripts/updates"))
    from catalog import revisions
    revisions_text = [f"builtAt={args.timestamp}"] + [f"{k}={v}" for k, v in revisions().items()
        if k in {"ca.walmart.ecommerceapp", "com.pushpress.memberportal", "com.pushpress.psp3",
                 "com.oceanwing.battery.cam", "com.musicleague.app", "bitpit.launcher",
                 "com.thaidigitalplatform.tagthai"}]
    manifest = ["Manifest-Version: 1.0", "Name: mlkemac app updates", "Version: " + VERSION,
        "Timestamp: " + str(args.timestamp), "Author: mlkemac", "License: GPLv3", "Patcher-Version: 2.1.0"]
    with ZipFile(args.output, "w", ZIP_DEFLATED) as dst, ZipFile(args.baseline) as baseline:
        dst.writestr("META-INF/MANIFEST.MF", "\r\n".join(manifest) + "\r\n\r\n")
        for path in sorted(classes.rglob("*.class")):
            dst.write(path, path.relative_to(classes))
        dst.write(patch_dex, "classes.dex")
        for name, src in extensions.items():
            dst.write(src, "extensions/" + name)
        for name in UNCHANGED:
            key = "extensions/" + name
            dst.writestr(key, baseline.read(key))
        dst.writestr("updates/revisions.properties", "\n".join(revisions_text) + "\n")
        for name in ("LICENSE", "NOTICE"):
            dst.write(ROOT / name, name)
        js = "aeroplan/mlkem_aeroplan_review.js"
        dst.write(ROOT / "patches/src/main/resources" / js, js)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ["desktop", "baseline", "kotlin-lib", "r8", "android", "output"]:
        parser.add_argument("--" + name, type=Path, required=True)
    parser.add_argument("--timestamp", required=True, type=int, help="Build timestamp in Unix milliseconds")
    with TemporaryDirectory() as temp:
        build(parser.parse_args(), Path(temp))
