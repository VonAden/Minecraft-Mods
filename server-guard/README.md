# ServerGuard 2.0

A Paper/Spigot server plugin with an operator chest menu for server-wide protection and automatic cleanup. Built against Spigot 1.21.4 with Java 21 bytecode. The earlier version loaded on the user's Paper 26.3 test server; this version still needs live verification on that server.

## Install or upgrade

1. Back up the worlds and player data before installing: **enabled cleanup permanently deletes prohibited blocks, items and entities without drops**.
2. Build with Java 25 and Gradle 9.8.2: from this repository, run `gradle -p server-guard build`. The repository's root wrapper may not be present; an installed Gradle can build this independent project.
3. Stop the server. Remove older ServerGuard JARs and copy `server-guard/build/libs/server-guard-2.0.0.jar` into the running Paper/Spigot server's `plugins` folder.
4. Start the server, then run `/serverguard` or `/sguard` in-game as an operator. The console command `op <player>` grants operator status. A non-operator with `serverguard.admin` may manage the GUI but does not gain operator bypass.
5. Click a toggle. Settings save immediately to `plugins/ServerGuard/config.yml` and synchronize across open menus. Restart to apply manual config edits.

The menu is a **54-slot double chest**, with centered buttons. Enabled buttons retain their item icons and green titles; OFF buttons use red glass panes. Vanilla chest screens always display the player inventory underneath. A server-only Bukkit plugin cannot remove that panel; this menu cancels all clicks/drags, including the player-inventory area, to protect its buttons.

## Operator bypass and global rules

**Operators bypass personal restrictions**: container access, creative inventory and hotbar loads, entity interactions/damage, item drops/pickups, spawn eggs, vehicle/decorative placement and restricted beacon/anchor access. Operators' personal inventories, ender chests and cursor items are not sanitized. Ordinary building and breaking are allowed for everyone, subject to prohibited-item deletion and other server settings/plugins.

Two world rules remain global:

- **Explosive cleanup and explosion suppression** apply in every world, including operator-created explosives. Operators may hold explosive items, but deployed explosives are deleted and explosions are suppressed while protection is ON.
- **Redstone shutdown applies to everyone**, including operator-built circuits. Operators may hold the items but cannot run machinery or keep its placed components while shutdown is ON.

World cleanup also deletes prohibited shulker blocks and items in shared world storage. There is no persistent ownership tracking for world blocks, inventories or automation. An operator bypass does not exempt their world constructions from global cleanup. Console and other-plugin actions are not subject to player permission checks, but their resulting explosives and redstone still face global cleanup.

## Current toggles

All toggles default to ON for a new installation. Existing retained settings are preserved on upgrade.

| Toggle / config key | Effect |
| --- | --- |
| Delete explosive items and entities / `explosions` | Removes TNT, TNT minecarts, end crystals, respawn anchors, **all beds**, firework rockets/stars, fire charges, wind charges, creeper/ghast eggs and wither skull items from non-op inventories and world storage/blocks where applicable. Removes loaded TNT, TNT minecarts, crystals, fireworks, creepers, withers, ghasts and explosive projectile entities. Cancels entity/block explosions, TNT priming and firework explosions. Beds are prohibited in every dimension because they can explode in some dimensions. |
| Delete shulker boxes / `shulker-boxes` | Removes all colored/uncolored shulker box items and placed blocks. **Contents are deleted with the box**. Non-op access is blocked before cleanup reaches a box. |
| Mob griefing / `mob-griefing` | Stops non-operator entity block changes. |
| Creative inventory / `creative-inventory` | Rejects non-op creative inventory modifications, including saved hotbar loads. Operators bypass it. |
| Entity protection / `entity-protection` | Stops non-op damage, decoration removal, vehicle destruction, equipment changes, entity interactions and mob buckets. Operators may act normally. Environmental damage remains suppressed for non-op entities. |
| Containers / `containers` | Stops non-op container access and transfers from already-open windows. Personal inventory/crafting and the admin menu remain available. Automated inventory transfers are blocked; operators can open containers directly. |
| Entity spawning / `entity-spawning` | Stops non-op spawn-egg use, entity placement and projectiles; also restricts non-op entity interaction to prevent breeding. Operators may place vehicles/decorations and use non-explosive spawn eggs/projectiles. Natural spawning and console summons otherwise follow server settings. Explosive entities are deleted globally by the explosive toggle. |
| Item drops and pickups / `item-transfers` | Stops non-op item drops/pickups. Prohibited dropped items are deleted rather than returned. |
| Redstone / `redstone` | Forces redstone current changes to zero, blocks piston movement, dispenser/dropper use, automatic crafter crafting and hopper transfers/pickups. Removes placed redstone components and circuit items from non-op inventories/shared storage. Applies globally to every world and operator machinery. |
| Restricted blocks / `restricted-blocks` | Prevents non-op beacon GUIs and respawn-anchor interaction. Anchors are also deleted globally when explosive cleanup is enabled. Operators bypass access checks. |

