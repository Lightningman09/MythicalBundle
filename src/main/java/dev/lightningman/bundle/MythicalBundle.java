package dev.lightningman.bundle;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.UUID;

public final class MythicalBundle extends JavaPlugin {

    public static final NamespacedKey RECIPE = new NamespacedKey("mythicalbundle", "mythical_bundle");
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private Map<String, String> allowed = Map.of();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadAllowed();

        BundleCommand command = new BundleCommand(this);
        getCommand("mythicalbundle").setExecutor(command);
        getCommand("mythicalbundle").setTabCompleter(command);
        getServer().getPluginManager().registerEvents(new BundleListener(this), this);
        registerRecipe();
    }

    @Override
    public void onDisable() {
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof BundleMenu menu) {
                menu.save(player);
                player.closeInventory();
            }
        }
        getServer().removeRecipe(RECIPE);
    }

    public void reload() {
        reloadConfig();
        loadAllowed();
        registerRecipe();
    }

    // ---- allowed items ----

    private void loadAllowed() {
        Map<String, String> map = new LinkedHashMap<>();
        if (getConfig().isList("allowed-items")) {
            for (String id : getConfig().getStringList("allowed-items")) map.put(id, "");
        } else {
            ConfigurationSection section = getConfig().getConfigurationSection("allowed-items");
            if (section != null) {
                for (String id : section.getKeys(false)) map.put(id, section.getString(id, ""));
            }
        }
        allowed = map;
    }

    public Map<String, String> allowedItems() {
        return Collections.unmodifiableMap(allowed);
    }

    public boolean allowed(ItemStack item) {
        if (item == null || item.isEmpty()) return true;
        String id = Bundles.itemId(item);
        return id != null && allowed.containsKey(id);
    }

    /** Adds or updates an allowed item and saves the config. */
    public void allow(String id, String note) {
        if (getConfig().isList("allowed-items")) {
            Map<String, String> converted = new LinkedHashMap<>(allowed);
            getConfig().createSection("allowed-items", converted);
        }
        getConfig().set("allowed-items." + id, note);
        saveConfig();
        loadAllowed();
    }

    /** Removes an allowed item and saves the config. Returns false if it wasn't listed. */
    public boolean disallow(String id) {
        if (!allowed.containsKey(id)) return false;
        if (getConfig().isList("allowed-items")) {
            Map<String, String> converted = new LinkedHashMap<>(allowed);
            converted.remove(id);
            getConfig().createSection("allowed-items", converted);
        } else {
            getConfig().set("allowed-items." + id, null);
        }
        saveConfig();
        loadAllowed();
        return true;
    }

    public boolean oneOfEach() {
        return getConfig().getBoolean("one-of-each", true);
    }

    // ---- recipe ----

    private void registerRecipe() {
        getServer().removeRecipe(RECIPE, true);
        ConfigurationSection section = getConfig().getConfigurationSection("recipe");
        if (section == null || !section.getBoolean("enabled")) return;

        try {
            ShapedRecipe recipe = new ShapedRecipe(RECIPE, createBundle());
            recipe.shape(section.getStringList("shape").toArray(String[]::new));
            ConfigurationSection ingredients = section.getConfigurationSection("ingredients");
            if (ingredients != null) {
                for (String key : ingredients.getKeys(false)) {
                    Material material = Material.matchMaterial(ingredients.getString(key, ""));
                    if (material == null) throw new IllegalArgumentException("unknown material for " + key);
                    recipe.setIngredient(key.charAt(0), material);
                }
            }
            getServer().addRecipe(recipe, true);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            getLogger().warning("Recipe not added: " + ex.getMessage());
        }
    }

    // ---- bundle item ----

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
            lore.add(text(getConfig().getString("item.contents-header", "<gray>Contains:")));
            for (ItemStack item : kept) {
                Component line = Component.text("- ", NamedTextColor.GRAY).append(item.effectiveName());
                if (item.getAmount() > 1) line = line.append(Component.text(" x" + item.getAmount(), NamedTextColor.GRAY));
                lore.add(line.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            }
        }
        meta.lore(lore);
        bundle.setItemMeta(meta);
    }

    // ---- menu and messages ----

    public Component title() {
        return MM.deserialize(getConfig().getString("menu.title", "Mythical Bundle"));
    }

    public int rows() {
        return Math.max(1, Math.min(6, getConfig().getInt("menu.rows", 1)));
    }

    public void message(CommandSender who, String key, TagResolver... placeholders) {
        String raw = getConfig().getString("messages." + key);
        if (raw != null && !raw.isEmpty()) who.sendMessage(MM.deserialize(raw, placeholders));
    }

    private static Component text(String raw) {
        if (raw.isEmpty()) return Component.empty();
        return MM.deserialize(raw).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
