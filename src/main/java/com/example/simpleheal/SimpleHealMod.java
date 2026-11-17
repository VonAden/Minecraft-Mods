package com.example.simpleheal;

import java.util.List;
import java.util.Set;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

public class SimpleHealMod implements ModInitializer {
    @Override
    public void onInitialize() {
        com.example.simpleheal.guard.Guard.initialize();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("heal")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(context -> {
                    // Throws Minecraft's normal player-only error when run from the console.
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    player.setHealth(player.getMaxHealth());
                    player.getFoodData().setFoodLevel(20);
                    player.getFoodData().setSaturation(20.0F);
                    context.getSource().sendSuccess(
                        () -> Component.literal("Your health and hunger have been restored!"), false);
                    return 1;
                }));

            dispatcher.register(Commands.literal("tpall")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(context -> {
                    ServerPlayer destination = context.getSource().getPlayerOrException();
                    int teleported = 0;
                    // Include all dimensions and skip the player running the command.
                    for (ServerPlayer player : List.copyOf(context.getSource().getServer().getPlayerList().getPlayers())) {
                        if (player == destination) {
                            continue;
                        }
                        if (player.teleportTo(destination.level(),
                                destination.getX(), destination.getY(), destination.getZ(),
                                Set.of(), player.getYRot(), player.getXRot(), true)) {
                            teleported++;
                        }
                    }
                    final int count = teleported;
                    context.getSource().sendSuccess(
                        () -> Component.literal("Teleported " + count + " player(s) to you."), true);
                    return count;
                }));
        });
    }
}
