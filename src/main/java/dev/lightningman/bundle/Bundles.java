package dev.lightningman.bundle;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class Bundles {

    public static final NamespacedKey BUNDLE = new NamespacedKey("mythicalbundle", "bundle");
    public static final NamespacedKey CONTENTS = new NamespacedKey("mythicalbundle", "contents");
    public static final NamespacedKey IDS = new NamespacedKey("mythicalbundle", "ids");

    private static final NamespacedKey CUSTOM_ID = new NamespacedKey("customitems", "id");
    private static final NamespacedKey NEXO_ID = new NamespacedKey("nexo", "id");

    private Bundles() {
    }

    public static @Nullable String itemId(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return null;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(CUSTOM_ID, PersistentDataType.STRING);
        return id != null ? id : pdc.get(NEXO_ID, PersistentDataType.STRING);
    }

    public static @Nullable String bundleId(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(BUNDLE, PersistentDataType.STRING);
    }

    public static boolean isBundle(@Nullable ItemStack item) {
        return bundleId(item) != null;
    }

    /** True if the player has the item, loose or inside a bundle. */
    public static boolean has(Player player, String id) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (id.equals(itemId(item))) return true;
            if (!isBundle(item)) continue;
            String ids = item.getItemMeta().getPersistentDataContainer().get(IDS, PersistentDataType.STRING);
            if (ids != null && List.of(ids.split(",")).contains(id)) return true;
        }
        return false;
    }

    public static ItemStack[] contents(ItemStack bundle) {
        byte[] bytes = bundle.getItemMeta().getPersistentDataContainer().get(CONTENTS, PersistentDataType.BYTE_ARRAY);
        if (bytes == null || bytes.length == 0) return new ItemStack[0];
        return ItemStack.deserializeItemsFromBytes(bytes);
    }

    static List<ItemStack> nonEmpty(ItemStack[] items) {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack item : items) {
            if (item != null && !item.isEmpty()) list.add(item);
        }
        return list;
    }
}
