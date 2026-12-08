package com.example.serverguard;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.InventoryHolder;

/** Main-thread, bounded cleanup. Never loads chunks to perform a scan. */
final class WorldCleanup {
    private record Key(UUID world, int x, int z) {}
    private static final class Scan {
        final Key key;
        int offset;
        Scan(Key key) { this.key = key; }
    }
    private final ServerGuard plugin;
    private final Queue<Scan> pending = new ArrayDeque<>();
    private final Set<Key> queued = new HashSet<>();
    private int sweeps;
    WorldCleanup(ServerGuard plugin) { this.plugin = plugin; }
    void enqueue(Chunk chunk) {
        Key key = new Key(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
        if (queued.add(key)) pending.add(new Scan(key));
    }
    void tick() {
        int budget = Math.max(256, Math.min(65536, plugin.getConfig().getInt("cleanup.blocks-per-tick", 8192)));
        while (budget > 0 && !pending.isEmpty()) {
            Scan scan = pending.peek();
            World world = Bukkit.getWorld(scan.key.world());
            if (world == null || !world.isChunkLoaded(scan.key.x(), scan.key.z())) {
                pending.remove(); queued.remove(scan.key); continue;
            }
            int total = (world.getMaxHeight() - world.getMinHeight()) * 256;
            while (budget-- > 0 && scan.offset < total) {
                int index = scan.offset++;
                Block block = world.getBlockAt(scan.key.x() * 16 + (index & 15),
                    world.getMinHeight() + (index >> 8), scan.key.z() * 16 + ((index >> 4) & 15));
                cleanBlock(block);
            }
            if (scan.offset >= total) { pending.remove(); queued.remove(scan.key); }
        }
    }
    void cleanBlock(Block block) {
        if (plugin.forbidden(block.getType())) {
            // Clear containers before removal. Do not drop their contents.
            if (block.getState() instanceof Container container) container.getInventory().clear();
            block.setType(Material.AIR, false);
            return;
        }
        if (containerMaterial(block.getType()) && block.getState() instanceof Container container) sanitize(container.getInventory());
    }
    private boolean containerMaterial(Material type) {
        String name = type.name();
        return name.endsWith("SHULKER_BOX") || name.endsWith("CHEST") || name.endsWith("FURNACE")
            || type == Material.BEACON || type == Material.BARREL || type == Material.HOPPER || type == Material.DROPPER
            || type == Material.DISPENSER || type == Material.BREWING_STAND || type == Material.CRAFTER;
    }
    void sanitize(Inventory inventory) {
        if (ServerGuard.isMenu(inventory)) return;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            ItemStack cleaned = sanitizeItem(item, 0);
            if (cleaned != item) inventory.setItem(slot, cleaned);
        }
    }
    private ItemStack sanitizeItem(ItemStack item, int depth) {
        if (item == null || item.getType().isAir()) return item;
        if (plugin.forbidden(item.getType())) return null;
        if (!item.hasItemMeta()) return item;
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta instanceof org.bukkit.inventory.meta.BundleMeta bundle) {
            if (depth >= 16) return null;
            java.util.List<ItemStack> contents = new java.util.ArrayList<>();
            for (ItemStack nested : bundle.getItems()) {
                ItemStack cleaned = sanitizeItem(nested, depth + 1);
                if (cleaned != null) contents.add(cleaned);
            }
            ItemStack copy = item.clone(); bundle.setItems(contents); copy.setItemMeta(bundle); return copy;
        }
        if (meta instanceof org.bukkit.inventory.meta.BlockStateMeta blockMeta
                && blockMeta.getBlockState() instanceof Container container) {
            if (depth >= 16) return null;
            Inventory nestedInventory = container.getInventory();
            for (int slot = 0; slot < nestedInventory.getSize(); slot++)
                nestedInventory.setItem(slot, sanitizeItem(nestedInventory.getItem(slot), depth + 1));
            blockMeta.setBlockState(container);
            ItemStack copy = item.clone(); copy.setItemMeta(blockMeta); return copy;
        }
        return item;
    }
    void sanitize(Player player) {
        if (player.isOp()) return;
        sanitize(player.getInventory());
        sanitize(player.getEnderChest());
        ItemStack cursor = player.getItemOnCursor();
        ItemStack cleanedCursor = sanitizeItem(cursor, 0);
        if (cleanedCursor != cursor) player.setItemOnCursor(cleanedCursor == null ? new ItemStack(Material.AIR) : cleanedCursor);
        Inventory top = player.getOpenInventory().getTopInventory();
        if (!ServerGuard.isMenu(top)) sanitize(top);
    }
    void sweep() {
        // Catch command/plugin placements in already-scanned chunks, without forcing chunk loads.
        if (++sweeps % 30 == 0) Bukkit.getWorlds().forEach(world -> {
            for (Chunk chunk : world.getLoadedChunks()) enqueue(chunk);
        });
        for (Player player : Bukkit.getOnlinePlayers()) sanitize(player);
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Player) continue;
                if (plugin.enabled(ServerGuard.Protection.EXPLOSIONS) && GuardRules.explosiveEntity(entity.getType())) entity.remove();
                else if (entity instanceof Item item) {
                    ItemStack stack = item.getItemStack();
                    ItemStack cleaned = sanitizeItem(stack, 0);
                    if (cleaned == null) item.remove();
                    else if (cleaned != stack) item.setItemStack(cleaned);
                }
                else if (entity instanceof InventoryHolder holder) sanitize(holder.getInventory());
            }
        }
    }
}
