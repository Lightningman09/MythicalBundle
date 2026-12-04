package dev.lightningman.bundle;

import org.bukkit.Keyed;
import org.bukkit.block.Block;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.BundleMeta;

public final class BundleListener implements Listener {

    private static final int OFF_HAND_SLOT = 40;

    private final MythicalBundle plugin;

    public BundleListener(MythicalBundle plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || !Bundles.isBundle(event.getItem())) return;
        event.setUseItemInHand(Event.Result.DENY);

        Block block = event.getClickedBlock();
        Player player = event.getPlayer();
        if (block != null && block.getType().isInteractable() && !player.isSneaking()) return;

        event.setUseInteractedBlock(Event.Result.DENY);
        if (!canUse(player)) return;
        int slot = event.getHand() == EquipmentSlot.OFF_HAND ? OFF_HAND_SLOT : player.getInventory().getHeldItemSlot();
        BundleMenu.open(plugin, player, slot);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        Inventory top = event.getView().getTopInventory();
        Inventory clicked = event.getClickedInventory();

        // The creative inventory sends whole items from the client, which can overwrite a bundle.
        if (event.getClick() == ClickType.CREATIVE) {
            if (unsafeCreative(top, current, cursor)) {
                event.setCancelled(true);
                player.updateInventory();
            }
            return;
        }

        if (top.getHolder(false) instanceof BundleMenu menu) {
            ItemStack hotbar = event.getClick() == ClickType.NUMBER_KEY
                    ? player.getInventory().getItem(event.getHotbarButton()) : null;
            ItemStack offhand = event.getClick() == ClickType.SWAP_OFFHAND
                    ? player.getInventory().getItemInOffHand() : null;

            if (menu.isOpenBundle(current) || menu.isOpenBundle(cursor)
                    || menu.isOpenBundle(hotbar) || menu.isOpenBundle(offhand)) {
                event.setCancelled(true);
                return;
            }

            ItemStack incoming = null;
            if (clicked == top) {
                if (hotbar != null) incoming = hotbar;
                else if (offhand != null) incoming = offhand;
                else incoming = cursor;
            } else if (clicked != null && event.isShiftClick()) {
                incoming = current;
            }
            if (incoming == null || incoming.isEmpty()) return;

            // Right-clicking a slot with a stack on the cursor only places one.
            int amount = incoming == cursor && event.getClick() == ClickType.RIGHT ? 1 : incoming.getAmount();
            String refusal = refusal(menu, incoming, amount, 1);
            if (refusal != null) {
                event.setCancelled(true);
                plugin.message(player, refusal);
            }
            return;
        }

        boolean currentBundle = Bundles.isBundle(current);
        boolean cursorBundle = Bundles.isBundle(cursor);
        if (!currentBundle && !cursorBundle) return;

        // Stop vanilla bundle insert and take out on this item.
        boolean cursorEmpty = cursor == null || cursor.isEmpty();
        boolean currentEmpty = current == null || current.isEmpty();
        if ((currentBundle && !cursorEmpty) || (cursorBundle && !currentEmpty)) {
            event.setCancelled(true);
            return;
        }

        if (currentBundle && event.getClick() == ClickType.RIGHT && clicked instanceof PlayerInventory) {
            event.setCancelled(true);
            if (!canUse(player)) return;
            int slot = event.getSlot();
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                player.closeInventory();
                BundleMenu.open(plugin, player, slot);
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof BundleMenu menu)) return;

        int slots = 0;
        int amount = 0;
        for (var entry : event.getNewItems().entrySet()) {
            if (entry.getKey() < top.getSize()) {
                slots++;
                amount = Math.max(amount, entry.getValue().getAmount());
            }
        }
        if (slots == 0) return;

        String refusal = refusal(menu, event.getOldCursor(), amount, slots);
        if (refusal != null) {
            event.setCancelled(true);
            plugin.message(event.getWhoClicked(), refusal);
        }
    }

    private static boolean unsafeCreative(Inventory top, ItemStack current, ItemStack cursor) {
        if (top.getHolder(false) instanceof BundleMenu menu && (menu.isOpenBundle(current) || menu.isOpenBundle(cursor))) {
            return true;
        }
        boolean cursorEmpty = cursor == null || cursor.isEmpty();
        boolean currentEmpty = current == null || current.isEmpty();
        if (Bundles.isBundle(cursor) && (!currentEmpty || hasVanillaItems(cursor))) return true;
        return Bundles.isBundle(current) && !cursorEmpty;
    }

    private static boolean hasVanillaItems(ItemStack bundle) {
        return bundle.getItemMeta() instanceof BundleMeta meta && meta.hasItems();
    }

    /** The message key for why the item can't go in the menu, or null if it can. */
    private String refusal(BundleMenu menu, ItemStack item, int amount, int slots) {
        if (!plugin.allowed(item)) return "not-allowed";
        if (!plugin.oneOfEach()) return null;
        if (menu.contains(Bundles.itemId(item))) return "already-inside";
        if (amount > 1 || slots > 1) return "only-one";
        return null;
    }

    private boolean canUse(HumanEntity player) {
        if (player.hasPermission("mythicalbundle.use")) return true;
        plugin.message(player, "no-permission");
        return false;
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof BundleMenu menu && event.getPlayer() instanceof Player player) {
            menu.save(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        if (!(player.getOpenInventory().getTopInventory().getHolder(false) instanceof BundleMenu menu)) return;
        if (menu.saveInto(event.getDrops())) return;
        if (event.getKeepInventory()) menu.save(player);
        else event.getDrops().addAll(menu.takeAll());
    }

    // ---- crafting ----

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (Bundles.isBundle(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
        // Every crafted bundle needs its own id.
        if (isBundleRecipe(event.getRecipe())) event.getInventory().setResult(plugin.createBundle());
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        // Shift-click crafts several from one result, which would share an id.
        if (isBundleRecipe(event.getRecipe()) && event.isShiftClick()) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (isBundleRecipe(event.getRecipe())) event.setResult(plugin.createBundle());
    }

    private static boolean isBundleRecipe(Recipe recipe) {
        return recipe instanceof Keyed keyed && keyed.getKey().equals(MythicalBundle.RECIPE);
    }
}
