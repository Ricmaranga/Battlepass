package it.pose.battlepass.service;

import it.pose.battlepass.config.ChallengeConfig;
import it.pose.battlepass.config.Messages;
import it.pose.battlepass.model.Challenge;
import it.pose.battlepass.model.ChallengeProgress;
import it.pose.battlepass.model.ObjectiveType;
import it.pose.battlepass.storage.ChallengeProgressDao;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChallengeService {

    private final Plugin plugin;
    private final ChallengeConfig config;
    private final ChallengeProgressDao dao;
    private final SeasonService seasons;
    private final BattlePassService battlePass;
    private final Messages messages;
    private final Map<UUID, Map<String, ChallengeProgress>> cache = new ConcurrentHashMap<>();

    public ChallengeService(Plugin plugin, ChallengeConfig config, ChallengeProgressDao dao,
                            SeasonService seasons, BattlePassService battlePass, Messages messages) {
        this.plugin = plugin;
        this.config = config;
        this.dao = dao;
        this.seasons = seasons;
        this.battlePass = battlePass;
        this.messages = messages;
    }

    public void load(UUID uuid) {
        Map<String, Instant> periods = computePeriodStarts();
        try {
            Map<String, ChallengeProgress> existing = dao.loadAtPeriod(uuid, periods);
            Map<String, ChallengeProgress> all = new HashMap<>();
            for (Map.Entry<String, Instant> e : periods.entrySet()) {
                ChallengeProgress p = existing.get(e.getKey());
                if (p == null) {
                    p = new ChallengeProgress(uuid, e.getKey(), e.getValue(), 0, false, false);
                }
                all.put(e.getKey(), p);
            }
            cache.put(uuid, all);
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to load challenges for " + uuid + ": " + ex.getMessage());
            cache.put(uuid, new HashMap<>());
        }
    }

    public void unload(UUID uuid) {
        Map<String, ChallengeProgress> map = cache.remove(uuid);
        if (map == null) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            for (ChallengeProgress p : map.values()) {
                try {
                    dao.save(p);
                } catch (SQLException ex) {
                    plugin.getLogger().severe("Failed to save challenge: " + ex.getMessage());
                }
            }
        });
    }

    public Map<String, ChallengeProgress> progressFor(UUID uuid) {
        return cache.getOrDefault(uuid, Map.of());
    }

    public Challenge challenge(String id) {
        return config.get(id);
    }

    public Map<String, Challenge> all() {
        return config.all();
    }

    public void track(Player player, ObjectiveType type, String target, int delta) {
        if (delta <= 0) return;
        UUID uuid = player.getUniqueId();
        Map<String, ChallengeProgress> map = cache.get(uuid);
        if (map == null) return;

        for (Challenge c : config.all().values()) {
            if (!c.matches(type, target)) continue;
            ChallengeProgress p = map.get(c.id());
            if (p == null) continue;
            if (p.completed() && p.claimed()) continue;

            boolean wasCompleted = p.completed();
            p.addProgress(delta, c.amount());

            if (!wasCompleted && p.completed()) {
                messages.send(player, "challenge-completed", Map.of(
                        "name", c.name(),
                        "xp", String.valueOf(c.xp())
                ));
                battlePass.addXp(player, c.xp());
                p.setClaimed(true);
            }
            saveAsync(p);
        }
    }

    public Map<String, Instant> computePeriodStarts() {
        Instant now = Instant.now();
        Instant seasonStart = seasons.current().start();
        Map<String, Instant> map = new HashMap<>();
        for (Challenge c : config.all().values()) {
            map.put(c.id(), c.period().currentPeriodStart(now, seasonStart));
        }
        return map;
    }

    public void rolloverAll() {
        for (UUID uuid : new HashMap<>(cache).keySet()) {
            unload(uuid);
            load(uuid);
        }
    }

    public void resetAll() {
        cache.clear();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                dao.deleteAll();
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to reset challenges: " + ex.getMessage());
            }
        });
    }

    private void saveAsync(ChallengeProgress progress) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                dao.save(progress);
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to save challenge progress: " + ex.getMessage());
            }
        });
    }
}
