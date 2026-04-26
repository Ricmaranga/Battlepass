package com.battlepass.gui;

import com.battlepass.model.Challenge;
import com.battlepass.model.ChallengeProgress;
import com.battlepass.service.ChallengeService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ChallengesGui {

    private static final int BAR_SEGMENTS = 20;

    private final ChallengeService challenges;

    public ChallengesGui(ChallengeService challenges) {
        this.challenges = challenges;
    }

    public void open(Player player) {
        GuiHolder holder = new GuiHolder(GuiHolder.Kind.CHALLENGES, 0);
        Inventory inv = Bukkit.createInventory(holder, 27, "§8Battle Pass Challenges");
        holder.setInventory(inv);

        Map<String, ChallengeProgress> progress = challenges.progressFor(player.getUniqueId());
        Map<String, Challenge> all = challenges.all();

        int slot = 0;
        for (Challenge c : all.values()) {
            if (slot >= 27) break;
            ChallengeProgress p = progress.get(c.id());
            inv.setItem(slot++, render(c, p));
        }

        player.openInventory(inv);
    }

    private ItemStack render(Challenge c, ChallengeProgress p) {
        int current = p == null ? 0 : p.progress();
        boolean done = p != null && p.completed();

        Material mat = switch (c.period()) {
            case DAILY -> done ? Material.LIME_CONCRETE : Material.YELLOW_CONCRETE;
            case WEEKLY -> done ? Material.LIME_CONCRETE : Material.LIGHT_BLUE_CONCRETE;
            case SEASON -> done ? Material.LIME_CONCRETE : Material.MAGENTA_CONCRETE;
        };

        List<String> lore = new ArrayList<>();
        lore.add("§7" + c.description());
        lore.add("");
        lore.add("§7Period: §f" + c.period().name().toLowerCase());
        lore.add("§7Reward: §b+" + c.xp() + " XP");
        lore.add("");
        lore.add(progressBar(current, c.amount()));
        lore.add("§7Progress: §f" + current + "§8/§f" + c.amount());
        if (done) lore.add("§aCompleted");

        return new ItemBuilder(mat).name(c.name()).lore(lore).hideAttributes().build();
    }

    private String progressBar(int current, int goal) {
        int filled = goal <= 0 ? BAR_SEGMENTS : Math.min(BAR_SEGMENTS, (current * BAR_SEGMENTS) / goal);
        StringBuilder sb = new StringBuilder("§8[");
        for (int i = 0; i < BAR_SEGMENTS; i++) {
            sb.append(i < filled ? "§a|" : "§7|");
        }
        sb.append("§8]");
        return sb.toString();
    }
}
