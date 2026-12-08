package com.example.serverguard;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

/** Shared policy for inventory filtering, placement and world cleanup. */
final class GuardRules {
    private GuardRules() {}
    static boolean explosiveItem(Material type) {
        String name = type.name();
        return type == Material.TNT || type == Material.TNT_MINECART || type == Material.END_CRYSTAL
            || type == Material.RESPAWN_ANCHOR || type == Material.FIREWORK_ROCKET || type == Material.FIREWORK_STAR
            || name.endsWith("_BED") || name.equals("BED") || type == Material.FIRE_CHARGE
            || name.equals("WIND_CHARGE") || name.equals("CREEPER_SPAWN_EGG")
            || name.equals("GHAST_SPAWN_EGG") || name.equals("WITHER_SKELETON_SKULL")
            || name.equals("WITHER_SPAWN_EGG");
    }
    static boolean explosiveEntity(EntityType type) {
        return switch (type.name()) {
            case "TNT", "TNT_MINECART", "END_CRYSTAL", "FIREWORK_ROCKET", "CREEPER", "WITHER", "GHAST",
                 "FIREBALL", "SMALL_FIREBALL", "DRAGON_FIREBALL", "WITHER_SKULL", "WIND_CHARGE", "BREEZE_WIND_CHARGE" -> true;
            default -> false;
        };
    }
    static boolean redstone(Material type) {
        String name = type.name();
        return switch (name) {
            case "REDSTONE", "REDSTONE_WIRE", "REDSTONE_BLOCK", "REDSTONE_TORCH", "REDSTONE_WALL_TORCH",
                 "REPEATER", "COMPARATOR", "OBSERVER", "PISTON", "STICKY_PISTON", "PISTON_HEAD", "MOVING_PISTON",
                 "LEVER", "TARGET", "DAYLIGHT_DETECTOR", "TRIPWIRE", "TRIPWIRE_HOOK", "DISPENSER", "DROPPER",
                 "HOPPER", "CRAFTER", "POWERED_RAIL", "DETECTOR_RAIL", "ACTIVATOR_RAIL", "REDSTONE_LAMP",
                 "SCULK_SENSOR", "CALIBRATED_SCULK_SENSOR", "SCULK_SHRIEKER", "TRAPPED_CHEST" -> true;
            default -> name.endsWith("_BUTTON") || name.endsWith("_PRESSURE_PLATE") || name.endsWith("COPPER_BULB");
        };
    }
}
