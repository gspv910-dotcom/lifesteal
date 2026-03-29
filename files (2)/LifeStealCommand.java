package dev.lifesteal.commands;

import dev.lifesteal.LifeStealPlugin;
import dev.lifesteal.managers.HeartManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class LifeStealCommand implements CommandExecutor, TabCompleter {

    private final LifeStealPlugin plugin;
    private final HeartManager heartManager;

    public LifeStealCommand(LifeStealPlugin plugin) {
        this.plugin = plugin;
        this.heartManager = plugin.getHeartManager();
    }

    // -------------------------------------------------------
    //  /lifesteal <sub> [args...]
    // -------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("lifesteal.admin")) {
            sender.sendMessage(heartManager.color("&cYou do not have permission to use this command."));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {

            // /lifesteal give <player> [amount]
            case "give": {
                if (args.length < 2) { sendHelp(sender); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(heartManager.color("&cPlayer &4" + args[1] + " &cis not online."));
                    return true;
                }
                int amount = 1;
                if (args.length >= 3) {
                    try { amount = Integer.parseInt(args[2]); }
                    catch (NumberFormatException e) {
                        sender.sendMessage(heartManager.color("&cInvalid amount: &4" + args[2]));
                        return true;
                    }
                }
                amount = Math.max(1, Math.min(amount, HeartManager.MAX_HEARTS));
                target.getInventory().addItem(heartManager.createHeartItem(amount));
                sender.sendMessage(heartManager.color(
                        "&aGave &f" + amount + " &c❤ Heart(s) &ato &f" + target.getName() + "&a."));
                target.sendMessage(heartManager.color(
                        "&aYou received &c" + amount + " ❤ Heart(s) &afrom &f" + sender.getName() + "&a."));
                break;
            }

            // /lifesteal set <player> <hearts>
            case "set": {
                if (args.length < 3) { sendHelp(sender); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(heartManager.color("&cPlayer &4" + args[1] + " &cis not online."));
                    return true;
                }
                int value;
                try { value = Integer.parseInt(args[2]); }
                catch (NumberFormatException e) {
                    sender.sendMessage(heartManager.color("&cInvalid number: &4" + args[2]));
                    return true;
                }
                heartManager.setHearts(target, value);
                sender.sendMessage(heartManager.color(
                        "&aSet &f" + target.getName() + "&a's hearts to &c❤ "
                      + heartManager.getHearts(target) + "&a."));
                target.sendMessage(heartManager.color(
                        "&aYour hearts have been set to &c❤ " + heartManager.getHearts(target) + "&a."));
                break;
            }

            // /lifesteal add <player> [amount]
            case "add": {
                if (args.length < 2) { sendHelp(sender); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(heartManager.color("&cPlayer &4" + args[1] + " &cis not online."));
                    return true;
                }
                int amount = 1;
                if (args.length >= 3) {
                    try { amount = Integer.parseInt(args[2]); }
                    catch (NumberFormatException e) {
                        sender.sendMessage(heartManager.color("&cInvalid amount: &4" + args[2]));
                        return true;
                    }
                }
                for (int i = 0; i < amount; i++) heartManager.addHeart(target);
                sender.sendMessage(heartManager.color(
                        "&aAdded &c" + amount + " ❤ &aheart(s) to &f" + target.getName()
                      + "&a. Now at &c❤ " + heartManager.getHearts(target) + "&a."));
                break;
            }

            // /lifesteal remove <player> [amount]
            case "remove": {
                if (args.length < 2) { sendHelp(sender); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(heartManager.color("&cPlayer &4" + args[1] + " &cis not online."));
                    return true;
                }
                int amount = 1;
                if (args.length >= 3) {
                    try { amount = Integer.parseInt(args[2]); }
                    catch (NumberFormatException e) {
                        sender.sendMessage(heartManager.color("&cInvalid amount: &4" + args[2]));
                        return true;
                    }
                }
                for (int i = 0; i < amount; i++) heartManager.removeHeart(target);
                sender.sendMessage(heartManager.color(
                        "&cRemoved &4" + amount + " ❤ &cheart(s) from &f" + target.getName()
                      + "&c. Now at &4❤ " + heartManager.getHearts(target) + "&c."));
                break;
            }

            // /lifesteal check <player>
            case "check": {
                if (args.length < 2) { sendHelp(sender); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(heartManager.color("&cPlayer &4" + args[1] + " &cis not online."));
                    return true;
                }
                int hearts = heartManager.getHearts(target);
                boolean pvpLocked = heartManager.isAtMinHearts(target);
                sender.sendMessage(heartManager.color(
                        "&f" + target.getName() + " &7— &c❤ " + hearts + " &7/ &c" + HeartManager.MAX_HEARTS
                      + (pvpLocked ? "  &4[PvP DISABLED]" : "  &a[PvP enabled]")));
                break;
            }

            // /lifesteal reload
            case "reload": {
                plugin.reloadConfig();
                sender.sendMessage(heartManager.color("&a[LifeSteal] Config reloaded."));
                break;
            }

            default:
                sendHelp(sender);
        }

        return true;
    }

    // -------------------------------------------------------
    //  Tab completion
    // -------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("lifesteal.admin")) return Collections.emptyList();

        if (args.length == 1) {
            return Arrays.asList("give", "set", "add", "remove", "check", "reload")
                    .stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2 && !args[0].equalsIgnoreCase("reload")) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        return Collections.emptyList();
    }

    // -------------------------------------------------------
    //  Help text
    // -------------------------------------------------------

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(heartManager.color("&8&m----&r &c&lLifeSteal Admin &8&m----"));
        sender.sendMessage(heartManager.color("&c/ls give <player> [amount] &7- Give heart items"));
        sender.sendMessage(heartManager.color("&c/ls set <player> <hearts>  &7- Set max hearts directly"));
        sender.sendMessage(heartManager.color("&c/ls add <player> [amount]  &7- Add hearts"));
        sender.sendMessage(heartManager.color("&c/ls remove <player> [amt]  &7- Remove hearts"));
        sender.sendMessage(heartManager.color("&c/ls check <player>         &7- View a player's hearts"));
        sender.sendMessage(heartManager.color("&c/ls reload                 &7- Reload config"));
        sender.sendMessage(heartManager.color("&8&m--------------------------"));
    }
}
