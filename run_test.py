"""Runs the test mod in a hidden game with its own folder. Usage: python run_test.py <game_dir> <minimal|full> [a|b|r|load]
Build first: gradle assemble remapTestModJar. Parts a (targeting), b (visuals, sounds) and r (entity list) can run side by side.
Set PRISM_DIR (launcher data folder) and PRISM_INSTANCE (a 1.21.11 instance with Fabric API, Mod Menu and Cloth Config).
SDE_JAR tests another build of the mod."""
import json, os, pathlib, shutil, subprocess, sys, time
ROOT = pathlib.Path(__file__).resolve().parent
PRISM = pathlib.Path(os.environ.get("PRISM_DIR") or pathlib.Path.home() / "AppData/Roaming/PrismLauncher")
MODS = PRISM / "instances" / os.environ.get("PRISM_INSTANCE", "Fabulously Optimized") / "minecraft/mods"
LIBS = PRISM / "libraries"
MC, LOADER = "1.21.11", os.environ.get("LOADER", "0.19.3")
args = sys.argv[1:]

def maven(coord):
    g, a, v, *c = coord.split(":")
    return LIBS / g.replace(".", "/") / a / v / f"{a}-{v}{'-' + c[0] if c else ''}.jar"

def meta(name): return json.loads((PRISM / "meta" / f"{name}.json").read_text())

mc = meta(f"net.minecraft/{MC}")
lwjgl = next(r for r in mc["requires"] if r["uid"].startswith("org.lwjgl"))
cp = [LIBS / f"com/mojang/minecraft/{MC}/minecraft-{MC}-client.jar", maven(f"net.fabricmc:intermediary:{MC}")]
for part in (meta(f"net.fabricmc.fabric-loader/{LOADER}"), mc, meta(f"{lwjgl['uid']}/{lwjgl.get('equals') or lwjgl['suggests']}")):
    for lib in part["libraries"]:
        art = lib.get("downloads", {}).get("artifact", {})
        path = LIBS / art["path"] if "path" in art else maven(lib["name"])
        if path.exists() and not ("natives-" in path.name and "windows" not in path.name): cp.append(path)

game = pathlib.Path(args[0]).resolve(); mods = game / "mods"
if mods.exists(): shutil.rmtree(mods)
mods.mkdir(parents=True)
for w in ["modmenu-*", "cloth-config-*", "fabric-api-*"] if args[1] == "minimal" else ["*"]:
    for jar in MODS.glob(w + ".jar"):
        # Skipped: crash popups, and mods that would show or throttle the hidden window.
        if not jar.name.lower().startswith(("stopdeadentities", "crashassistant", "borderless", "cubes-without", "cwb", "dynamic-fps", "e4mc")): shutil.copy(jar, mods)
if "nomod" not in args: shutil.copy(os.environ.get("SDE_JAR") or next((ROOT / "build/libs").glob("stopdeadentities-*.jar")), mods)
shutil.copy(ROOT / "build/testmod/sdetest.jar", mods)
(game / "options.txt").write_text("soundCategory_master:0.01\nsoundCategory_music:0.0\npauseOnLostFocus:false\nonboardAccessibility:false\nrenderDistance:4\nmaxFps:60\nguiScale:2\nskipMultiplayerWarning:true\n")
shutil.rmtree(game / "sdetest", ignore_errors=True)
cmd = [os.environ.get("TEST_JAVA", "java"), os.environ.get("TEST_HEAP", "-Xmx2500M"), "-Dsde.part=" + (args[2] if len(args) > 2 else ""), "-cp", ";".join(dict.fromkeys(map(str, cp))), "net.fabricmc.loader.impl.launch.knot.KnotClient", "--username", "SdeTest", "--version", MC,
       "--gameDir", str(game), "--assetsDir", str(PRISM / "assets"), "--assetIndex", mc["assetIndex"]["id"],
       "--uuid", "00000000000000000000000000000001", "--accessToken", "0", "--versionType", "test", "--width", "1280", "--height", "720"]
start = time.time()
with open(game / "out.log", "w") as log:
    try: code = subprocess.run(cmd, cwd=game, stdout=log, stderr=subprocess.STDOUT, timeout=120).returncode
    except subprocess.TimeoutExpired: code = "timeout"
print(*args[1:], "exit", code, f"{time.time()-start:.0f}s")
if "load" in args:
    text = (game / "out.log").read_text(errors="replace")
    print("LOAD", "stall error" if "Caught error loading resourcepacks" in text else "clean", "| reached sound engine:", "Sound engine started" in text)
    sys.exit()
r = game / "sdetest/results.txt"
print(r.read_text() if r.exists() else "NO RESULTS\n" + (game / "out.log").read_text(errors="replace")[-5000:])
