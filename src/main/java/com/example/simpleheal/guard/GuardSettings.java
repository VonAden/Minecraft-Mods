package com.example.simpleheal.guard;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Properties;
import org.slf4j.LoggerFactory;
import net.fabricmc.loader.api.FabricLoader;

public final class GuardSettings {
    private static final EnumMap<Protection, Boolean> VALUES = new EnumMap<>(Protection.class);
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("serverguard.properties");
    static { for (Protection p : Protection.values()) VALUES.put(p, true); }
    private GuardSettings() {}
    public static boolean enabled(Protection p) { return VALUES.get(p); }
    public static void load() {
        Properties properties = new Properties();
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE)) { properties.load(reader); }
            catch (IOException e) { throw new IllegalStateException("Cannot read ServerGuard settings", e); }
        }
        for (Protection p : Protection.values()) {
            String value = properties.getProperty(p.name().toLowerCase(Locale.ROOT), "true");
            if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false"))
                throw new IllegalStateException("Invalid ServerGuard setting: " + p.name());
            VALUES.put(p, Boolean.parseBoolean(value));
        }
        if (!Files.exists(FILE)) save();
    }
    public static boolean toggle(Protection p) {
        VALUES.put(p, !enabled(p));
        if (save()) return true;
        VALUES.put(p, !enabled(p));
        return false;
    }
    private static boolean save() {
        Properties properties = new Properties();
        for (Protection p : Protection.values()) properties.setProperty(p.name().toLowerCase(Locale.ROOT), enabled(p) + "");
        Path temporary = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                properties.store(writer, "ServerGuard: true enables protection, applies to everyone including operators");
            }
            Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (IOException e) {
            LoggerFactory.getLogger("ServerGuard").error("Cannot save protection settings", e);
            return false;
        }
    }
}
