package dev.lightningman.bundle;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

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

        event.setCancelled(true);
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
            if (!plugin.allowed(incoming)) {
                event.setCancelled(true);
                plugin.message(player, "not-allowed");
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
        if (!(top.getHolder(false) instanceof BundleMenu)) return;
        boolean intoTop = event.getRawSlots().stream().anyMatch(raw -> raw < top.getSize());
        if (intoTop && !plugin.allowed(event.getOldCursor())) {
            event.setCancelled(true);
            plugin.message(event.getWhoClicked(), "not-allowed");
        }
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

    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (Bundles.isBundle(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }
}
