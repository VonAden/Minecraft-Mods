package com.example.simpleheal.guard;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public final class GuardMenu extends ChestMenu {
    public GuardMenu(int id, Inventory inventory) {
        super(MenuType.GENERIC_9x3, id, inventory, new SimpleContainer(27), 3);
        refresh();
    }
    public static boolean isAdmin(Player player) {
        return player instanceof ServerPlayer serverPlayer
            && Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(serverPlayer.createCommandSourceStack());
    }
    private void refresh() {
        for (Protection protection : Protection.values()) {
            boolean enabled = GuardSettings.enabled(protection);
            ItemStack icon = new ItemStack(protection.icon);
            icon.set(DataComponents.CUSTOM_NAME, Component.literal(protection.title)
                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
            icon.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal(protection.description).withStyle(ChatFormatting.GRAY),
                Component.literal(enabled ? "Protection ON" : "Protection OFF")
                    .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED),
                Component.literal("Click to toggle (applies to everyone)").withStyle(ChatFormatting.YELLOW))));
            getContainer().setItem(9 + protection.ordinal(), icon);
        }
    }
    @Override public boolean stillValid(Player player) { return isAdmin(player); }
    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
    @Override public void clicked(int slot, int button, ContainerInput input, Player player) {
        // Never delegate to vanilla inventory mutation: icons cannot be moved or cloned.
        if (isAdmin(player) && input == ContainerInput.PICKUP && (button == 0 || button == 1)
            && slot >= 9 && slot < 9 + Protection.values().length) {
            if (!GuardSettings.toggle(Protection.values()[slot - 9])) {
                ((ServerPlayer)player).sendSystemMessage(Component.literal("Could not save setting; protection unchanged.").withStyle(ChatFormatting.RED));
            }
        }
        refresh();
        sendAllDataToRemote();
    }
}
