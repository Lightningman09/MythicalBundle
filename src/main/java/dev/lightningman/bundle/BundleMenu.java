package dev.lightningman.bundle;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The bundle's items are moved into this menu while it's open, and written back
 * when it closes. The bundle is empty while open, so nothing can be duplicated
 * if it somehow leaves the inventory.
 */
public final class BundleMenu implements InventoryHolder {

    /** Bundles whose items are in a menu right now. Opening one again would show it empty. */
    private static final Set<String> OPEN = new HashSet<>();

    private final MythicalBundle plugin;
    private final String bundleId;
    private final Inventory inventory;
    private boolean saved;

    private BundleMenu(MythicalBundle plugin, String bundleId) {
        this.plugin = plugin;
        this.bundleId = bundleId;
        this.inventory = Bukkit.createInventory(this, plugin.rows() * 9, plugin.title());
    }

    public static void open(MythicalBundle plugin, Player player, int slot) {
        PlayerInventory inv = player.getInventory();
        ItemStack bundle = inv.getItem(slot);
        String id = Bundles.bundleId(bundle);
        if (id == null || OPEN.contains(id)) return;
        // A right-click on a block can also fire a right-click in the air; don't open twice.
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof BundleMenu) return;

        OPEN.add(id);
        BundleMenu menu = new BundleMenu(plugin, id);
        List<ItemStack> items = Bundles.nonEmpty(Bundles.contents(bundle));
        ItemStack[] slots = new ItemStack[menu.inventory.getSize()];
        for (int i = 0; i < items.size(); i++) {
            if (i < slots.length) {
                slots[i] = items.get(i);
            } else {
                inv.addItem(items.get(i)).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
            }
        }
        menu.inventory.setContents(slots);

        ItemStack emptied = bundle.clone();
        plugin.write(emptied, new ItemStack[0]);
        inv.setItem(slot, emptied);
        player.updateInventory();
        player.openInventory(menu.inventory);
    }

    public String bundleId() {
        return bundleId;
    }

    public boolean isOpenBundle(ItemStack item) {
        return bundleId.equals(Bundles.bundleId(item));
    }

    /** True if the menu already holds an item with this id. */
    public boolean contains(String id) {
        for (ItemStack item : inventory.getContents()) {
            if (id.equals(Bundles.itemId(item))) return true;
        }
        return false;
    }

    /** Writes the menu back into the bundle. Items are given back if the bundle is gone. */
    public void save(Player player) {
        if (saved) return;
        saved = true;
        OPEN.remove(bundleId);
        ItemStack[] items = copy(inventory.getContents());
        inventory.clear();

        PlayerInventory inv = player.getInventory();
        for (int slot = 0; slot < inv.getSize(); slot++) {
            ItemStack item = inv.getItem(slot);
            if (isOpenBundle(item)) {
                ItemStack updated = item.clone();
                plugin.write(updated, items);
                inv.setItem(slot, updated);
                player.updateInventory();
                return;
            }
        }
        for (ItemStack item : Bundles.nonEmpty(items)) {
            inv.addItem(item).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        }
    }

    /** Empties the menu and returns what was in it. */
    public List<ItemStack> takeAll() {
        saved = true;
        OPEN.remove(bundleId);
        List<ItemStack> items = Bundles.nonEmpty(copy(inventory.getContents()));
        inventory.clear();
        return items;
    }

    /** Writes the menu into a bundle that's no longer in the inventory, such as a death drop. */
    public boolean saveInto(List<ItemStack> drops) {
        if (saved) return false;
        for (ItemStack item : drops) {
            if (isOpenBundle(item)) {
                saved = true;
                OPEN.remove(bundleId);
                plugin.write(item, inventory.getContents());
                inventory.clear();
                return true;
            }
        }
        return false;
    }

    private static ItemStack[] copy(ItemStack[] items) {
        ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) copy[i] = items[i] == null ? null : items[i].clone();
        return copy;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
