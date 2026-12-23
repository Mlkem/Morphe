"""Rebuild both supported APK sets and reject a skipped patch, even if Desktop exits successfully."""
import argparse
import json
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory

PATCH = "Disable Play Store updates for tested app versions"

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for flag in ("desktop", "bundle", "gps", "open-with"):
        parser.add_argument("--" + flag, required=True, type=Path)
    args = parser.parse_args()
    cases = [
        (args.gps, "com.rosteam.gpsemulator", "3.44"),
        (args.open_with, "com.openwith.app", "1.5"),
    ]
    with TemporaryDirectory() as directory:
        for original, package, version in cases:
            output = Path(directory, package + ".apk")
            report = output.with_suffix(".json")
            subprocess.run([
                "java", "-XX:ActiveProcessorCount=4", "-Xmx2g", "-jar", str(args.desktop),
                "patch", str(original), "-p", str(args.bundle), "--exclusive", "-e", PATCH,
                "--unsigned", "--validate", "--striplibs", "arm64-v8a",
                "-o", str(output), "-r", str(report),
            ], check=True)
            result = json.loads(report.read_text())
            if (not result["success"] or result["failedPatches"] or not output.stat().st_size
                    or result["packageName"] != package or result["packageVersion"] != version
                    or PATCH not in result["appliedPatches"]):
                raise ValueError(f"Unexpected patch result for {package} {version}: {result}")
            print(f"Verified {package} {version}: {result['appliedPatches']}", flush=True)

if __name__ == "__main__":
    main()
