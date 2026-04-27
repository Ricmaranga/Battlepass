package it.pose.battlepass.listener;

import it.pose.battlepass.service.BattlePassService;
import it.pose.battlepass.service.ChallengeService;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public class PlayerLifecycleListener implements Listener {

    private final Plugin plugin;
    private final BattlePassService battlePass;
    private final ChallengeService challenges;

    public PlayerLifecycleListener(Plugin plugin, BattlePassService battlePass, ChallengeService challenges) {
        this.plugin = plugin;
        this.battlePass = battlePass;
        this.challenges = challenges;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            battlePass.loadOrCreate(event.getPlayer().getUniqueId());
            challenges.load(event.getPlayer().getUniqueId());
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        battlePass.unload(event.getPlayer().getUniqueId());
        challenges.unload(event.getPlayer().getUniqueId());
    }
}
