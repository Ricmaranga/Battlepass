package it.pose.battlepass.service;

import it.pose.battlepass.config.Messages;
import it.pose.battlepass.config.PassConfig;
import it.pose.battlepass.model.PlayerProgress;
import it.pose.battlepass.model.Reward;
import it.pose.battlepass.model.Tier;
import it.pose.battlepass.model.Track;
import it.pose.battlepass.storage.PlayerProgressDao;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BattlePassService {

    private final Plugin plugin;
    private final PlayerProgressDao dao;
    private final PassConfig passConfig;
    private final RewardService rewards;
    private final Messages messages;
    private final Map<UUID, PlayerProgress> cache = new ConcurrentHashMap<>();

    public BattlePassService(Plugin plugin, PlayerProgressDao dao, PassConfig passConfig,
                             RewardService rewards, Messages messages) {
        this.plugin = plugin;
        this.dao = dao;
        this.passConfig = passConfig;
        this.rewards = rewards;
        this.messages = messages;
    }

    public PlayerProgress get(UUID uuid) {
        return cache.get(uuid);
    }

    public PlayerProgress loadOrCreate(UUID uuid) {
        return cache.computeIfAbsent(uuid, id -> {
            try {
                return dao.loadOrCreate(id, passConfig.season().id());
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to load progress for " + id + ": " + ex.getMessage());
                return new PlayerProgress(id, passConfig.season().id(), 0, false, java.util.Set.of(), java.util.Set.of());
            }
        });
    }

    public void unload(UUID uuid) {
        PlayerProgress p = cache.remove(uuid);
        if (p != null) saveAsync(p);
    }

    public void addXp(Player player, int amount) {
        if (amount <= 0) return;
        PlayerProgress progress = loadOrCreate(player.getUniqueId());
        int beforeTier = progress.currentTier(passConfig.xpPerTier());
        progress.addXp(amount);
        int afterTier = progress.currentTier(passConfig.xpPerTier());

        messages.send(player, "xp-gained", Map.of("xp", String.valueOf(amount)));
        if (afterTier > beforeTier) {
            messages.send(player, "tier-up", Map.of("tier", String.valueOf(afterTier)));
        }
        saveAsync(progress);
    }

    public void setXp(UUID uuid, int amount) {
        PlayerProgress progress = loadOrCreate(uuid);
        progress.setXp(amount);
        saveAsync(progress);
    }

    public boolean grantPremium(UUID uuid, boolean premium) {
        PlayerProgress progress = loadOrCreate(uuid);
        if (progress.isPremium() == premium) return false;
        progress.setPremium(premium);
        saveAsync(progress);
        return true;
    }

    public boolean canAccessPremium(Player player, PlayerProgress progress) {
        if (progress.isPremium()) return true;
        String node = plugin.getConfig().getString("premium.permission", "battlepass.premium");
        return player.hasPermission(node);
    }

    public ClaimResult claim(Player player, int tierNumber, Track track) {
        PlayerProgress progress = loadOrCreate(player.getUniqueId());
        Tier tier = passConfig.tier(tierNumber);
        if (tier == null) return ClaimResult.UNAVAILABLE;
        if (progress.currentTier(passConfig.xpPerTier()) < tierNumber) return ClaimResult.LOCKED;
        if (track == Track.PREMIUM && !canAccessPremium(player, progress)) return ClaimResult.PREMIUM_LOCKED;

        Reward reward = tier.reward(track);
        if (reward.isEmpty()) return ClaimResult.UNAVAILABLE;
        if (progress.hasClaimed(tierNumber, track)) return ClaimResult.ALREADY_CLAIMED;

        progress.markClaimed(tierNumber, track);
        rewards.give(player, reward);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                dao.recordClaim(player.getUniqueId(), progress.seasonId(), tierNumber, track);
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to record claim: " + ex.getMessage());
            }
        });
        return ClaimResult.SUCCESS;
    }

    public void saveAll() {
        for (PlayerProgress p : cache.values()) {
            try {
                dao.save(p);
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to save progress for " + p.uuid() + ": " + ex.getMessage());
            }
        }
    }

    private void saveAsync(PlayerProgress progress) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                dao.save(progress);
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to save progress for " + progress.uuid() + ": " + ex.getMessage());
            }
        });
    }

    public void resetSeason() {
        cache.clear();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                dao.resetSeason(passConfig.season().id());
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to reset season: " + ex.getMessage());
            }
        });
    }

    public PassConfig passConfig() { return passConfig; }

    public enum ClaimResult {
        SUCCESS,
        ALREADY_CLAIMED,
        LOCKED,
        PREMIUM_LOCKED,
        UNAVAILABLE
    }
}
