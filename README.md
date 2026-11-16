# Simple Heal — Fabric Minecraft mod

A small Java mod for **Minecraft Java Edition 26.3** using **Fabric**.
Type `/heal` to restore your health, hunger, and saturation.
Requires cheats enabled in single-player or operator permission level 2 on a server.
The command heals only the player running it; the server console cannot use it.

## Build

Install a **Java 25 JDK** and set `JAVA_HOME` if needed. Gradle is included via the wrapper.

```sh
./gradlew build
```

On Windows, use `gradlew.bat build`.
The installable mod is `build/libs/simple-heal-1.1.0.jar` (use the file without `-sources`).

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
