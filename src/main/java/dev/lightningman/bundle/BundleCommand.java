package dev.lightningman.bundle;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class BundleCommand implements TabExecutor {

    private final MythicalBundle plugin;

    public BundleCommand(MythicalBundle plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reload();
            plugin.message(sender, "reloaded");
        } else if (args.length >= 2 && args[0].equalsIgnoreCase("give")) {
            give(sender, args);
        } else {
            plugin.message(sender, "usage");
        }
        return true;
    }

    private void give(CommandSender sender, String[] args) {
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            plugin.message(sender, "player-not-found", Placeholder.unparsed("name", args[1]));
            return;
        }
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[2])));
            } catch (NumberFormatException e) {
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

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String @NotNull [] args) {
        if (args.length == 1) {
            return List.of("give", "reload").stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) return null;
        return List.of();
    }
}
