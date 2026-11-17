package com.example.serverguard;

import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Vehicle;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class ServerGuard extends JavaPlugin implements Listener {
    // Symmetric 5 / 6 / 5 layout across the three chest rows.
    private static final int[] MENU_SLOTS = {
        2, 3, 4, 5, 6,
        10, 11, 12, 14, 15, 16,
        20, 21, 22, 23, 24
    };
    private enum Protection {
        EXPLOSIONS("explosions", Material.CREEPER_HEAD, "Block all explosions", "Stops blast damage and block destruction."),
        TNT("tnt", Material.TNT, "Block TNT", "Stops TNT placement, use, and priming."),
        ROCKETS("rockets", Material.FIREWORK_ROCKET, "Block rockets", "Stops firework use and spawning; includes elytra boosts."),
        SHULKERS("shulker-boxes", Material.SHULKER_BOX, "Block shulker boxes", "Stops placement, opening, and dispenser placement."),
        BLOCKS("block-changes", Material.DIAMOND_PICKAXE, "Block building and breaking", "Stops player block placement and breaking."),
        FIRE("fire", Material.FLINT_AND_STEEL, "Block fire", "Stops ignition, spread, and burning."),
        LIQUIDS("liquids", Material.LAVA_BUCKET, "Block liquid changes", "Stops buckets, dispensers, and liquid flow."),
        MOBS("mob-griefing", Material.ENDERMAN_SPAWN_EGG, "Block mob griefing", "Stops entities changing blocks."),
        CREATIVE("creative-inventory", Material.CHEST, "Block creative inventory changes", "Stops creative item selection and saved hotbar loads."),
        ENTITIES("entity-protection", Material.ARMOR_STAND, "Protect entities", "Stops damage, removal, and equipment changes."),
        INTERACTIONS("block-interactions", Material.LEVER, "Block interactions", "Stops block/item use and farmland trampling."),
        CONTAINERS("containers", Material.BARREL, "Protect containers", "Stops container access and hopper transfers."),
        PISTONS("pistons", Material.PISTON, "Block pistons", "Stops piston extension and retraction."),
        SPAWNING("entity-spawning", Material.ZOMBIE_SPAWN_EGG, "Block entity spawning", "Stops mobs, decorations, vehicles, and projectiles."),
        ITEMS("item-transfers", Material.HOPPER, "Block item drops and pickups", "Stops players dropping or picking up items."),
        COMMANDS("player-commands", Material.COMMAND_BLOCK, "Restrict player commands", "Allows only command roots listed in config.");
        final String key;
        final Material icon;
        final String title;
        final String detail;
        Protection(String key, Material icon, String title, String detail) {
            this.key = key; this.icon = icon; this.title = title; this.detail = detail;
        }
    }

    private static final class Menu implements InventoryHolder {
        private final Inventory inventory = Bukkit.createInventory(this, 27, "ServerGuard protections");
        @Override public Inventory getInventory() { return inventory; }
    }

    @Override public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Menu) player.closeInventory();
        }
    }

    private boolean enabled(Protection protection) {
        return getConfig().getBoolean("protections." + protection.key, true);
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
        if (!sender.hasPermission("serverguard.admin")) {
            sender.sendMessage("You do not have permission to manage protections.");
        } else if (sender instanceof Player player) {
            Menu menu = new Menu();
            render(menu.getInventory());
            player.openInventory(menu.getInventory());
        } else sender.sendMessage("Run this command in-game to open the chest menu.");
        return true;
    }

    @EventHandler public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu)) {
            if (blockedInventory(event.getView().getTopInventory())) event.setCancelled(true);
            return;
        }
        event.setCancelled(true); // Includes shift clicks, number keys, double clicks and bottom inventory.
        if (!event.getWhoClicked().hasPermission("serverguard.admin")) return;
        if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) return;
        int index = java.util.Arrays.binarySearch(MENU_SLOTS, event.getRawSlot());
        if (index < 0 || index >= Protection.values().length) return;
        Protection protection = Protection.values()[index];
        getConfig().set("protections." + protection.key, !enabled(protection));
        saveConfig();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Inventory top = player.getOpenInventory().getTopInventory();
            if (top.getHolder() instanceof Menu) render(top);
        }
    }

    @EventHandler public void onMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu
            || blockedInventory(event.getView().getTopInventory())) event.setCancelled(true);
    }

    private boolean shulker(Material type) { return type.name().endsWith("SHULKER_BOX"); }
    private boolean blockedItem(Material type) {
        return (enabled(Protection.TNT) && (type == Material.TNT || type == Material.TNT_MINECART))
            || (enabled(Protection.ROCKETS) && type == Material.FIREWORK_ROCKET)
            || (enabled(Protection.SHULKERS) && shulker(type));
    }

    @EventHandler public void onInteract(PlayerInteractEvent event) {
        if (enabled(Protection.INTERACTIONS) || (event.getItem() != null && blockedItem(event.getItem().getType()))
            || (event.getClickedBlock() != null && enabled(Protection.SHULKERS)
                && shulker(event.getClickedBlock().getType()))) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPlace(BlockPlaceEvent event) {
        if (enabled(Protection.BLOCKS) || blockedItem(event.getBlockPlaced().getType())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onBreak(BlockBreakEvent event) {
        if (enabled(Protection.BLOCKS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onEntityExplosion(EntityExplodeEvent event) {
        if (enabled(Protection.EXPLOSIONS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onBlockExplosion(BlockExplodeEvent event) {
        if (enabled(Protection.EXPLOSIONS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPrime(ExplosionPrimeEvent event) {
        if (enabled(Protection.EXPLOSIONS) || (enabled(Protection.TNT)
            && (event.getEntityType() == EntityType.TNT || event.getEntityType() == EntityType.TNT_MINECART))) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onTntPrime(TNTPrimeEvent event) {
        if (enabled(Protection.TNT)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onDamage(EntityDamageEvent event) {
        if (enabled(Protection.ENTITIES) || (enabled(Protection.EXPLOSIONS) && (event.getCause() == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION
            || event.getCause() == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION))) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onSpawn(EntitySpawnEvent event) {
        if ((enabled(Protection.SPAWNING) && protectedSpawn(event.getEntity()))
            || (enabled(Protection.ROCKETS) && event.getEntityType() == EntityType.FIREWORK_ROCKET)
            || (enabled(Protection.TNT) && event.getEntityType() == EntityType.TNT)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onVehicleCreate(org.bukkit.event.vehicle.VehicleCreateEvent event) {
        if (enabled(Protection.SPAWNING) || (enabled(Protection.TNT) && event.getVehicle().getType() == EntityType.TNT_MINECART)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onRocketDamage(EntityDamageByEntityEvent event) {
        if (enabled(Protection.ROCKETS) && event.getDamager().getType() == EntityType.FIREWORK_ROCKET) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onDispense(BlockDispenseEvent event) {
        Material type = event.getItem().getType();
        if (blockedItem(type) || (enabled(Protection.LIQUIDS) && type.name().endsWith("BUCKET"))
            || (enabled(Protection.FIRE) && (type == Material.FLINT_AND_STEEL || type == Material.FIRE_CHARGE))) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onOpen(InventoryOpenEvent event) {
        if (blockedInventory(event.getInventory())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onIgnite(BlockIgniteEvent event) {
        if (enabled(Protection.FIRE)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onBurn(BlockBurnEvent event) {
        if (enabled(Protection.FIRE)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onSpread(BlockSpreadEvent event) {
        if (enabled(Protection.FIRE) && (event.getSource().getType() == Material.FIRE
            || event.getSource().getType() == Material.SOUL_FIRE)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onFlow(BlockFromToEvent event) {
        if (enabled(Protection.LIQUIDS) && event.getBlock().isLiquid()) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onBucketEmpty(org.bukkit.event.player.PlayerBucketEmptyEvent event) {
        if (enabled(Protection.LIQUIDS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onBucketFill(org.bukkit.event.player.PlayerBucketFillEvent event) {
        if (enabled(Protection.LIQUIDS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onEntityChange(EntityChangeBlockEvent event) {
        if (enabled(Protection.MOBS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onCreative(InventoryCreativeEvent event) {
        if (enabled(Protection.CREATIVE)) event.setCancelled(true);
    }

    private boolean blockedInventory(Inventory inventory) {
        if (inventory.getHolder() instanceof Menu) return false;
        return (enabled(Protection.CONTAINERS) && inventory.getType() != InventoryType.CRAFTING
            && inventory.getType() != InventoryType.CREATIVE)
            || (enabled(Protection.SHULKERS) && inventory.getType() == InventoryType.SHULKER_BOX);
    }

    private boolean protectedSpawn(org.bukkit.entity.Entity entity) {
        return entity instanceof LivingEntity || entity instanceof Hanging || entity instanceof Vehicle
            || entity instanceof EnderCrystal || entity instanceof Projectile;
    }

    @EventHandler(ignoreCancelled = true) public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (enabled(Protection.SPAWNING)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onEntityPlace(EntityPlaceEvent event) {
        if (enabled(Protection.SPAWNING)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onHangingPlace(org.bukkit.event.hanging.HangingPlaceEvent event) {
        if (enabled(Protection.SPAWNING)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (enabled(Protection.SPAWNING)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onHangingBreak(org.bukkit.event.hanging.HangingBreakEvent event) {
        if (enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onVehicleDamage(org.bukkit.event.vehicle.VehicleDamageEvent event) {
        if (enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onVehicleDestroy(org.bukkit.event.vehicle.VehicleDestroyEvent event) {
        if (enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onArmorStand(org.bukkit.event.player.PlayerArmorStandManipulateEvent event) {
        if (enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onEntityInteract(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        if (enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onEntityInteractAt(org.bukkit.event.player.PlayerInteractAtEntityEvent event) {
        if (enabled(Protection.ENTITIES)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onBucketEntity(org.bukkit.event.player.PlayerBucketEntityEvent event) {
        if (enabled(Protection.ENTITIES) || enabled(Protection.LIQUIDS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPistonExtend(BlockPistonExtendEvent event) {
        if (enabled(Protection.PISTONS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPistonRetract(BlockPistonRetractEvent event) {
        if (enabled(Protection.PISTONS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onInventoryMove(InventoryMoveItemEvent event) {
        if (blockedInventory(event.getSource()) || blockedInventory(event.getDestination())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onInventoryPickup(InventoryPickupItemEvent event) {
        if (blockedInventory(event.getInventory())) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onDrop(org.bukkit.event.player.PlayerDropItemEvent event) {
        if (enabled(Protection.ITEMS)) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPickup(EntityPickupItemEvent event) {
        if (enabled(Protection.ITEMS) && event.getEntity() instanceof Player) event.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void onPlayerCommand(org.bukkit.event.player.PlayerCommandPreprocessEvent event) {
        if (!enabled(Protection.COMMANDS)) return;
        String message = event.getMessage();
        String root = message.substring(message.startsWith("/") ? 1 : 0).strip()
            .split("\\s+", 2)[0].toLowerCase(java.util.Locale.ROOT);
        // Exact roots only: aliases and namespaces must each be explicitly allowed.
        boolean allowed = getConfig().getStringList("allowed-player-commands").stream()
            .anyMatch(entry -> root.equals(entry.toLowerCase(java.util.Locale.ROOT)));
        if (!allowed) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("Player commands are restricted by ServerGuard.");
        }
    }
}
