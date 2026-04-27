package it.pose.battlepass.service;

import it.pose.battlepass.model.ObjectiveType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class PlayTimeTracker {

    private final Plugin plugin;
    private final BattlePassService battlePass;
    private final ChallengeService challenges;
    private int taskId = -1;

    public PlayTimeTracker(Plugin plugin, BattlePassService battlePass, ChallengeService challenges) {
        this.plugin = plugin;
        this.battlePass = battlePass;
        this.challenges = challenges;
    }

    public void start() {
        stop();
        long ticksPerMinute = 20L * 60L;
        taskId = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, ticksPerMinute, ticksPerMinute).getTaskId();
    }

    public void stop() {
        if (taskId != -1) {
            Bukkit.getScheduler().cancelTask(taskId);
            taskId = -1;
        }
    }

    private void tick() {
        int xpPerMinute = plugin.getConfig().getInt("xp.per-minute", 0);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (xpPerMinute > 0) battlePass.addXp(p, xpPerMinute);
            challenges.track(p, ObjectiveType.PLAY_TIME_MINUTES, "ANY", 1);
        }
    }
}
