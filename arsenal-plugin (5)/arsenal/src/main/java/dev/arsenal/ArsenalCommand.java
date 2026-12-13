package dev.arsenal;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ArsenalCommand implements TabExecutor {
    private final WeaponItems items;

    public ArsenalCommand(WeaponItems items) {
        this.items = items;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("list")) {
            list(sender);
            return true;
        }
        if (args[0].equalsIgnoreCase("refresh")) {
            if (sender instanceof Player self) {
                int n = items.refreshAll(self);
                sender.sendMessage(Component.text("Updated " + n + " weapon(s) in your inventory.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("Only players can use this.", NamedTextColor.RED));
            }
            return true;
        }
        if (!args[0].equalsIgnoreCase("give")) {
            sender.sendMessage(Component.text("Usage: /" + label + " <list|refresh|give <weapon|all> [player]>", NamedTextColor.RED));
            return true;
        }
        if (!sender.hasPermission("arsenal.give")) {
            sender.sendMessage(Component.text("You do not have permission to do that.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /" + label + " give <weapon|all> [player]", NamedTextColor.RED));
            return true;
        }

        List<Weapon> toGive = new ArrayList<>();
        if (args[1].equalsIgnoreCase("all")) {
            toGive.addAll(List.of(Weapon.values()));
        } else {
            Weapon w = Weapon.byId(args[1]);
            if (w == null) {
                sender.sendMessage(Component.text("Unknown weapon '" + args[1] + "'. Try /" + label + " list", NamedTextColor.RED));
                return true;
            }
            toGive.add(w);
        }

        final Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayerExact(args[2]);
        } else if (sender instanceof Player self) {
            target = self;
        } else {
            target = null;
        }
        if (target == null) {
            sender.sendMessage(Component.text("Player not found (or specify a player from the console).", NamedTextColor.RED));
            return true;
        }

        for (Weapon w : toGive) {
            ItemStack item = items.create(w);
            for (ItemStack leftover : target.getInventory().addItem(item).values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), leftover);
            }
        }
        String what = toGive.size() == 1 ? toGive.get(0).displayName() : "the full Arsenal";
        sender.sendMessage(Component.text("Gave " + what + " to " + target.getName() + ".", NamedTextColor.GREEN));
        return true;
    }

    private void list(CommandSender sender) {
        sender.sendMessage(Component.text("=== Arsenal ===", NamedTextColor.GOLD));
        for (Weapon w : Weapon.values()) {
            sender.sendMessage(Component.text(w.displayName(), w.color())
                    .append(Component.text(" (" + w.id() + ") - " + w.ability(), NamedTextColor.GRAY)));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("list", "refresh", "give")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            out.add("all");
            for (Weapon w : Weapon.values()) out.add(w.id());
            out.removeIf(s -> !s.startsWith(args[1].toLowerCase(Locale.ROOT)));
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))) out.add(p.getName());
            }
        }
        return out;
    }
}
