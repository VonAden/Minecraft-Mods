# Minecraft Mods & Plugins

Minecraft Java Edition projects created in this repository. ServerGuard is the current project; the earlier Fabric mod is retained in Git history.

| Project | What it does | Where to install |
| --- | --- | --- |
| **[ServerGuard 2.0.0](server-guard/README.md)** — current | Admin protection menu and automatic cleanup for explosives, shulker boxes, redstone, entities, containers, creative inventory, spawning, item transfers and beacon/anchor access. | **Server only:** Paper/Spigot, in `plugins/`. Players need no client installation. |
| **[Simple Heal + ServerGuard 1.3.0](https://github.com/VonAden/Minecraft-Mods/tree/dae20f88bddf512fccec655f6483ad5d04e3f638)** — historical, removed from `main` | One Fabric mod: `/heal` restores your health/hunger/saturation; `/tpall` brings other online players to you across dimensions; `/serverguard` controls earlier protections for explosions, TNT, rockets, shulkers, building, fire, liquids, mob griefing and creative inventory. | **Server only:** Fabric, in `mods/`, alongside Fabric API. Players joining the server need no client installation. Also usable in a local Fabric singleplayer instance. |

## ServerGuard: install or upgrade

Built against **Spigot 1.21.4**, plugin API **1.21**, with **Java 21 bytecode**. Your server may require newer Java; compatibility with other Minecraft versions needs live verification.

1. Build with **JDK 25** and installed **Gradle 9.8.2**: `gradle -p server-guard build`. No Gradle wrapper is included on the current branch.
2. Back up worlds/player data and stop the server. Remove older ServerGuard JARs, then copy `server-guard/build/libs/server-guard-2.0.0.jar` into the server's `plugins/` folder.
3. Start the server. In-game, run `/serverguard` or `/sguard` as an operator or with `serverguard.admin`. Click protections to toggle them; changes save immediately to `plugins/ServerGuard/config.yml`. Restart after manual config edits.

**New installs enable every protection. Cleanup permanently deletes prohibited blocks, items and entities, including beds, shulker boxes and their contents, and redstone machinery and its contents.** Operators bypass personal restrictions, but global world cleanup, explosion suppression and redstone shutdown still affect their constructions. Cleanup covers loaded chunks across all worlds; other regions are cleaned when loaded.

No additional plugin dependencies are required. This JAR requires Paper/Spigot; vanilla and Fabric servers cannot load it. See the linked project README for individual toggles and cleanup details.

## Historical Fabric mod: installation differences

The last snapshot is **`dae20f8`**; its sources/build files are absent from current `main`. Build that snapshot with **JDK 25** and its wrapper, `./gradlew build`, to produce `build/libs/simple-heal-1.3.0.jar`.

- Requires **Minecraft 26.3**, **Java 25**, **Fabric Loader 0.20.1+** and matching **Fabric API**. Put the mod JAR and Fabric API in the Fabric server's `mods/` folder, then restart.
- For **singleplayer**, install the same files in your local Fabric instance's `mods/` folder and enable cheats. Dedicated-server players need no client copy.
- All three commands require an in-game player with **operator level 2 or higher**, or singleplayer cheats. Protection settings save to `config/serverguard.properties`.
- This older protection system defaults ON **for everyone, including operators**, and locks building/breaking until disabled. It blocks shulker placement/access without deleting the boxes or contents.

Bukkit plugin JARs belong in `plugins/`; Fabric mod JARs belong in `mods/`. Neither project has a separate client-only component.
