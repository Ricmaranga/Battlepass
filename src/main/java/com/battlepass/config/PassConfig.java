package com.battlepass.config;

import com.battlepass.model.Reward;
import com.battlepass.model.Season;
import com.battlepass.model.Tier;
import com.battlepass.model.Track;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.time.Instant;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public class PassConfig {

    private final File file;
    private Season season;
    private int xpPerTier;
    private final NavigableMap<Integer, Tier> tiers = new TreeMap<>();

    public PassConfig(File file) {
        this.file = file;
    }

    public void load() {
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);

        ConfigurationSection s = cfg.getConfigurationSection("season");
        String id = s != null ? s.getString("id", "season-1") : "season-1";
        String name = s != null ? s.getString("name", id) : id;
        Instant start = parseInstant(s != null ? s.getString("start") : null, Instant.EPOCH);
        Instant end = parseInstant(s != null ? s.getString("end") : null, Instant.EPOCH.plusSeconds(60L * 60 * 24 * 365 * 100));
        this.season = new Season(id, name, start, end);

        this.xpPerTier = Math.max(1, cfg.getInt("xp-per-tier", 1000));

        tiers.clear();
        ConfigurationSection ts = cfg.getConfigurationSection("tiers");
        if (ts != null) {
            for (String key : ts.getKeys(false)) {
                int tierNum;
                try {
                    tierNum = Integer.parseInt(key);
                } catch (NumberFormatException ex) {
                    continue;
                }
                ConfigurationSection ti = ts.getConfigurationSection(key);
                Reward free = readReward(ti, "free");
                Reward premium = readReward(ti, "premium");
                tiers.put(tierNum, new Tier(tierNum, free, premium));
            }
        }
    }

    private Reward readReward(ConfigurationSection section, String key) {
        if (section == null) return Reward.empty();
        var list = section.getStringList(key);
        return list.isEmpty() ? Reward.empty() : new Reward(list);
    }

    private Instant parseInstant(String value, Instant fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Instant.parse(value);
        } catch (Exception ex) {
            return fallback;
        }
    }

    public Season season() { return season; }
    public int xpPerTier() { return xpPerTier; }
    public NavigableMap<Integer, Tier> tiers() { return tiers; }
    public int maxTier() { return tiers.isEmpty() ? 0 : tiers.lastKey(); }

    public Tier tier(int n) { return tiers.get(n); }

    public Reward rewardFor(int tier, Track track) {
        Tier t = tiers.get(tier);
        if (t == null) return Reward.empty();
        return t.reward(track);
    }
}
