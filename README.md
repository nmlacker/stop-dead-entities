# Stop Dead Entities

A client-side Fabric mod for Minecraft 26.1.x that stops dying entities getting in your way.

In vanilla, a dying mob stays targetable for its whole one-second death animation, so it soaks up hits meant for the mob behind it.

## Features

- **Click through dying entities.** A separate switch that works in every mode below.
- **When an entity dies:** keep the vanilla animation, fade it out (delay, duration and curve), or hide it instantly.
- **Extras:** turn off the tip-over, red tint and poof particles.
- **Sounds:** a mob's leftover sounds fade out when it dies. Death sounds still play.
- **Entity list:** pick mobs from a searchable list, used as a blacklist (everything except these) or a whitelist (only these). In blacklist mode, players and bosses also have their own switches.

Change settings through Mod Menu, or in `config/stopdeadentities.json`.

## Limits

- Fades last at most 20 ticks, because the server removes the corpse then.
- Flames, name tags and the enchantment glint disappear when a fade starts instead of fading.
- Not tested with shader packs or on multiplayer servers.
- Some servers may treat click-through as an unfair advantage. Check their rules first.

## Requirements

Fabric Loader 0.18.4+, Fabric API and Java 25. Mod Menu and Cloth Config are needed for the settings screen.

## Building

There is no Gradle build. `build.py` runs `javac` against the jars a Prism Launcher install already has. It expects Minecraft 26.1.2, Fabric Loader 0.19.3, and an instance containing Fabric API, Mod Menu and Cloth Config. It has only been run on Windows.

```
set PRISM_DIR=C:\path\to\PrismLauncher
set PRISM_INSTANCE=My Instance
python build.py
```

The jar is written to `build/`. To run the in-game tests in a hidden window with a separate game folder:

```
python build.py --test
python run_test.py C:\path\to\empty\folder minimal
```

`run_test.py` replaces the `mods` folder and `options.txt` in the folder you give it, so don't point it at a real instance.

## Credits

Sound fading is inspired by [Shut Up Dead Entities](https://github.com/diskria-minecraft/shut-up-dead-entities) by diskree (MIT). This is a separate implementation.

Written with Claude (AI).