Removed options: TNT/rockets are consolidated under explosive cleanup; building/breaking, fire, liquids, general block interactions and player commands are gone. The old piston option is replaced by global redstone shutdown. Old config keys and the player-command allowlist are removed on startup. **This plugin no longer restricts player commands.** Lava, fire and ordinary interactions follow your server settings; fire charges are still prohibited as explosive-projectile items.

## Cleanup timing and scope

Cleanup starts automatically and covers all dimensions/worlds registered with the server. It scans chunks that are already loaded and queues newly loaded/generated chunks. It **never forces unloaded chunks to load**, so offline regions are cleaned when they load. Offline players' inventory files are not edited; non-ops are sanitized on join.

Block scanning is spread across ticks. Set `cleanup.blocks-per-tick` (default 8192, clamped to 256–65536) to tune workload. Loaded chunks are requeued every 30 seconds to catch later command/plugin changes. Player inventories, ender chests, cursor items, dropped items, inventory-holding entities and explosive entities are swept once per second. Cleanup is eventual: a large loaded world can take time to finish. Immediate event handlers suppress explosions and redstone activity while scans run.

Redstone components include dust/wire, sources/torches, repeaters/comparators, observers, pistons/heads, levers/buttons/plates, targets, daylight detectors, tripwire/hooks, dispensers/droppers/hoppers/crafters, powered/detector/activator rails, lamps, sculk sensors/shriekers, trapped chests and copper bulbs. **Deleting storage machinery deletes its contents too.** Switching the toggle OFF permits new circuitry but cannot restore deleted blocks/items.

This covers standard Bukkit events and the listed vanilla materials/entities. It does not guarantee control of custom mod/plugin circuitry or plugins writing directly to chunks. Existing beacon effects are not disabled by the access toggle. No land claims or rollback are provided. Server settings/other plugins can still restrict operators; ServerGuard does not override their restrictions.

Saved hotbar presets are client data: this plugin cannot erase them or remove client keyboard shortcuts. It can reject non-op loads and sanitize prohibited items. Bundles and container-item inventories are inspected recursively for prohibited items. When shulker deletion is ON, the whole box and its contents are deleted. Nested storage beyond 16 levels is discarded to bound processing; custom plugin item data is outside this inspection.

## Verification

`gradle -p server-guard build` compiles the plugin and runs mocked handler/cleanup tests. These verify operator bypass, beacon/anchor restrictions, global redstone events, item classification and deletion, bounded scanning and avoiding forced chunk loads. Live Paper tests remain necessary:

- Open the double-chest GUI; test centered buttons, OFF icons, synchronization, save/restart and click/drag/number-key safety.
- Compare an operator and a non-operator: creative/hotbars, ordinary block placement/breaking, containers, entity damage/equipment, vehicles, eggs, projectiles, drops and pickups. Commands, lava/fire and normal block interactions should follow server settings.
- In every dimension, check pre-existing and newly introduced TNT, fireworks, crystals, anchors, beds and explosive mobs/projectiles. Check inventories, ender chests, cursor items, containers and dropped items. Repeat after unloading/reloading chunks and joining with stored items.
- Test operator and non-op redstone circuits: clocks, torches, levers, buttons, plates, observers, sensors, pistons, dispensers, hoppers, rails and crafters. No circuitry should operate with shutdown ON, and scanned machinery should disappear without drops.
- Test beacon/anchor access with explosive cleanup OFF to isolate the access restriction. Operators should open them; non-ops should not. Toggle each protection OFF independently and check behavior, accounting for overlapping rules.

## Troubleshooting

Use the Paper server console to run `plugins` and inspect startup errors. This JAR cannot load on vanilla or Fabric. If ServerGuard is enabled but the in-game command appears unknown, confirm operator status or `serverguard.admin`, then try `/serverguard:serverguard`. Provide the actual Paper version and relevant startup/command exceptions from the server log when reporting a problem.
