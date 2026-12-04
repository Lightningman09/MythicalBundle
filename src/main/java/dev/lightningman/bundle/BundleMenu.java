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
 * While the menu is open the items live here and the bundle itself is empty,
 * so nothing can be duplicated if the bundle leaves the inventory.
 */
public final class BundleMenu implements InventoryHolder {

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
        // Right-clicking a block also fires a right-click in the air, so this can run twice.
        if (id == null || OPEN.contains(id)) return;
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof BundleMenu) return;

        OPEN.add(id);
        BundleMenu menu = new BundleMenu(plugin, id);
        List<ItemStack> items = Bundles.nonEmpty(Bundles.contents(bundle));
        for (int i = 0; i < items.size(); i++) {
            if (i < menu.inventory.getSize()) menu.inventory.setItem(i, items.get(i));
            else give(player, items.get(i));
        }

        ItemStack emptied = bundle.clone();
        plugin.write(emptied, new ItemStack[0]);
        inv.setItem(slot, emptied);
        player.updateInventory();
        player.openInventory(menu.inventory);
    }

    public boolean isOpenBundle(ItemStack item) {
        return bundleId.equals(Bundles.bundleId(item));
    }

    public boolean contains(String id) {
        for (ItemStack item : inventory.getContents()) {
            if (id.equals(Bundles.itemId(item))) return true;
        }
        return false;
    }

    /** Writes the menu back into the bundle, or gives the items back if the bundle is gone. */
    public void save(Player player) {
        if (saved) return;
        ItemStack[] items = takeContents();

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
        for (ItemStack item : Bundles.nonEmpty(items)) give(player, item);
    }

    /** On death: writes into the dropped bundle, or returns the items to drop loose. */
    public List<ItemStack> saveInto(List<ItemStack> drops) {
        if (saved) return List.of();
        ItemStack[] items = takeContents();
        for (ItemStack drop : drops) {
            if (isOpenBundle(drop)) {
                plugin.write(drop, items);
                return List.of();
            }
        }
        return Bundles.nonEmpty(items);
    }

    private ItemStack[] takeContents() {
        saved = true;
        OPEN.remove(bundleId);
        ItemStack[] items = inventory.getContents();
        for (int i = 0; i < items.length; i++) {
            if (items[i] != null) items[i] = items[i].clone();
        }
        inventory.clear();
        return items;
    }

    private static void give(Player player, ItemStack item) {
        player.getInventory().addItem(item).values()
                .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
