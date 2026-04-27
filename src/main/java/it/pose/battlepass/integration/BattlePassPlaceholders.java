package it.pose.battlepass.integration;

import it.pose.battlepass.config.PassConfig;
import it.pose.battlepass.model.PlayerProgress;
import it.pose.battlepass.service.BattlePassService;
import it.pose.battlepass.service.ChallengeService;
import it.pose.battlepass.service.SeasonService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;

public class BattlePassPlaceholders extends PlaceholderExpansion {

    private final Plugin plugin;
    private final BattlePassService battlePass;
    private final ChallengeService challenges;
    private final SeasonService seasons;

    public BattlePassPlaceholders(Plugin plugin, BattlePassService battlePass,
                                  ChallengeService challenges, SeasonService seasons) {
        this.plugin = plugin;
        this.battlePass = battlePass;
        this.challenges = challenges;
        this.seasons = seasons;
    }

    @Override public String getIdentifier() { return "battlepass"; }
    @Override public String getAuthor() { return "Battlepass"; }
    @Override public String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params == null) return null;

        switch (params.toLowerCase()) {
            case "season_id":   return seasons.current().id();
            case "season_name": return seasons.current().displayName();
            case "season_active": return String.valueOf(seasons.isActive());
            case "max_tier":    return String.valueOf(battlePass.passConfig().maxTier());
            case "xp_per_tier": return String.valueOf(battlePass.passConfig().xpPerTier());
        }

        if (player == null) return "";

        PlayerProgress progress = battlePass.get(player.getUniqueId());
        if (progress == null) return "";

        PassConfig cfg = battlePass.passConfig();
        int per = cfg.xpPerTier();
        int tier = progress.currentTier(per);

        return switch (params.toLowerCase()) {
            case "tier"          -> String.valueOf(tier);
            case "xp"            -> String.valueOf(progress.xp());
            case "xp_into_tier"  -> String.valueOf(progress.xpIntoTier(per));
            case "xp_to_next"    -> String.valueOf(per - progress.xpIntoTier(per));
            case "premium"       -> progress.isPremium() ? "true" : "false";
            case "claimed_free"  -> String.valueOf(progress.claimedFree().size());
            case "claimed_premium" -> String.valueOf(progress.claimedPremium().size());
            case "active_challenges" -> String.valueOf(challenges.progressFor(player.getUniqueId()).size());
            default -> null;
        };
    }
}
