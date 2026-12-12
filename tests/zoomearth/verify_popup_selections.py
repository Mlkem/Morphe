"""Run the public popup selections on the supplied 6.3.3 APK and the stock archive."""
import argparse
import hashlib
import json
import subprocess
import tempfile
import zipfile
from pathlib import Path


LEGACY = "Remove LiteAPKS nag"
PROMOTIONS = "Remove Zoom Earth LiteAPKs promotions"
INPUT_HASH = "0c928aedb74a441a8d0189f3f2a40d5c749037ba8e4558e15e6ebd2791eaa6f1"
# From VerifyZoomLite's independent byte comparison of the two promotional calls.
CLEAN_DEX = "0b561a861dfeb6eef1859cbc44a23aaea76bcd84f9b6fb492e033e42468e3e0c"


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ("desktop", "bundle", "lite_apk", "stock_archive"):
        parser.add_argument(arg, type=Path)
    args = parser.parse_args()
    require(hashlib.sha256(args.lite_apk.read_bytes()).hexdigest() == INPUT_HASH, "Wrong LiteAPKs input")
    with tempfile.TemporaryDirectory(prefix="zoom-popup-") as temporary:
        root = Path(temporary)

        def run(label, source, names, expect_success):
            folder = root / label
            folder.mkdir()
            output = folder / "output.apk"
            report = folder / "result.json"
            cmd = ["java", "-Xmx2g", "-jar", args.desktop, "patch", source, "-p", args.bundle, "--exclusive"]
            for name in names:
                cmd.extend(["-e", name])
            cmd.extend(["--unsigned", "-t", folder / "tmp", "-o", output, "-r", report, "-f"])
            result = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors="replace")
            require(report.is_file(), result.stdout)
            data = json.loads(report.read_text(encoding="utf-8-sig"))
            require((result.returncode == 0) == expect_success and data["success"] == expect_success, result.stdout)
            require(data["packageName"] == "com.neave.zoomearth" and data["packageVersion"] == "6.3.3", label)
            if expect_success:
                require(set(data["appliedPatches"]) == set(names) and not data["failedPatches"], data)
            else:
                require(not output.exists() and not data["appliedPatches"], data)
                require(data["failedPatches"] and all(p["name"] in names for p in data["failedPatches"]), data)
                require(all("LiteAPKs DEX differs" in p["error"] for p in data["failedPatches"]), data)
            return output

        expected_entries = None
        for label, names in (("older-name", [LEGACY]), ("newer-name", [PROMOTIONS]), ("both", [LEGACY, PROMOTIONS])):
            output = run(label, args.lite_apk, names, True)
            with zipfile.ZipFile(output) as patched, zipfile.ZipFile(args.lite_apk) as original:
                require(hashlib.sha256(patched.read("classes.dex")).hexdigest() == CLEAN_DEX, label)
                for name in original.namelist():
                    if name in ("classes2.dex", "classes3.dex") or name.startswith(("assets/", "lib/")):
                        require(original.read(name) == patched.read(name), name)
                entries = {name: hashlib.sha256(patched.read(name)).digest() for name in patched.namelist()}
                if expected_entries is None:
                    expected_entries = entries
                require(entries == expected_entries, "Selection changed the APK contents")
            print(f"PASS {label}")
        run("reapply", output, [LEGACY, PROMOTIONS], False)
        for index, name in enumerate((LEGACY, PROMOTIONS)):
            run(f"official-{index}", args.stock_archive, [name], False)
        print("PASS repeated application and stock archive both rejected")


if __name__ == "__main__":
    main()
