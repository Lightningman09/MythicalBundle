package dev.lightningman.bundle;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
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
        reload();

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
        allowed = new HashSet<>(getConfig().getStringList("allowed-items"));
    }

    public boolean allowed(ItemStack item) {
        String id = Bundles.itemId(item);
        return id != null && allowed.contains(id);
    }

    public ItemStack createBundle() {
        Material material = Material.matchMaterial(getConfig().getString("item.material", "PURPLE_BUNDLE"));
        ItemStack item = ItemStack.of(material != null ? material : Material.PURPLE_BUNDLE);
        ItemMeta meta = item.getItemMeta();
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(Bundles.BUNDLE, PersistentDataType.STRING, UUID.randomUUID().toString());
        item.setItemMeta(meta);
        write(item, new ItemStack[0]);
        return item;
    }

    /** Stores the items in the bundle and updates its look, ids and lore. */
    public void write(ItemStack bundle, ItemStack[] items) {
        List<ItemStack> kept = Bundles.nonEmpty(items);
        ItemMeta meta = bundle.getItemMeta();
        meta.itemName(MM.deserialize(getConfig().getString("item.name", "Mythical Bundle")));
        String model = getConfig().getString("item.item-model", "");
        meta.setItemModel(model.isEmpty() ? null : NamespacedKey.fromString(model));
        meta.setEnchantmentGlintOverride(getConfig().getBoolean("item.glint") ? true : null);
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
            lore.add(text(getConfig().getString("item.contents-header", "<gray>Contains:")));
            for (ItemStack item : kept) {
                Component line = Component.text("- ", NamedTextColor.GRAY).append(item.effectiveName());
                lore.add(line.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            }
        }
        meta.lore(lore);
        bundle.setItemMeta(meta);
    }

    public Component title() {
        return MM.deserialize(getConfig().getString("menu.title", "Mythical Bundle"));
    }

    public int rows() {
        return Math.max(1, Math.min(6, getConfig().getInt("menu.rows", 1)));
    }

    public void message(CommandSender to, String key, TagResolver... placeholders) {
        String raw = getConfig().getString("messages." + key, "");
        if (!raw.isEmpty()) to.sendMessage(MM.deserialize(raw, placeholders));
    }

    private static Component text(String raw) {
        if (raw.isEmpty()) return Component.empty();
        return MM.deserialize(raw).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
