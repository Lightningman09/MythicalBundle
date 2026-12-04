package dev.lightningman.bundle;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.StringJoiner;
import java.util.UUID;

public final class MythicalBundle extends JavaPlugin {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private Set<String> allowed = Set.of();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadAllowed();

        BundleCommand command = new BundleCommand(this);
        getCommand("mythicalbundle").setExecutor(command);
        getCommand("mythicalbundle").setTabCompleter(command);
        getServer().getPluginManager().registerEvents(new BundleListener(this), this);
    }

    @Override
    public void onDisable() {
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof BundleMenu menu) {
                menu.save(player);
                player.closeInventory();
            }
        }
    }

    public void reload() {
        reloadConfig();
        loadAllowed();
    }

    private void loadAllowed() {
        allowed = new HashSet<>(getConfig().getStringList("allowed-items"));
    }

    public boolean allowed(ItemStack item) {
        if (item == null || item.isEmpty()) return true;
        String id = Bundles.itemId(item);
        return id != null && allowed.contains(id);
    }

    public ItemStack createBundle() {
        Material material = Material.matchMaterial(getConfig().getString("item.material", "PURPLE_BUNDLE"));
        if (material == null) material = Material.PURPLE_BUNDLE;
        ItemStack item = ItemStack.of(material);
        ItemMeta meta = item.getItemMeta();
        meta.itemName(MM.deserialize(getConfig().getString("item.name", "Mythical Bundle")));
        String model = getConfig().getString("item.item-model", "");
        if (!model.isEmpty()) meta.setItemModel(NamespacedKey.fromString(model));
        if (getConfig().getBoolean("item.glint")) meta.setEnchantmentGlintOverride(true);
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(Bundles.BUNDLE, PersistentDataType.STRING, UUID.randomUUID().toString());
        item.setItemMeta(meta);
        write(item, new ItemStack[0]);
        return item;
    }

    /** Stores the items in the bundle and updates its ids and lore. */
    public void write(ItemStack bundle, ItemStack[] items) {
        List<ItemStack> kept = Bundles.nonEmpty(items);
        ItemMeta meta = bundle.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        if (kept.isEmpty()) {
            pdc.remove(Bundles.CONTENTS);
            pdc.remove(Bundles.IDS);
        } else {
            pdc.set(Bundles.CONTENTS, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(kept));
            StringJoiner ids = new StringJoiner(",");
            for (ItemStack item : kept) {
                String id = Bundles.itemId(item);
                if (id != null) ids.add(id);
            }
            pdc.set(Bundles.IDS, PersistentDataType.STRING, ids.toString());
        }

        List<Component> lore = new ArrayList<>();
        for (String line : getConfig().getStringList("item.lore")) lore.add(text(line));
        if (!kept.isEmpty()) {
            lore.add(Component.empty());
            lore.add(text(getConfig().getString("contents-header", "<gray>Contains:")));
            for (ItemStack item : kept) {
                Component line = Component.text("- ", NamedTextColor.GRAY).append(item.effectiveName());
                if (item.getAmount() > 1) line = line.append(Component.text(" x" + item.getAmount(), NamedTextColor.GRAY));
                lore.add(line.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            }
        }
        meta.lore(lore);
        bundle.setItemMeta(meta);
    }

    public Component title() {
        return MM.deserialize(getConfig().getString("title", "Mythical Bundle"));
    }

    public int rows() {
        return Math.max(1, Math.min(6, getConfig().getInt("rows", 1)));
    }

    public void message(HumanEntity who, String key) {
        String raw = getConfig().getString("messages." + key);
        if (raw != null && !raw.isEmpty()) who.sendMessage(MM.deserialize(raw));
    }

    private static Component text(String raw) {
        if (raw.isEmpty()) return Component.empty();
        return MM.deserialize(raw).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
