package it.pose.battlepass.command;

import it.pose.battlepass.BattlePass;
import it.pose.battlepass.config.Messages;
import it.pose.battlepass.model.PlayerProgress;
import it.pose.battlepass.service.BattlePassService;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class BattlePassAdminCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
            "reload", "addxp", "setxp", "grantpremium", "revokepremium", "resetseason", "info"
    );

    private final BattlePass plugin;
    private final BattlePassService battlePass;
    private final Messages messages;

    public BattlePassAdminCommand(BattlePass plugin, BattlePassService battlePass, Messages messages) {
        this.plugin = plugin;
        this.battlePass = battlePass;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("battlepass.admin")) {
            messages.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(messages.prefix() + "§7Usage: /" + label + " <" + String.join("|", SUBCOMMANDS) + ">");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.reloadAllConfigs();
                messages.send(sender, "reloaded");
            }
            case "addxp" -> handleAddXp(sender, args, false);
            case "setxp" -> handleAddXp(sender, args, true);
            case "grantpremium" -> handlePremium(sender, args, true);
            case "revokepremium" -> handlePremium(sender, args, false);
            case "resetseason" -> {
                battlePass.resetSeason();
                sender.sendMessage(messages.prefix() + "§aSeason progress wiped.");
            }
            case "info" -> handleInfo(sender, args);
            default -> sender.sendMessage(messages.prefix() + "§cUnknown subcommand.");
        }
        return true;
    }

    private void handleAddXp(CommandSender sender, String[] args, boolean set) {
        if (args.length < 3) {
            sender.sendMessage(messages.prefix() + "§7Usage: /bpadmin " + args[0] + " <player> <amount>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(messages.prefix() + "§cPlayer must be online.");
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            sender.sendMessage(messages.prefix() + "§cAmount must be a number.");
            return;
        }
        if (set) {
            battlePass.setXp(target.getUniqueId(), amount);
            sender.sendMessage(messages.prefix() + "§aSet " + target.getName() + " XP to " + amount + ".");
        } else {
            battlePass.addXp(target, amount);
            sender.sendMessage(messages.prefix() + "§aGave " + target.getName() + " " + amount + " XP.");
        }
    }

    private void handlePremium(CommandSender sender, String[] args, boolean grant) {
        if (args.length < 2) {
            sender.sendMessage(messages.prefix() + "§7Usage: /bpadmin " + args[0] + " <player>");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        boolean changed = battlePass.grantPremium(target.getUniqueId(), grant);
        sender.sendMessage(messages.prefix() + (changed
                ? "§a" + (grant ? "Granted" : "Revoked") + " premium for " + target.getName() + "."
                : "§7No change for " + target.getName() + "."));
    }

    private void handleInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(messages.prefix() + "§7Usage: /bpadmin info <player>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(messages.prefix() + "§cPlayer must be online.");
            return;
        }
        PlayerProgress p = battlePass.loadOrCreate(target.getUniqueId());
        int per = battlePass.passConfig().xpPerTier();
        sender.sendMessage(messages.prefix() + target.getName() + " — tier " + p.currentTier(per)
                + ", xp " + p.xp() + ", premium=" + p.isPremium());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return filter(SUBCOMMANDS, args[0]);
        if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "addxp", "setxp", "grantpremium", "revokepremium", "info" -> {
                    List<String> names = new ArrayList<>();
                    for (Player p : Bukkit.getOnlinePlayers()) names.add(p.getName());
                    return filter(names, args[1]);
                }
            }
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String prefix) {
        List<String> out = new ArrayList<>();
        for (String o : options) if (o.toLowerCase().startsWith(prefix.toLowerCase())) out.add(o);
        return out;
    }
}
