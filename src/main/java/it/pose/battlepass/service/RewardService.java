package it.pose.battlepass.service;

import it.pose.battlepass.model.Reward;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class RewardService {

    private final Plugin plugin;

    public RewardService(Plugin plugin) {
        this.plugin = plugin;
    }

    public void give(Player player, Reward reward) {
        if (reward == null || reward.isEmpty()) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (String raw : reward.commands()) {
                String cmd = raw.replace("%player%", player.getName())
                        .replace("%uuid%", player.getUniqueId().toString());
                try {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                } catch (Throwable t) {
                    plugin.getLogger().warning("Failed reward command: " + cmd + " — " + t.getMessage());
                }
            }
        });
    }
}
