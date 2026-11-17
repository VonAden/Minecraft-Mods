# Simple Heal + ServerGuard — Fabric Minecraft 26.3

A server-side Java mod for **Minecraft Java Edition 26.3** using **Fabric**, with operator commands and a chest GUI for server protections.
Type `/heal` to restore your health, hunger, and saturation.
Requires cheats enabled in single-player or operator permission level 2 on a server.
`/heal` heals only the player running it.

Type `/tpall` to teleport every other online player to your current position,
including players in other dimensions. Each player keeps their facing direction.
The command runs once each time you enter it and reports how many players were teleported.
Both commands require operator permission level 2 (or cheats) and must be run by a player.
When you are alone, `/tpall` reports zero players teleported.

## Build

Install a **Java 25 JDK** and set `JAVA_HOME` if needed. Gradle is included via the wrapper.

```sh
./gradlew build
```

On Windows, use `gradlew.bat build`.
The installable mod is `build/libs/simple-heal-1.3.0.jar` (use the file without `-sources`).

## Play

1. Install Fabric Loader for Minecraft **26.3** using the [Fabric installer](https://fabricmc.net/use/installer/).
2. Download [Fabric API for 26.3](https://modrinth.com/mod/fabric-api/versions?g=26.3).
3. Put Fabric API and the built mod JAR into your Minecraft instance's `mods` folder.
4. Launch Fabric, open a world with cheats enabled, and type `/heal`.

On a dedicated server, install both JARs into the server's `mods` folder and grant the player operator permission. Clients do not need this mod to join.

## Development

```sh
./gradlew runClient
./gradlew runServer
```

The development server requires accepting Minecraft's EULA in `run/eula.txt` before it can start.
The mod's command registration is in [SimpleHealMod.java](src/main/java/com/example/simpleheal/SimpleHealMod.java).
Dependency versions are in [gradle.properties](gradle.properties).

## ServerGuard for Minecraft 26.3

Run `/serverguard` as an operator with permission level 2 or higher to open a standard three-row chest GUI. Clients do not need this mod. Click an icon to toggle its protection; green means protection ON, red means OFF. Every change saves immediately to `config/serverguard.properties`, persists across restarts, and updates other open admin menus. If saving fails, the toggle is reverted and the admin is notified. You can also edit the file while the server is stopped.

**All protections default ON and apply to everyone, including operators, in every dimension.** Disable the building/breaking protection in the GUI to allow players to build. Admin permission controls the menu; it does not bypass protections.

| Protection | What it blocks |
| --- | --- |
| Explosions | Server explosions, including block destruction, blast damage and knockback from TNT, creepers, beds and respawn anchors; also firework explosions. |
| TNT | TNT placement/use, TNT and TNT minecart spawning, dispenser use, TNT priming and TNT blast effects. Already-loaded primed TNT is discarded. |
| Firework rockets | Launches, dispenser use, elytra boosts and rocket explosions. Existing loaded rockets are discarded on their next tick. |
| Shulker boxes | Placement, dispenser placement and opening all colors. Already-open shulker menus close. Boxes and contents are not deleted; carrying and hopper transfers are allowed. |
| Building and breaking | Player block placement and breaking. This is a global building lock, not a land-claim system. |
| Fire | New fire block placement/ignition, spreading and burning from fire blocks. Existing fire remains; fire damage and campfires are unchanged. |
| Liquids | Player buckets, dispenser buckets, new fluid/waterlogged block placement and liquid ticking/spreading. Existing fluids remain. |
| Mob griefing | Overrides reads of the vanilla `mob_griefing` rule to false. This also affects villager farming and mob item pickup. Turning protection off restores the world's own rule value. |
| Creative inventory / hotbar loads | Rejects creative inventory item changes, including saved hotbar loads, creative item selection, cloning and deletion packets. Existing inventory contents remain. |

Minecraft stores saved hotbar presets **on the client**. A server mod cannot delete those presets or remove the save/load keyboard shortcuts. Blocking hotbar loading requires rejecting creative inventory changes generally: the network does not identify a hotbar load separately. Saving a preset locally remains possible. Survival inventory interactions continue normally.

Protections overlap: disabling TNT protection still leaves TNT explosions blocked if explosion protection is ON. Likewise, fire or liquid item placement can remain blocked by the global building lock. Turning protection OFF permits normal vanilla behavior subject to other toggles, world rules and other mods.

This is prevention for the actions above, not a complete anti-grief/anti-cheat or rollback system. Container theft, PvP, entity decorations, pistons, terrain generation, commands and mods directly editing chunks are outside these protections. Existing damage is not repaired. Test on a copy of your world before deployment.

### Verification

`./gradlew build` compiles against the exact 26.3 dependencies and runs a bytecode test checking all 18 injection target signatures against Minecraft 26.3. This verifies hook compatibility, not in-game behavior. Live multiplayer verification is still required:

- Confirm `/heal` and `/tpall` still work and `/serverguard` rejects non-operators and console use.
- Open two admin menus; confirm toggles synchronize, persist across a restart, and stop accepting clicks when operator permission is revoked.
- Try shift-clicking, dragging, number-key swapping, double-clicking, dropping and creative cloning menu icons. Icons must not be obtainable; player inventory and cursor items must remain intact.
- With protections ON, test TNT/redstone/minecart/dispenser, creeper, bed and respawn anchor, rockets/elytra, shulker colors, player placement/breaking, fire, buckets/waterlogging/dispensers, and mob griefing. Repeat in another dimension.
- Turn each toggle OFF with overlapping toggles OFF and confirm normal behavior returns. Include existing fire and fluids, shulkers already open, and TNT/rockets already loaded when enabling protection.
- Try loading a saved creative hotbar and taking items from the creative catalog with creative protection ON and OFF. Saving presets locally must remain possible.

### Older Paper/Spigot variant

The separate [Paper/Spigot project](server-guard/README.md) targets 1.21.4 and is not the 26.3 deliverable. For this repository's Minecraft 26.3 Fabric server, install the root build JAR in `mods`, not `plugins`.
