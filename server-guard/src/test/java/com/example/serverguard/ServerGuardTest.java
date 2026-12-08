package com.example.serverguard;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.junit.jupiter.api.*;

class ServerGuardTest {
    private static Server server;
    private ServerGuard guard;
    private YamlConfiguration config;
    @BeforeAll @SuppressWarnings({"rawtypes", "unchecked"}) static void serverRegistries() {
        server = mock(Server.class);
        when(server.getLogger()).thenReturn(java.util.logging.Logger.getLogger("ServerGuardTest"));
        when(server.getRegistry(any())).thenAnswer(invocation -> mock(Registry.class));
        when(server.getScheduler()).thenReturn(mock(org.bukkit.scheduler.BukkitScheduler.class));
        Bukkit.setServer(server);
    }
    @BeforeEach void setup() {
        guard = mock(ServerGuard.class, CALLS_REAL_METHODS);
        config = new YamlConfiguration();
        doReturn(config).when(guard).getConfig();
    }
    private Player player(boolean op) {
        Player player = mock(Player.class); when(player.isOp()).thenReturn(op); return player;
    }
    private Inventory inventory(InventoryType type) {
        Inventory inventory = mock(Inventory.class); when(inventory.getType()).thenReturn(type); return inventory;
    }
    @Test void operatorCanOpenContainersWhileNonOperatorsCannot() {
        Inventory chest = inventory(InventoryType.CHEST);
        InventoryOpenEvent event = mock(InventoryOpenEvent.class);
        when(event.getInventory()).thenReturn(chest);
        doReturn(player(false)).when(event).getPlayer();
        guard.onOpen(event); verify(event).setCancelled(true);
        doReturn(player(true)).when(event).getPlayer(); clearInvocations(event);
        guard.onOpen(event); verify(event, never()).setCancelled(true);
    }
    @Test void beaconIsRestrictedIndependentlyOfGeneralContainers() {
        config.set("protections.containers", false);
        Inventory beacon = inventory(InventoryType.BEACON);
        InventoryOpenEvent event = mock(InventoryOpenEvent.class);
        when(event.getInventory()).thenReturn(beacon); doReturn(player(false)).when(event).getPlayer();
        guard.onOpen(event); verify(event).setCancelled(true);
        config.set("protections.restricted-blocks", false); clearInvocations(event);
        guard.onOpen(event); verify(event, never()).setCancelled(true);
    }
    @Test void ordinaryBlockInteractionIsAllowedAndOperatorsBypassAnchorAccess() {
        PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        Block block = mock(Block.class); when(block.getType()).thenReturn(Material.STONE);
        when(event.getClickedBlock()).thenReturn(block); doReturn(player(false)).when(event).getPlayer();
        guard.onInteract(event); verify(event, never()).setCancelled(true);
        when(block.getType()).thenReturn(Material.RESPAWN_ANCHOR);
        guard.onInteract(event); verify(event).setCancelled(true);
        doReturn(player(true)).when(event).getPlayer(); clearInvocations(event);
        guard.onInteract(event); verify(event, never()).setCancelled(true);
    }
    @Test void redstoneIsGlobalIncludingOperatorInteractionsAndAutomation() {
        PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        Block block = mock(Block.class); when(block.getType()).thenReturn(Material.LEVER);
        when(event.getClickedBlock()).thenReturn(block); doReturn(player(true)).when(event).getPlayer();
        guard.onInteract(event); verify(event).setCancelled(true);
        BlockRedstoneEvent power = mock(BlockRedstoneEvent.class);
        guard.onRedstone(power); verify(power).setNewCurrent(0);
        BlockPistonExtendEvent piston = mock(BlockPistonExtendEvent.class);
        guard.onPistonExtend(piston); verify(piston).setCancelled(true);
        BlockDispenseEvent dispenser = mock(BlockDispenseEvent.class);
        guard.onDispense(dispenser); verify(dispenser).setCancelled(true);
        InventoryMoveItemEvent transfer = mock(InventoryMoveItemEvent.class);
        guard.onInventoryMove(transfer); verify(transfer).setCancelled(true);
        config.set("protections.redstone", false); clearInvocations(power, piston);
        guard.onRedstone(power); guard.onPistonExtend(piston);
        verify(power, never()).setNewCurrent(anyInt()); verify(piston, never()).setCancelled(true);
    }
    @Test void entityDamageAndDropsRespectOperatorBypass() {
        EntityDamageByEntityEvent damage = mock(EntityDamageByEntityEvent.class);
        doReturn(player(true)).when(damage).getDamager();
        guard.onDamage(damage); verify(damage, never()).setCancelled(true);
        doReturn(player(false)).when(damage).getDamager(); when(damage.getEntity()).thenReturn(mock(ArmorStand.class));
        guard.onDamage(damage); verify(damage).setCancelled(true);
        PlayerDropItemEvent drop = mock(PlayerDropItemEvent.class); doReturn(player(true)).when(drop).getPlayer();
        guard.onDrop(drop); verify(drop, never()).setCancelled(true);
    }
    @Test void explosionSourcesAreRemovedAndBlockBuildingLockDoesNotExist() {
        ExplosionPrimeEvent prime = mock(ExplosionPrimeEvent.class); Entity entity = mock(Entity.class);
        when(prime.getEntity()).thenReturn(entity);
        guard.onPrime(prime); verify(prime).setCancelled(true); verify(entity).remove();
        assertThrows(NoSuchMethodException.class, () -> ServerGuard.class.getMethod("onBreak", BlockBreakEvent.class));
        assertThrows(NoSuchMethodException.class, () -> ServerGuard.class.getMethod("onPlayerCommand", PlayerCommandPreprocessEvent.class));
    }
    @Test void explosiveAndRedstoneListsCoverMultipleDimensionsAndCircuitTypes() {
        for (Material type : new Material[]{Material.TNT, Material.TNT_MINECART, Material.END_CRYSTAL,
                Material.RESPAWN_ANCHOR, Material.RED_BED, Material.FIREWORK_ROCKET, Material.FIREWORK_STAR})
            assertTrue(GuardRules.explosiveItem(type), type.name());
        for (Material type : new Material[]{Material.REDSTONE_WIRE, Material.COMPARATOR, Material.OBSERVER,
                Material.PISTON, Material.HOPPER, Material.CRAFTER, Material.STONE_BUTTON, Material.OAK_PRESSURE_PLATE})
            assertTrue(GuardRules.redstone(type), type.name());
        assertFalse(GuardRules.redstone(Material.STONE));
        assertFalse(guard.forbidden(Material.LAVA_BUCKET));
        assertFalse(guard.forbidden(Material.FLINT_AND_STEEL));
        assertTrue(GuardRules.explosiveEntity(EntityType.CREEPER));
        assertTrue(GuardRules.explosiveEntity(EntityType.FIREWORK_ROCKET));
    }
    @Test void inventorySanitizerDeletesOnlyProhibitedItemsAndSkipsOperators() {
        Inventory inventory = inventory(InventoryType.CHEST); when(inventory.getSize()).thenReturn(2);
        ItemStack tnt = mock(ItemStack.class); when(tnt.getType()).thenReturn(Material.TNT);
        ItemStack stone = mock(ItemStack.class); when(stone.getType()).thenReturn(Material.STONE);
        when(inventory.getItem(0)).thenReturn(tnt); when(inventory.getItem(1)).thenReturn(stone);
        WorldCleanup cleanup = new WorldCleanup(guard);
        cleanup.sanitize(inventory);
        verify(inventory).setItem(0, null); verify(inventory, never()).setItem(eq(1), any());
        Player operator = player(true); cleanup.sanitize(operator);
        verify(operator, never()).getInventory(); verify(operator, never()).getEnderChest();
    }
    @Test void bundlesCannotHideExplosivesFromInventoryCleanup() {
        Inventory inventory = inventory(InventoryType.CHEST); when(inventory.getSize()).thenReturn(1);
        ItemStack bundle = mock(ItemStack.class); when(bundle.getType()).thenReturn(Material.BUNDLE);
        when(bundle.hasItemMeta()).thenReturn(true);
        org.bukkit.inventory.meta.BundleMeta meta = mock(org.bukkit.inventory.meta.BundleMeta.class);
        when(bundle.getItemMeta()).thenReturn(meta);
        ItemStack tnt = mock(ItemStack.class); when(tnt.getType()).thenReturn(Material.TNT);
        ItemStack stone = mock(ItemStack.class); when(stone.getType()).thenReturn(Material.STONE);
        when(meta.getItems()).thenReturn(java.util.List.of(tnt, stone));
        ItemStack copy = mock(ItemStack.class); when(bundle.clone()).thenReturn(copy);
        when(inventory.getItem(0)).thenReturn(bundle);
        new WorldCleanup(guard).sanitize(inventory);
        verify(meta).setItems(java.util.List.of(stone));
        verify(inventory).setItem(0, copy);
    }
    @Test void cleanupIsBoundedAndDoesNotForceLoadChunks() {
        World world = mock(World.class); java.util.UUID id = java.util.UUID.randomUUID();
        when(world.getUID()).thenReturn(id); when(server.getWorld(id)).thenReturn(world);
        when(world.isChunkLoaded(0, 0)).thenReturn(true); when(world.getMinHeight()).thenReturn(0); when(world.getMaxHeight()).thenReturn(2);
        Block stone = mock(Block.class); when(stone.getType()).thenReturn(Material.STONE);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenReturn(stone);
        Chunk chunk = mock(Chunk.class); when(chunk.getWorld()).thenReturn(world);
        config.set("cleanup.blocks-per-tick", 256);
        WorldCleanup cleanup = new WorldCleanup(guard); cleanup.enqueue(chunk); cleanup.enqueue(chunk); cleanup.tick();
        verify(world, times(256)).getBlockAt(anyInt(), anyInt(), anyInt());
        when(world.isChunkLoaded(0, 0)).thenReturn(false); clearInvocations(world); cleanup.tick();
        verify(world, never()).getBlockAt(anyInt(), anyInt(), anyInt());
        verify(world, never()).getChunkAt(anyInt(), anyInt());
    }
    @Test void prohibitedPlacedBlocksAreDeletedWithoutDrops() {
        Block tnt = mock(Block.class); when(tnt.getType()).thenReturn(Material.TNT);
        new WorldCleanup(guard).cleanBlock(tnt);
        verify(tnt).setType(Material.AIR, false); verify(tnt, never()).breakNaturally();
    }
}
