# ServerGuard

Server-side Bukkit plugin built against Spigot 1.21.4, for Paper/Spigot Java Edition servers running Minecraft 1.21.4 or compatible newer releases (Java 21+). Newer releases need in-game verification. This is a separate plugin from the Fabric mod in the repository root; Fabric servers cannot load it.

## Choose the server build first

These instructions are for **Paper/Spigot**, not vanilla, Fabric, Forge, or NeoForge. Creating a `plugins` folder does not add plugin support. Check the server software selected in your hosting panel or the startup log before installing.

The plugin currently compiles against **Spigot 1.21.4**. Compilation and handler tests do not establish compatibility with Minecraft 26.3. The repository root contains a separate **Minecraft 26.3 Fabric mod** installed in `mods` alongside Fabric API; it currently has fewer protection toggles than this plugin. Do not interchange these JARs.

## Install

1. Build from the repository root: `./gradlew -p server-guard build` (build JDK: Java 25, emitted bytecode: Java 21).
2. Copy `server-guard/build/libs/server-guard-1.1.1.jar` into the server's `plugins` directory.
3. Restart the server.
4. As an operator, run `/serverguard` or `/sguard`. Alternatively grant `serverguard.admin` using your permissions plugin.
5. Click a menu icon to toggle its protection. The sixteen toggles use all three chest rows in a centered, symmetric 5 / 6 / 5 layout. Enabled protections show their normal item icon and green title; disabled protections show a red stained-glass pane and red title. Hovering shows the protection name, description and ON/OFF state. Settings save immediately to `plugins/ServerGuard/config.yml`, persist across restarts, and update other open admin menus.

All sixteen protections default to **enabled** and apply server-wide to **all players, including admins**. There is no automatic admin bypass. This means players cannot build or break blocks until an admin disables that protection in the menu. The admin permission only allows managing settings.

| Toggle | Effect |
| --- | --- |
| Explosions | Cancels entity/block explosions, explosion priming, and explosion damage, including creepers, beds and respawn anchors. |
| TNT | Blocks TNT and TNT minecart use/placement/spawning/priming, including dispensing. |
| Rockets | Blocks firework use (including elytra boosts), spawning, dispensing, and firework damage. |
| Shulker boxes | Blocks all colors from being placed, opened or dispensed. Existing boxes and their contents remain. Carrying boxes is allowed. |
| Building and breaking | Cancels player block placement and breaking. This is a global build lock, not a claim system. |
| Fire | Blocks new ignition, fire spread, and block burning. Existing fire is not removed; fire damage is unchanged. |
| Liquids | Blocks bucket filling/emptying, bucket dispensing, and water/lava flow. Existing liquid blocks remain. |
| Mob griefing | Cancels entity block changes, such as endermen moving blocks or mobs trampling crops. This also affects non-mob entity block changes. |
| Entity protection | Blocks all entity damage (including PvP/environmental damage), hanging decoration removal, vehicle damage/destruction, entity right-click interactions, armor stand equipment changes and capturing mobs in buckets. |
| Block interactions | Blocks block/item interactions, including empty-hand use, switches, physical trampling, tools and harvesting. This also restricts normal item use such as food and bows. |
| Containers | Blocks opening external inventories, transfers through already-open windows, hopper inventory transfers and hopper pickups. Personal inventory/crafting remains available; the ServerGuard menu remains accessible. Other plugins' inventory menus are also blocked. |
| Pistons | Cancels extension and retraction, including existing machinery. |
| Entity spawning | Blocks new mobs (including natural spawns and breeding), hanging decorations, vehicles, end crystals and projectiles. Existing entities are not removed. Dropped items and experience are not included. |
| Item drops and pickups | Blocks player drops and player item pickups. Existing items are not deleted, and this does not prevent moving existing items within the player's own inventory. |
| Player commands | Blocks player-entered commands except exact roots in `allowed-player-commands`. This applies to admins too; console commands are unaffected. |
| Creative inventory | Cancels creative inventory modification packets, including saved hotbar loads, creative catalog selection, cloning and creative item deletion. Personal inventory interactions remain available, subject to the other toggles. |

**Saved hotbars:** Minecraft stores these on the client. A server plugin cannot delete saved presets, hide the save/load keys, or prevent saving a preset locally. This toggle rejects creative inventory changes on the server, which prevents loading those presets into the server inventory. Existing inventory items are not removed.

