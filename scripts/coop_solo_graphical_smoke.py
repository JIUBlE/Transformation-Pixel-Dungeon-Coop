#!/usr/bin/env python3
"""Run real native single-player save and reopen in two independent GL JVMs.
Uses disposable test prefs and original GameScene, never a user's game folder.
"""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--classpath", type=Path, required=True)
    args = parser.parse_args()
    cp = args.classpath.resolve(strict=True).read_text(encoding="utf-8")
    home = os.environ.get("JAVA_HOME")
    java = str(Path(home) / "bin" / ("java.exe" if os.name == "nt" else "java")) if home else shutil.which("java")
    if not java or not Path(java).is_file() or not cp.strip():
        raise RuntimeError("Java and desktop test classpath required")
    env = {k: v for k, v in os.environ.items() if not k.startswith("TPD_NATIVE_") and not k.startswith("TPD_GRAPHICAL_")}
    with tempfile.TemporaryDirectory(prefix="tpd-solo-gl-") as temp:
        for stage in ("write", "read"):
            native = Path(temp) / ("native-" + stage); native.mkdir()
            tmp = Path(temp) / ("tmp-" + stage); tmp.mkdir()
            result = subprocess.run([java] + (["-XstartOnFirstThread"] if sys.platform == "darwin" else []) + [f"-Dorg.lwjgl.system.SharedLibraryExtractPath={native}", f"-Djava.io.tmpdir={tmp}", "-cp", cp,
                "com.shatteredpixel.shatteredpixeldungeon.desktop.CoopSoloSaveSmoke",
                stage, temp], cwd=ROOT, env=env, text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=140)
            print(result.stdout[-16000:])
            if result.returncode:
                raise RuntimeError(f"Native solo {stage} JVM failed with code {result.returncode}")
    print("PASS independent real solo game save and reload (D1 smoke only; not full compatibility acceptance)")

if __name__ == "__main__":
    main()
