package it.pose.battlepass.listener;

import it.pose.battlepass.model.ObjectiveType;
import it.pose.battlepass.service.ChallengeService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;

public class ObjectiveListener implements Listener {

    private final ChallengeService challenges;

    public ObjectiveListener(ChallengeService challenges) {
        this.challenges = challenges;
    }

    @EventHandler
    public void onKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        challenges.track(killer, ObjectiveType.KILL_ENTITY, event.getEntityType().name(), 1);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        challenges.track(event.getPlayer(), ObjectiveType.BREAK_BLOCK,
                event.getBlock().getType().name(), 1);
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        challenges.track(event.getPlayer(), ObjectiveType.PLACE_BLOCK,
                event.getBlock().getType().name(), 1);
    }

    @EventHandler
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        challenges.track(event.getPlayer(), ObjectiveType.FISH_CAUGHT, "ANY", 1);
    }

    @EventHandler
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack result = event.getRecipe().getResult();
        int amount = result.getAmount();
        challenges.track(player, ObjectiveType.CRAFT_ITEM, result.getType().name(), amount);
    }
}