Toggles overlap deliberately: TNT still cannot explode while explosion protection is enabled, even if the TNT toggle is off. Disable both when you want TNT explosions. Other plugins or commands that directly edit worlds can bypass Bukkit events. These are global protection switches, not ownership-based plots, claims, anti-cheat or rollback. Existing inventories are not purged. World generation, existing command-block machinery, console/remote commands and plugin-initiated edits are outside player-command filtering. Other plugins can also undo cancellations. Keep administrator and world-edit permissions restricted to trusted accounts.

## Upgrade and command restrictions

Replace the old plugin JAR with the 1.1.1 JAR (remove the old JAR so only one copy is installed) and restart. Existing protection values are preserved; missing settings are added from the defaults. **All seven new protections start ON**, so existing gameplay is restricted until you configure the GUI.

The default player command allowlist contains `serverguard`, `sguard`, `serverguard:serverguard` and `serverguard:sguard`, keeping the menu accessible. Normal permission checks still apply; listing the GUI command does not grant access. All other player commands are denied, including commands typed by operators. Disable the command toggle through the GUI or edit `allowed-player-commands` while the server is stopped. The console can still administer the server.

Allowlist entries have no leading slash and match the complete command root, case-insensitively. Aliases and namespaced commands need separate entries. Arguments are unrestricted once a root is allowed: do not allow command wrappers such as `execute` or world-editing commands unless that access is intended. This is a command restriction layer, not a replacement for a permissions plugin.

## Verification

Build and mocked handler tests: `./gradlew -p server-guard build`. Tests exercise independent toggle behavior, entity damage, pistons, spawning, item drops, container/hopper access, already-open windows, interactions, and exact command roots/namespaces. Live server checks are still required:

- Confirm a non-admin cannot open the menu. Open two admin menus and verify toggles synchronize and survive restart.
- Attempt shift-click, number-key swap, double-click, dragging and creative cloning in the menu; its icons must not be obtainable.
- With protections enabled, test TNT/redstone/dispenser/TNT minecart, creeper, bed/anchor explosions, firework launch/elytra boost, all shulker colors, placement/breaking, ignition/spread, water/lava buckets and dispensers, and enderman block changes.
- Disable each toggle independently and confirm the corresponding action works when overlapping protections permit it. Repeat in another dimension.
- In creative mode, try loading a saved hotbar, catalog items, cloning and deleting items. With creative protection off, confirm normal creative behavior returns. Saving a preset locally remains possible in either state.

- With the new protections ON, test paintings/item frames, armor stands/equipment, boats/minecarts, mob buckets, PvP, entity interactions, chest theft, already-open windows, hopper/hopper-minecart transfers, both piston directions, farmland trampling, tools/harvesting, spawn eggs, breeding, projectiles, player drops and pickups.
- Confirm ordinary players cannot use the GUI, allowed GUI aliases still work for admins with command protection ON, disallowed command roots/aliases/namespaces are rejected, and console commands still work.
- Disable each new protection separately to verify the expected actions return when overlapping protections permit them. No ownership/plot bypass is provided.

## Plugin not appearing or command unknown

1. Confirm the actual server software and version from the startup log or hosting panel. On Paper/Spigot, enter `version` in the server console. The connected client's version alone does not identify the server version.
2. Enter `plugins` in the **server console**. The player-command protection may block `/plugins` in-game. If ServerGuard is absent or disabled, inspect the startup log for ServerGuard and the complete associated exception.
3. Verify that the JAR is in the running server instance's `plugins` directory, not a local client directory or another server instance. Keep only one ServerGuard JAR and perform a full stop/start.
4. Check the server's `logs/latest.log` for load/enable errors. `UnsupportedClassVersionError` indicates an incompatible Java runtime; this plugin emits Java 21 bytecode. `NoSuchMethodError` or `NoSuchFieldError` can indicate a server API mismatch. Do not change `api-version` in the JAR to conceal a compatibility error.
5. If ServerGuard is enabled, try `serverguard:serverguard` from an operator account in-game. This can distinguish a conflicting command from the plugin's own command. A permission-denied message means the command was found; verify `serverguard.admin` rather than treating that as a loading failure.

For diagnosis, provide the actual server software/version, the exact command response, and startup log lines mentioning ServerGuard plus the full exception. See [Paper's installation guide](https://docs.papermc.io/paper/adding-plugins/) and [troubleshooting guide](https://docs.papermc.io/paper/basic-troubleshooting/).
