package com.example.serverguard;

import java.util.Arrays;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.hanging.*;
import org.bukkit.event.vehicle.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class ServerGuard extends JavaPlugin implements Listener {
    private static final int[] MENU_SLOTS = {11, 13, 15, 20, 22, 24, 29, 31, 33, 40};
    enum Protection {
        EXPLOSIONS("explosions", Material.TNT, "Delete explosive items and entities", "Deletes TNT, fireworks, beds, crystals, anchors and explosive mobs."),
        SHULKERS("shulker-boxes", Material.SHULKER_BOX, "Delete shulker boxes", "Removes shulker items and placed boxes."),
        MOBS("mob-griefing", Material.ENDERMAN_SPAWN_EGG, "Stop mob griefing", "Stops non-operator entities changing blocks."),
        CREATIVE("creative-inventory", Material.CHEST, "Block creative inventory / hotbar loads", "Rejects creative inventory changes for non-operators."),
        ENTITIES("entity-protection", Material.ARMOR_STAND, "Protect entities", "Stops non-operators damaging or changing entities."),
        CONTAINERS("containers", Material.BARREL, "Protect containers", "Stops non-operators opening containers and automation transfers."),
        SPAWNING("entity-spawning", Material.ZOMBIE_SPAWN_EGG, "Block entity spawning", "Stops non-operator mobs, vehicles and projectiles."),
        ITEMS("item-transfers", Material.HOPPER, "Block item drops and pickups", "Stops non-operator drops and pickups."),
        REDSTONE("redstone", Material.REDSTONE, "Disable all redstone", "Global shutdown, including operator-built machinery."),
        ACCESS("restricted-blocks", Material.BEACON, "Restrict anchors and beacons", "Stops non-operators accessing beacons or anchors.");
        final String key;
        final Material icon;
        final String title;
        final String detail;
        Protection(String key, Material icon, String title, String detail) {
            this.key = key; this.icon = icon; this.title = title; this.detail = detail;
        }
    }
    private static final class Menu implements InventoryHolder {
        private final Inventory inventory = Bukkit.createInventory(this, 54, "ServerGuard protections");
        @Override public Inventory getInventory() { return inventory; }
    }
    private WorldCleanup cleanup;
    @Override public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        for (String key : List.of("tnt", "rockets", "block-changes", "fire", "liquids", "block-interactions", "pistons", "player-commands"))
            getConfig().set("protections." + key, null);
        getConfig().set("allowed-player-commands", null);
        saveConfig();
        cleanup = new WorldCleanup(this);
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getWorlds().forEach(world -> Arrays.stream(world.getLoadedChunks()).forEach(cleanup::enqueue));
        Bukkit.getScheduler().runTaskTimer(this, cleanup::tick, 1L, 1L);
        Bukkit.getScheduler().runTaskTimer(this, cleanup::sweep, 1L, 20L);
    }
    @Override public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers())
            if (isMenu(player.getOpenInventory().getTopInventory())) player.closeInventory();
    }
    boolean enabled(Protection protection) { return getConfig().getBoolean("protections." + protection.key, true); }
    static boolean operator(org.bukkit.entity.Entity entity) { return entity instanceof Player player && player.isOp(); }
    private boolean operatorActor(org.bukkit.entity.Entity entity) {
        if (operator(entity)) return true;
        if (entity instanceof Projectile projectile) return projectile.getShooter() instanceof Player p && p.isOp();
        if (entity instanceof TNTPrimed tnt) return operator(tnt.getSource());
        return false;
    }
    static boolean isMenu(Inventory inventory) { return inventory.getHolder() instanceof Menu; }
    boolean forbidden(Material type) {
        return (enabled(Protection.EXPLOSIONS) && GuardRules.explosiveItem(type))
            || (enabled(Protection.REDSTONE) && GuardRules.redstone(type))
            || (enabled(Protection.SHULKERS) && type.name().endsWith("SHULKER_BOX"));
    }
    private void render(Inventory inventory) {
        for (Protection protection : Protection.values()) {
            ItemStack item = new ItemStack(enabled(protection) ? protection.icon : Material.RED_STAINED_GLASS_PANE);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName((enabled(protection) ? "§a" : "§c") + protection.title);
            meta.setLore(List.of("§7" + protection.detail,
                enabled(protection) ? "§aProtection ON" : "§cProtection OFF", "§eClick to toggle"));
            item.setItemMeta(meta);
            inventory.setItem(MENU_SLOTS[protection.ordinal()], item);
        }
    }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.isOp() && !sender.hasPermission("serverguard.admin")) sender.sendMessage("You do not have permission to manage protections.");
        else if (sender instanceof Player player) {
            Menu menu = new Menu(); render(menu.getInventory()); player.openInventory(menu.getInventory());
        } else sender.sendMessage("Run this command in-game to open the chest menu.");
        return true;
    }
    private boolean blockedInventory(Inventory inventory) {
        if (isMenu(inventory)) return false;
        InventoryType type = inventory.getType();
        return (enabled(Protection.CONTAINERS) && type != InventoryType.CRAFTING && type != InventoryType.CREATIVE)
            || (enabled(Protection.SHULKERS) && type == InventoryType.SHULKER_BOX)
            || (enabled(Protection.ACCESS) && type == InventoryType.BEACON);
    }
    private void deferSanitize(Player player) {
        Bukkit.getScheduler().runTask(this, () -> { if (player.isOnline()) cleanup.sanitize(player); });
    }
    @EventHandler public void onMenuClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!isMenu(top)) {
            if (!event.getWhoClicked().isOp() && blockedInventory(top)) event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player && !player.isOp()) deferSanitize(player);
            return;
        }
        event.setCancelled(true); // Operators cannot take or overwrite menu buttons either.
        if (!event.getWhoClicked().isOp() && !event.getWhoClicked().hasPermission("serverguard.admin")) return;
        if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) return;
        int index = Arrays.binarySearch(MENU_SLOTS, event.getRawSlot());
        if (index < 0) return;
        Protection protection = Protection.values()[index];
        getConfig().set("protections." + protection.key, !enabled(protection)); saveConfig();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Inventory inventory = player.getOpenInventory().getTopInventory();
            if (isMenu(inventory)) render(inventory);
        }
        if (enabled(protection)) Bukkit.getWorlds().forEach(world -> Arrays.stream(world.getLoadedChunks()).forEach(cleanup::enqueue));
    }
    @EventHandler public void onMenuDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (isMenu(top) || (!event.getWhoClicked().isOp() && blockedInventory(top))) event.setCancelled(true);
        if (!isMenu(top) && event.getWhoClicked() instanceof Player p && !p.isOp()) deferSanitize(p);
    }
    @EventHandler public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        // Redstone is global, even for operators.
        if (block != null && enabled(Protection.REDSTONE) && GuardRules.redstone(block.getType())) { event.setCancelled(true); return; }
        if (event.getPlayer().isOp()) return;
        ItemStack item = event.getItem();
        if (item != null && enabled(Protection.SPAWNING) && item.getType().name().endsWith("_SPAWN_EGG")) event.setCancelled(true);
        if (item != null && forbidden(item.getType())) {
            event.getPlayer().getInventory().setItem(event.getHand(), new ItemStack(Material.AIR));
            event.setCancelled(true);
        }
        if (block != null && enabled(Protection.ACCESS)
            && (block.getType() == Material.BEACON || block.getType() == Material.RESPAWN_ANCHOR)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPlace(BlockPlaceEvent event) {
        if (enabled(Protection.REDSTONE) && GuardRules.redstone(event.getBlockPlaced().getType())) {
            event.getBlockPlaced().setType(Material.AIR, false);
            if (!event.getPlayer().isOp()) event.getPlayer().getInventory().setItem(event.getHand(), new ItemStack(Material.AIR));
        } else if (!event.getPlayer().isOp() && forbidden(event.getBlockPlaced().getType())) {
            event.getBlockPlaced().setType(Material.AIR, false);
            event.getPlayer().getInventory().setItem(event.getHand(), new ItemStack(Material.AIR));
        } else if (forbidden(event.getBlockPlaced().getType())) cleanup.enqueue(event.getBlockPlaced().getChunk());
    }
    // No general block-break handler: players may build and break normally.
    @EventHandler(ignoreCancelled = true) public void onEntityExplosion(EntityExplodeEvent event) {
        if (enabled(Protection.EXPLOSIONS)) { event.setCancelled(true); event.getEntity().remove(); }
    }
    @EventHandler(ignoreCancelled = true) public void onBlockExplosion(BlockExplodeEvent event) {
        if (enabled(Protection.EXPLOSIONS)) { event.setCancelled(true); cleanup.cleanBlock(event.getBlock()); }
    }
    @EventHandler(ignoreCancelled = true) public void onFirework(FireworkExplodeEvent event) {
        if (enabled(Protection.EXPLOSIONS)) { event.setCancelled(true); event.getEntity().remove(); }
    }
    @EventHandler(ignoreCancelled = true) public void onPrime(ExplosionPrimeEvent event) {
        if (enabled(Protection.EXPLOSIONS)) { event.setCancelled(true); event.getEntity().remove(); }
    }
    @EventHandler(ignoreCancelled = true) public void onTntPrime(TNTPrimeEvent event) {
        if (enabled(Protection.EXPLOSIONS)) { event.setCancelled(true); event.getBlock().setType(Material.AIR, false); }
    }
    @EventHandler(ignoreCancelled = true) public void onDamage(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent byEntity && operatorActor(byEntity.getDamager())) return;
        if (operator(event.getEntity())) return;
        if (enabled(Protection.ENTITIES) || (enabled(Protection.EXPLOSIONS)
            && (event.getCause() == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION || event.getCause() == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION))) event.setCancelled(true);
    }
    private boolean deleteSpawn(Entity entity) {
        return enabled(Protection.EXPLOSIONS) && GuardRules.explosiveEntity(entity.getType());
    }
    @EventHandler(ignoreCancelled = true) public void onSpawn(EntitySpawnEvent event) {
        if (deleteSpawn(event.getEntity())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (deleteSpawn(event.getEntity())) { event.setCancelled(true); return; }
        // Player spawn eggs are handled at interaction, with reliable actor attribution.
        // Natural spawning and console/operator summons otherwise follow server settings.
    }
    @EventHandler(ignoreCancelled = true) public void onEntityPlace(EntityPlaceEvent event) {
        if (!operator(event.getPlayer()) && enabled(Protection.SPAWNING)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onHangingPlace(HangingPlaceEvent event) {
        if (!operator(event.getPlayer()) && enabled(Protection.SPAWNING)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (deleteSpawn(event.getEntity()) || (!operatorActor(event.getEntity()) && enabled(Protection.SPAWNING))) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onVehicleCreate(VehicleCreateEvent event) {
        if (deleteSpawn(event.getVehicle())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onHangingBreak(HangingBreakEvent event) {
        if (event instanceof HangingBreakByEntityEvent byEntity && operatorActor(byEntity.getRemover())) return;
        if (enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onVehicleDamage(VehicleDamageEvent event) {
        if (!operatorActor(event.getAttacker()) && enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onVehicleDestroy(VehicleDestroyEvent event) {
        if (!operatorActor(event.getAttacker()) && enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (!event.getPlayer().isOp() && enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onEntityInteract(PlayerInteractEntityEvent event) {
        if (!event.getPlayer().isOp() && (enabled(Protection.ENTITIES) || enabled(Protection.SPAWNING))) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onEntityInteractAt(PlayerInteractAtEntityEvent event) {
        if (!event.getPlayer().isOp() && (enabled(Protection.ENTITIES) || enabled(Protection.SPAWNING))) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onBucketEntity(PlayerBucketEntityEvent event) {
        if (!event.getPlayer().isOp() && enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onEntityChange(EntityChangeBlockEvent event) {
        if (!operator(event.getEntity()) && enabled(Protection.MOBS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onCreative(InventoryCreativeEvent event) {
        if (!event.getWhoClicked().isOp() && enabled(Protection.CREATIVE)) event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player p && !p.isOp()) deferSanitize(p);
    }
    @EventHandler(ignoreCancelled = true) public void onOpen(InventoryOpenEvent event) {
        if (!event.getPlayer().isOp() && blockedInventory(event.getInventory())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onDispense(BlockDispenseEvent event) {
        if (enabled(Protection.REDSTONE)) { event.setCancelled(true); return; }
        if (enabled(Protection.SPAWNING) && event.getItem().getType().name().endsWith("_SPAWN_EGG")) {
            event.setCancelled(true); return;
        }
        if (forbidden(event.getItem().getType())) {
            event.setCancelled(true);
            if (event.getBlock().getState() instanceof org.bukkit.block.Container container) cleanup.sanitize(container.getInventory());
        }
    }
    @EventHandler public void onRedstone(BlockRedstoneEvent event) {
        if (enabled(Protection.REDSTONE)) event.setNewCurrent(0);
    }
    @EventHandler(ignoreCancelled = true) public void onPistonExtend(BlockPistonExtendEvent event) {
        if (enabled(Protection.REDSTONE)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPistonRetract(BlockPistonRetractEvent event) {
        if (enabled(Protection.REDSTONE)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onCrafter(CrafterCraftEvent event) {
        if (enabled(Protection.REDSTONE)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onInventoryMove(InventoryMoveItemEvent event) {
        if (enabled(Protection.REDSTONE) || blockedInventory(event.getSource()) || blockedInventory(event.getDestination())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onInventoryPickup(InventoryPickupItemEvent event) {
        if (enabled(Protection.REDSTONE) || blockedInventory(event.getInventory())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onDrop(PlayerDropItemEvent event) {
        if (!event.getPlayer().isOp() && forbidden(event.getItemDrop().getItemStack().getType())) event.getItemDrop().remove();
        else if (!event.getPlayer().isOp() && enabled(Protection.ITEMS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPickup(EntityPickupItemEvent event) {
        if (operator(event.getEntity())) return;
        if (forbidden(event.getItem().getItemStack().getType())) { event.setCancelled(true); event.getItem().remove(); }
        else if (event.getEntity() instanceof Player && enabled(Protection.ITEMS)) event.setCancelled(true);
    }
    @EventHandler public void onJoin(PlayerJoinEvent event) { cleanup.sanitize(event.getPlayer()); }
    @EventHandler public void onChunkLoad(ChunkLoadEvent event) { cleanup.enqueue(event.getChunk()); }
}
