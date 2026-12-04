package dev.lightningman.bundle;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class BundleCommand implements TabExecutor {

    private static final List<String> SUBCOMMANDS = List.of("give", "allow", "disallow", "list", "reload");

    private final MythicalBundle plugin;

    public BundleCommand(MythicalBundle plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase();
        switch (sub) {
            case "give" -> give(sender, args);
            case "allow" -> allow(sender, args);
            case "disallow" -> disallow(sender, args);
            case "list" -> list(sender);
            case "reload" -> {
                plugin.reload();
                plugin.message(sender, "reloaded");
            }
            default -> plugin.message(sender, "usage");
        }
        return true;
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.message(sender, "usage");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.message(sender, "player-not-found", Placeholder.unparsed("name", args[1]));
            return;
        }
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[2])));
            } catch (NumberFormatException ex) {
                plugin.message(sender, "not-a-number", Placeholder.unparsed("value", args[2]));
                return;
            }
        }
        for (int i = 0; i < amount; i++) {
            target.getInventory().addItem(plugin.createBundle()).values()
                    .forEach(left -> target.getWorld().dropItem(target.getLocation(), left));
        }
        plugin.message(sender, "gave",
                Placeholder.unparsed("amount", String.valueOf(amount)),
                Placeholder.unparsed("player", target.getName()));
    }

    private void allow(CommandSender sender, String[] args) {
        String id = heldId(sender);
        if (id == null) return;
        String note = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        plugin.allow(id, note);
        plugin.message(sender, "allowed", Placeholder.unparsed("id", id));
    }

    private void disallow(CommandSender sender, String[] args) {
        String id = args.length >= 2 ? args[1] : heldId(sender);
        if (id == null) return;
        if (plugin.disallow(id)) {
            plugin.message(sender, "disallowed", Placeholder.unparsed("id", id));
        } else {
            plugin.message(sender, "not-listed", Placeholder.unparsed("id", id));
        }
    }

    private void list(CommandSender sender) {
        Map<String, String> items = plugin.allowedItems();
        plugin.message(sender, "list-header", Placeholder.unparsed("count", String.valueOf(items.size())));
        items.forEach((id, note) -> plugin.message(sender, "list-entry",
                Placeholder.unparsed("id", id), Placeholder.unparsed("note", note)));
    }

    /** The id of the item in the sender's main hand, or null after telling them why not. */
    private String heldId(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.message(sender, "players-only");
            return null;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        String id = Bundles.itemId(held);
        if (id == null) plugin.message(sender, "no-item-id");
        return id;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String @NotNull [] args) {
        if (args.length == 1) return matching(SUBCOMMANDS, args[0]);
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) return null;
        if (args.length == 2 && args[0].equalsIgnoreCase("disallow")) {
            return matching(List.copyOf(plugin.allowedItems().keySet()), args[1]);
        }
        return List.of();
    }

    private static List<String> matching(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        return options.stream().filter(o -> o.toLowerCase().startsWith(lower)).toList();
    }
}
