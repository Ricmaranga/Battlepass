package it.pose.battlepass.command;

import it.pose.battlepass.config.Messages;
import it.pose.battlepass.gui.ChallengesGui;
import it.pose.battlepass.gui.PassGui;
import it.pose.battlepass.integration.EconomyHook;
import it.pose.battlepass.model.PlayerProgress;
import it.pose.battlepass.model.Track;
import it.pose.battlepass.service.BattlePassService;
import it.pose.battlepass.service.SeasonService;
import it.pose.battlepass.util.TextUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BattlePassCommand implements CommandExecutor, TabCompleter {

    private final Plugin plugin;
    private final BattlePassService battlePass;
    private final SeasonService seasons;
    private final PassGui passGui;
    private final ChallengesGui challengesGui;
    private final Messages messages;
    private final EconomyHook economy;

    public BattlePassCommand(Plugin plugin, BattlePassService battlePass, SeasonService seasons,
                             PassGui passGui, ChallengesGui challengesGui, Messages messages,
                             EconomyHook economy) {
        this.plugin = plugin;
        this.battlePass = battlePass;
        this.seasons = seasons;
        this.passGui = passGui;
        this.challengesGui = challengesGui;
        this.messages = messages;
        this.economy = economy;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "not-a-player");
            return true;
        }
        if (!player.hasPermission("battlepass.use")) {
            messages.send(player, "no-permission");
            return true;
        }
        if (!seasons.isActive()) {
            messages.send(player, "no-active-season");
            return true;
        }

        String sub = args.length == 0 ? "open" : args[0].toLowerCase();
        switch (sub) {
            case "open" -> passGui.open(player, 0);
            case "challenges" -> challengesGui.open(player);
            case "info" -> sendInfo(player);
            case "claim" -> handleClaim(player, args);
            case "buypremium" -> handleBuyPremium(player);
            default -> player.sendMessage(messages.prefix() + "§7Use /" + label + " [open|claim|challenges|info|buypremium]");
        }
        return true;
    }

    private void sendInfo(Player player) {
        PlayerProgress p = battlePass.loadOrCreate(player.getUniqueId());
        int per = battlePass.passConfig().xpPerTier();
        int tier = p.currentTier(per);
        int into = p.xpIntoTier(per);
        player.sendMessage(messages.prefix() + "§eSeason: §f" + TextUtil.color(battlePass.passConfig().season().displayName()));
        player.sendMessage(messages.prefix() + "§eTier: §f" + tier + "§7/§f" + battlePass.passConfig().maxTier()
                + "  §eXP: §f" + into + "§7/§f" + per);
        player.sendMessage(messages.prefix() + "§ePremium: §f" + (p.isPremium() ? "yes" : "no"));
    }

    private void handleClaim(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(messages.prefix() + "§7Usage: /bp claim <tier> [free|premium]");
            return;
        }
        int tier;
        try {
            tier = Integer.parseInt(args[1]);
        } catch (NumberFormatException ex) {
            player.sendMessage(messages.prefix() + "§cTier must be a number.");
            return;
        }
        Track track = Track.FREE;
        if (args.length >= 3 && args[2].equalsIgnoreCase("premium")) track = Track.PREMIUM;

        BattlePassService.ClaimResult result = battlePass.claim(player, tier, track);
        switch (result) {
            case SUCCESS -> messages.send(player, "reward-claimed",
                    Map.of("tier", String.valueOf(tier), "track", track.name().toLowerCase()));
            case ALREADY_CLAIMED -> messages.send(player, "reward-already-claimed");
            case LOCKED -> messages.send(player, "reward-locked", Map.of("tier", String.valueOf(tier)));
            case PREMIUM_LOCKED -> messages.send(player, "reward-premium-locked");
            case UNAVAILABLE -> messages.send(player, "reward-unavailable");
        }
    }

    private void handleBuyPremium(Player player) {
        if (!plugin.getConfig().getBoolean("premium.purchase.enabled", false)) {
            messages.send(player, "premium-purchase-disabled");
            return;
        }
        if (!economy.isEnabled()) {
            messages.send(player, "premium-purchase-no-economy");
            return;
        }

        PlayerProgress progress = battlePass.loadOrCreate(player.getUniqueId());
        if (progress.isPremium()) {
            messages.send(player, "premium-purchase-already-owned");
            return;
        }

        double price = plugin.getConfig().getDouble("premium.purchase.price", 1000.0);
        String formatted = economy.format(price);

        if (economy.balance(player) < price) {
            messages.send(player, "premium-purchase-insufficient-funds", Map.of("price", formatted));
            return;
        }
        if (!economy.withdraw(player, price)) {
            messages.send(player, "premium-purchase-insufficient-funds", Map.of("price", formatted));
            return;
        }

        battlePass.grantPremium(player.getUniqueId(), true);
        messages.send(player, "premium-purchase-success", Map.of("price", formatted));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return filter(List.of("open", "claim", "challenges", "info", "buypremium"), args[0]);
        if (args.length == 3 && args[0].equalsIgnoreCase("claim")) return filter(List.of("free", "premium"), args[2]);
        return List.of();
    }

    private List<String> filter(List<String> options, String prefix) {
        List<String> out = new ArrayList<>();
        for (String o : options) if (o.startsWith(prefix.toLowerCase())) out.add(o);
        return out;
    }
}
