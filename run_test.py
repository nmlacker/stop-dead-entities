"""Runs the test mod in a hidden game with its own folder. Usage: python run_test.py <game_dir> <minimal|full> [a|b]
Parts a (targeting) b (visuals, sounds) and r (entity list) are independent and can run side by side."""
import json, os, pathlib, shutil, subprocess, sys, time
sys.argv, args = sys.argv[:1], sys.argv[1:]
import importlib.util
spec = importlib.util.spec_from_file_location("b", pathlib.Path(__file__).with_name("build.py")); b = importlib.util.module_from_spec(spec); spec.loader.exec_module(b)
game = pathlib.Path(args[0]); mods = game / "mods"
if mods.exists(): shutil.rmtree(mods)
mods.mkdir(parents=True)
wanted = ["modmenu-*", "cloth-config-*", "fabric-api-*"] if args[1] == "minimal" else ["*"]
for w in wanted:
    for jar in b.MODS.glob(w + ".jar"):
        # Skipped: crash popups, and mods that would show or throttle the hidden window.
        if not jar.name.lower().startswith(("stopdeadentities", "crashassistant", "borderless", "cubes-without", "cwb", "dynamic-fps", "e4mc")): shutil.copy(jar, mods)
if "nomod" not in args: shutil.copy(b.main, mods)
shutil.copy(b.ROOT / "build/sdetest.jar", mods)
(game / "options.txt").write_text("soundCategory_master:0.01\nsoundCategory_music:0.0\npauseOnLostFocus:false\nonboardAccessibility:false\nrenderDistance:4\nmaxFps:60\nguiScale:2\nskipMultiplayerWarning:true\n")
shutil.rmtree(game / "sdetest", ignore_errors=True)
cp = [p for p in b.classpath() if "mixinextras" not in p.name and not p.name.startswith(("modmenu", "cloth-config", "fabric-renderer"))]
cp += [b.maven(f"org.ow2.asm:{a}:9.10.1") for a in ("asm", "asm-analysis", "asm-commons", "asm-tree", "asm-util")]
cp = list(dict.fromkeys(str(p) for p in cp))
cmd = ["java", "-Xmx2500M", "-Dsde.part=" + (args[2] if len(args) > 2 else ""), "-cp", ";".join(cp), "net.fabricmc.loader.impl.launch.knot.KnotClient", "--username", "SdeTest", "--version", "26.1.2",
       "--gameDir", str(game), "--assetsDir", str(b.PRISM / "assets"), "--assetIndex", json.loads((b.PRISM / "meta/net.minecraft/26.1.2.json").read_text())["assetIndex"]["id"],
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
