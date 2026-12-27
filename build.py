"""Builds the mod with plain javac against the jars Prism already has. Usage: python build.py [--test]
Set PRISM_DIR (launcher data folder) and PRISM_INSTANCE (an instance with Fabric API, Mod Menu and Cloth Config)."""
import json, os, pathlib, shutil, subprocess, sys, zipfile
ROOT = pathlib.Path(__file__).resolve().parent
PRISM = pathlib.Path(os.environ.get("PRISM_DIR") or pathlib.Path.home() / "AppData/Roaming/PrismLauncher")
MODS = PRISM / "instances" / os.environ.get("PRISM_INSTANCE", "Fabulously Optimized") / "minecraft/mods"
LIBS = PRISM / "libraries"
VERSION = json.loads((ROOT / "src/main/resources/fabric.mod.json").read_text())["version"]

def classpath():
    loader = LIBS / "net/fabricmc/fabric-loader/0.19.3/fabric-loader-0.19.3.jar"
    extras = ROOT / "build/mixinextras.jar"
    if not extras.exists():
        with zipfile.ZipFile(loader) as z:
            name = next(n for n in z.namelist() if "mixinextras" in n and n.endswith(".jar"))
            extras.write_bytes(z.read(name))
    renderer = ROOT / "build/fabric-renderer-api.jar"
    if not renderer.exists():
        with zipfile.ZipFile(next(MODS.glob("fabric-api-*.jar"))) as z:
            renderer.write_bytes(z.read(next(n for n in z.namelist() if "fabric-renderer-api-v1" in n)))
    mc = json.loads((PRISM / "meta/net.minecraft/26.1.2.json").read_text())
    jars = [LIBS / l["downloads"]["artifact"]["path"] if "path" in l["downloads"]["artifact"] else maven(l["name"])
            for l in mc["libraries"] if "artifact" in l.get("downloads", {})]
    return [LIBS / "com/mojang/minecraft/26.1.2/minecraft-26.1.2-client.jar", loader, extras, renderer,
            maven("net.fabricmc:sponge-mixin:0.17.3+mixin.0.8.7"), *MODS.glob("modmenu-*.jar"), *MODS.glob("cloth-config-*.jar"),
            *[j for j in jars if j.exists()], *LIBS.glob("org/slf4j/slf4j-api/*/*.jar"), *LIBS.glob("org/lwjgl/**/lwjgl*3.4.1.jar")]

def maven(coord):
    g, a, v, *c = coord.split(":")
    return LIBS / g.replace(".", "/") / a / v / f"{a}-{v}{'-' + c[0] if c else ''}.jar"

def build(source, jar, extra=()):
    out = ROOT / "build" / jar.stem
    shutil.rmtree(out, ignore_errors=True); out.mkdir(parents=True)
    args = out.parent / f"{jar.stem}.args"
    cp = ";".join(str(p).replace("\\", "/") for p in [*classpath(), *extra])
    files = "\n".join(f'"{f.as_posix()}"' for f in (source / "java").rglob("*.java"))
    args.write_text(f'--release 25\n-proc:none\n-encoding UTF-8\n-Xlint:-options\n-d "{out.as_posix()}"\n-cp "{cp}"\n{files}\n')
    subprocess.run(["javac", f"@{args}"], check=True)
    shutil.copytree(source / "resources", out, dirs_exist_ok=True)
    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as z:
        for f in sorted(out.rglob("*")):
            if f.is_file(): z.write(f, f.relative_to(out).as_posix())
    print("built", jar)

(ROOT / "build").mkdir(exist_ok=True)
main = ROOT / "build" / f"stopdeadentities-{VERSION}+26.1.jar"
if __name__ == "__main__":
    build(ROOT / "src/main", main)
    if "--test" in sys.argv: build(ROOT / "src/test", ROOT / "build/sdetest.jar", [main])
