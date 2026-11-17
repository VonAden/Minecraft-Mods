# ServerGuard

Server-side Bukkit plugin built against Spigot 1.21.4, for Paper/Spigot Java Edition servers running Minecraft 1.21.4 or compatible newer releases (Java 21+). Newer releases need in-game verification. This is a separate plugin from the Fabric mod in the repository root; Fabric servers cannot load it.

## Install

1. Build from the repository root: `./gradlew -p server-guard build` (build JDK: Java 25, emitted bytecode: Java 21).
2. Copy `server-guard/build/libs/server-guard-1.1.0.jar` into the server's `plugins` directory.
3. Restart the server.
4. As an operator, run `/serverguard` or `/sguard`. Alternatively grant `serverguard.admin` using your permissions plugin.
5. Click a menu icon to toggle its protection. Green means protection enabled; red means disabled. Settings save immediately to `plugins/ServerGuard/config.yml`, persist across restarts, and update other open admin menus.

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

Replace the old plugin JAR with the 1.1.0 JAR (remove the old JAR so only one copy is installed) and restart. Existing protection values are preserved; missing settings are added from the defaults. **All seven new protections start ON**, so existing gameplay is restricted until you configure the GUI.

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
