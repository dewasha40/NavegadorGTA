"""Compila el ejemplo GPS Android para la AMOLED 1.75 B/G (16 MB)."""
import argparse
import json
import os
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "studio"))
import studio  # noqa: E402


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--puerto", default="COM5", help="Puerto de la placa; por ejemplo COM5")
    parser.add_argument("--cargar", action="store_true", help="Carga el firmware tras compilarlo")
    args = parser.parse_args()
    os.environ["PATH"] = str(ROOT / ".tools" / "bin") + os.pathsep + os.environ.get("PATH", "")
    project = json.loads((ROOT / "examples" / "gps-android-asturias.json").read_text(encoding="utf-8"))
    sketch = ROOT / "build" / "gps-android" / "PopkaWatch"
    output = ROOT / "build" / "gps-android" / "arduino"
    print("Preparando firmware para AMOLED 1.75 B/G (16 MB)...", flush=True)
    studio.write_sketch(project, str(sketch))
    compile_cmd, upload_cmd = studio.load_commands(args.puerto, "amoled175g", None, str(sketch), str(output))
    if os.name == "nt":
        # A conservative upload speed for the Windows board profile.
        for command in (compile_cmd, upload_cmd):
            fqbn_index = command.index("--fqbn") + 1
            command[fqbn_index] = command[fqbn_index].replace("UploadSpeed=921600", "UploadSpeed=512000")
    compile_cmd[2:2] = ["--jobs", "4"]
    print("Compilando...", flush=True)
    subprocess.run(compile_cmd, check=True)
    if args.cargar:
        print("Enviando el firmware a " + args.puerto + "...", flush=True)
        subprocess.run(upload_cmd, check=True)
    else:
        print("Compilación terminada. Para cargar, añade --cargar.", flush=True)


if __name__ == "__main__":
    main()
