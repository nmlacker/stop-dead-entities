# Stop Dead Entities

A client-side Fabric mod for Minecraft 1.21.11 that stops dying entities getting in your way.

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
- Held items whose models come from a mod using Fabric's custom mesh format may not fade; they disappear at the end instead.
- Not tested with shader packs or on multiplayer servers.
- Some servers may treat click-through as an unfair advantage. Check their rules first.

## Requirements

Fabric Loader 0.18.4+, Fabric API and Java 21. Mod Menu and Cloth Config are needed for the settings screen.

## Download

This branch is for Minecraft 1.21.11. Get the jar from the [0.2.0 release for 1.21.11](https://github.com/nmlacker/stop-dead-entities/releases/tag/v0.2.0%2B1.21.11) and put it in your `mods` folder with Fabric API. The [main branch](https://github.com/nmlacker/stop-dead-entities) is for 26.1.

## Building

With Java 25 and Gradle 9.9 or newer, run `gradle assemble`. The jar is written to `build/libs/`. GitHub Actions does the same for every push, and publishes a release when a version tag is pushed.

To run the in-game tests, build with `gradle assemble remapTestModJar`, then see the top of `run_test.py`. They need a Prism Launcher install with a 1.21.11 instance, and have only been run on Windows.

## Credits

Sound fading is inspired by [Shut Up Dead Entities](https://github.com/diskria-minecraft/shut-up-dead-entities) by diskree (MIT). This is a separate implementation.

Written with Claude (AI).
