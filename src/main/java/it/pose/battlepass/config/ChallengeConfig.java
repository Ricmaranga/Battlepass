package it.pose.battlepass.config;

import it.pose.battlepass.model.Challenge;
import it.pose.battlepass.model.ChallengePeriod;
import it.pose.battlepass.model.ObjectiveType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public class ChallengeConfig {

    private final File file;
    private final Map<String, Challenge> challenges = new LinkedHashMap<>();

    public ChallengeConfig(File file) {
        this.file = file;
    }

    public void load() {
        challenges.clear();
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = cfg.getConfigurationSection("challenges");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            ConfigurationSection c = section.getConfigurationSection(id);
            if (c == null) continue;

            String name = c.getString("name", id);
            String description = c.getString("description", "");
            ChallengePeriod period;
            try {
                period = ChallengePeriod.valueOf(c.getString("period", "DAILY").toUpperCase());
            } catch (IllegalArgumentException ex) {
                continue;
            }
            ConfigurationSection obj = c.getConfigurationSection("objective");
            if (obj == null) continue;

            ObjectiveType type;
            try {
                type = ObjectiveType.valueOf(obj.getString("type", "").toUpperCase());
            } catch (IllegalArgumentException ex) {
                continue;
            }
            String target = obj.getString("target", "ANY");
            int amount = Math.max(1, obj.getInt("amount", 1));
            int xp = Math.max(0, c.getInt("xp", 0));

            challenges.put(id, new Challenge(id, name, description, period, type, target, amount, xp));
        }
    }

    public Map<String, Challenge> all() {
        return challenges;
    }

    public Challenge get(String id) {
        return challenges.get(id);
    }
}
