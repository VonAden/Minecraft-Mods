package com.example.simpleheal.guard;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public final class Guard {
    private Guard() {}
    public static void initialize() {
        GuardSettings.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("serverguard")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(context -> {
                    context.getSource().getPlayerOrException().openMenu(new SimpleMenuProvider(
                        (id, inventory, player) -> new GuardMenu(id, inventory), Component.literal("ServerGuard protections")));
                    return 1;
                }));
        });
    }
    public static boolean blockedItem(ItemStack stack) {
        return (GuardSettings.enabled(Protection.TNT) && (stack.is(Items.TNT) || stack.is(Items.TNT_MINECART)))
            || (GuardSettings.enabled(Protection.ROCKETS) && stack.is(Items.FIREWORK_ROCKET))
            || (GuardSettings.enabled(Protection.SHULKERS) && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof ShulkerBoxBlock)
            || (GuardSettings.enabled(Protection.LIQUIDS) && (stack.getItem() instanceof BucketItem || stack.getItem() instanceof SolidBucketItem))
            || (GuardSettings.enabled(Protection.FIRE) && (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)));
    }
}
