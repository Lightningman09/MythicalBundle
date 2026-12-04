package dev.lightningman.bundle;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Reading and writing bundle data. Other plugins don't need to depend on this:
 * a bundle stores the ids of the items inside as a comma separated string under
 * the "mythicalbundle:ids" key, so checking that tag is enough.
 */
public final class Bundles {

    public static final NamespacedKey BUNDLE = new NamespacedKey("mythicalbundle", "bundle");
    public static final NamespacedKey CONTENTS = new NamespacedKey("mythicalbundle", "contents");
    public static final NamespacedKey IDS = new NamespacedKey("mythicalbundle", "ids");

    private static final NamespacedKey CUSTOM_ID = new NamespacedKey("customitems", "id");
    private static final NamespacedKey NEXO_ID = new NamespacedKey("nexo", "id");

    private Bundles() {
    }

    /** The custom item id (customitems:id, then nexo:id), or null. */
    public static @Nullable String itemId(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return null;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(CUSTOM_ID, PersistentDataType.STRING);
        return id != null ? id : pdc.get(NEXO_ID, PersistentDataType.STRING);
    }

    /** The bundle's unique id, or null if the item isn't a Mythical Bundle. */
    public static @Nullable String bundleId(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(BUNDLE, PersistentDataType.STRING);
    }

    public static boolean isBundle(@Nullable ItemStack item) {
        return bundleId(item) != null;
    }

    /** Ids of the items inside the bundle. */
    public static Set<String> ids(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return Set.of();
        String raw = item.getItemMeta().getPersistentDataContainer().get(IDS, PersistentDataType.STRING);
        if (raw == null || raw.isEmpty()) return Set.of();
        return new LinkedHashSet<>(Arrays.asList(raw.split(",")));
    }

    /** True if the player has the item, loose or inside a bundle. */
    public static boolean has(Player player, String id) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (id.equals(itemId(item)) || ids(item).contains(id)) return true;
        }
        return false;
    }

    /** True if any bundle in the player's inventory holds the item. */
    public static boolean inBundle(Player player, String id) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (ids(item).contains(id)) return true;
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
