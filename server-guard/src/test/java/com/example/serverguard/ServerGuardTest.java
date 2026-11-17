package com.example.serverguard;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ServerGuardTest {
    private ServerGuard guard;
    private YamlConfiguration config;

    @BeforeAll @SuppressWarnings({"rawtypes", "unchecked"})
    static void serverRegistries() {
        org.bukkit.Server server = mock(org.bukkit.Server.class);
        when(server.getLogger()).thenReturn(java.util.logging.Logger.getLogger("ServerGuardTest"));
        when(server.getRegistry(any())).thenAnswer(invocation -> mock(org.bukkit.Registry.class));
        org.bukkit.Bukkit.setServer(server);
    }
    @BeforeEach void setup() {
        guard = mock(ServerGuard.class, CALLS_REAL_METHODS);
        config = new YamlConfiguration();
        doReturn(config).when(guard).getConfig();
    }
    @Test void entityProtectionCoversNonExplosionDamageAndEquipmentAndDecorations() {
        EntityDamageEvent damage = mock(EntityDamageEvent.class);
        when(damage.getCause()).thenReturn(EntityDamageEvent.DamageCause.ENTITY_ATTACK);
        guard.onDamage(damage);
        verify(damage).setCancelled(true);
        PlayerArmorStandManipulateEvent equipment = mock(PlayerArmorStandManipulateEvent.class);
        guard.onArmorStand(equipment);
        verify(equipment).setCancelled(true);
        HangingBreakEvent hanging = mock(HangingBreakEvent.class);
        guard.onHangingBreak(hanging);
        verify(hanging).setCancelled(true);

        config.set("protections.entity-protection", false);
        EntityDamageEvent permitted = mock(EntityDamageEvent.class);
        when(permitted.getCause()).thenReturn(EntityDamageEvent.DamageCause.ENTITY_ATTACK);
        guard.onDamage(permitted);
        verify(permitted, never()).setCancelled(true);
        EntityDamageEvent explosion = mock(EntityDamageEvent.class);
        when(explosion.getCause()).thenReturn(EntityDamageEvent.DamageCause.BLOCK_EXPLOSION);
        guard.onDamage(explosion);
        verify(explosion).setCancelled(true); // Independent explosion toggle still applies.
    }
    @Test void pistonAndSpawnAndDropTogglesAllowActionsWhenDisabled() {
        BlockPistonExtendEvent extend = mock(BlockPistonExtendEvent.class);
        BlockPistonRetractEvent retract = mock(BlockPistonRetractEvent.class);
        CreatureSpawnEvent spawn = mock(CreatureSpawnEvent.class);
        PlayerDropItemEvent drop = mock(PlayerDropItemEvent.class);
        guard.onPistonExtend(extend); guard.onPistonRetract(retract);
        guard.onCreatureSpawn(spawn); guard.onDrop(drop);
        verify(extend).setCancelled(true); verify(retract).setCancelled(true);
        verify(spawn).setCancelled(true); verify(drop).setCancelled(true);
        config.set("protections.pistons", false);
        config.set("protections.entity-spawning", false);
        config.set("protections.item-transfers", false);
        clearInvocations(extend, retract, spawn, drop);
        guard.onPistonExtend(extend); guard.onPistonRetract(retract);
        guard.onCreatureSpawn(spawn); guard.onDrop(drop);
        verify(extend, never()).setCancelled(true); verify(retract, never()).setCancelled(true);
        verify(spawn, never()).setCancelled(true); verify(drop, never()).setCancelled(true);
    }
    private Inventory inventory(InventoryType type) {
        Inventory inventory = mock(Inventory.class);
        when(inventory.getType()).thenReturn(type);
        return inventory;
    }
    @Test void containersIncludeExistingOpenWindowsAndHoppersButAllowPlayerCrafting() {
        Inventory chest = inventory(InventoryType.CHEST);
        InventoryOpenEvent open = mock(InventoryOpenEvent.class);
        when(open.getInventory()).thenReturn(chest);
        guard.onOpen(open);
        verify(open).setCancelled(true);
        InventoryMoveItemEvent move = mock(InventoryMoveItemEvent.class);
        when(move.getSource()).thenReturn(chest);
        Inventory hopper = inventory(InventoryType.HOPPER);
        when(move.getDestination()).thenReturn(hopper);
        guard.onInventoryMove(move);
        verify(move).setCancelled(true);
        InventoryClickEvent click = mock(InventoryClickEvent.class);
        InventoryView view = mock(InventoryView.class);
        when(click.getView()).thenReturn(view);
        when(view.getTopInventory()).thenReturn(chest);
        guard.onMenuClick(click);
        verify(click).setCancelled(true);
        Inventory crafting = inventory(InventoryType.CRAFTING);
        when(view.getTopInventory()).thenReturn(crafting);
        clearInvocations(click);
        guard.onMenuClick(click);
        verify(click, never()).setCancelled(true);
        config.set("protections.containers", false);
        clearInvocations(open, move);
        guard.onOpen(open); guard.onInventoryMove(move);
        verify(open, never()).setCancelled(true); verify(move, never()).setCancelled(true);
        Inventory shulker = inventory(InventoryType.SHULKER_BOX);
        when(open.getInventory()).thenReturn(shulker);
        guard.onOpen(open);
        verify(open).setCancelled(true); // Shulker toggle is independent.
    }
    @Test void physicalAndEmptyHandInteractionsAreBlocked() {
        PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        guard.onInteract(event);
        verify(event).setCancelled(true);
        config.set("protections.block-interactions", false);
        clearInvocations(event);
        guard.onInteract(event);
        verify(event, never()).setCancelled(true);
    }
    @Test void commandsRequireExactExplicitRootAndNamespaceAndPermitGui() {
        config.set("allowed-player-commands", List.of("serverguard", "sguard", "serverguard:serverguard"));
        for (String message : List.of("/fill ~ ~ ~ ~ ~ ~ air", "/minecraft:fill", "/execute run serverguard",
                "/serverguardevil", "/other:serverguard")) {
            PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(mock(Player.class), message, java.util.Set.of());
            guard.onPlayerCommand(event);
            assertTrue(event.isCancelled(), message);
        }
        for (String message : List.of("/serverguard", "/SGUARD", "/serverguard:serverguard", "/sguard ignored-argument", "/serverguard\tignored-argument")) {
            PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(mock(Player.class), message, java.util.Set.of());
            guard.onPlayerCommand(event);
            assertFalse(event.isCancelled(), message);
        }
        config.set("protections.player-commands", false);
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(mock(Player.class), "/fill", java.util.Set.of());
        guard.onPlayerCommand(event);
        assertFalse(event.isCancelled());
    }
}
