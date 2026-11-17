package com.example.simpleheal.guard;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum Protection {
    EXPLOSIONS("Explosions", Items.CREEPER_HEAD, "Prevents blasts, damage and block destruction."),
    TNT("TNT", Items.TNT, "Prevents TNT and TNT minecart spawning."),
    ROCKETS("Firework rockets", Items.FIREWORK_ROCKET, "Prevents rockets, including elytra boosts."),
    SHULKERS("Shulker boxes", Items.SHULKER_BOX, "Prevents placing and opening all box colors."),
    BUILDING("Building and breaking", Items.DIAMOND_PICKAXE, "Locks player block placement and breaking."),
    FIRE("Fire", Items.FLINT_AND_STEEL, "Stops ignition, spreading and burning."),
    LIQUIDS("Liquids", Items.LAVA_BUCKET, "Stops buckets and liquid spreading."),
    MOBS("Mob griefing", Items.ENDERMAN_SPAWN_EGG, "Disables vanilla mob griefing."),
    CREATIVE("Creative inventory / hotbar loads", Items.CHEST, "Rejects creative inventory changes.");

    public final String title;
    public final Item icon;
    public final String description;
    Protection(String title, Item icon, String description) {
        this.title = title; this.icon = icon; this.description = description;
    }
}
