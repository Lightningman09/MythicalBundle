package dev.lightningman.bundle;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class BundleCommand implements TabExecutor {

    private final MythicalBundle plugin;

    public BundleCommand(MythicalBundle plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reload();
            sender.sendMessage("MythicalBundle reloaded.");
            return true;
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("give")) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage("Player not found: " + args[1]);
                return true;
            }
            int amount = 1;
            if (args.length >= 3) {
                try {
                    amount = Math.max(1, Math.min(64, Integer.parseInt(args[2])));
                } catch (NumberFormatException ex) {
                    sender.sendMessage("Not a number: " + args[2]);
                    return true;
                }
            }
            for (int i = 0; i < amount; i++) {
                ItemStack bundle = plugin.createBundle();
                target.getInventory().addItem(bundle).values()
                        .forEach(left -> target.getWorld().dropItem(target.getLocation(), left));
            }
            sender.sendMessage("Gave " + amount + " Mythical Bundle to " + target.getName() + ".");
            return true;
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String @NotNull [] args) {
        if (args.length == 1) return List.of("give", "reload");
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) return null;
        return List.of();
    }
}
