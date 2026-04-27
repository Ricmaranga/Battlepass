package it.pose.battlepass.gui;

import it.pose.battlepass.config.GuiConfig;
import it.pose.battlepass.model.Challenge;
import it.pose.battlepass.model.ChallengeProgress;
import it.pose.battlepass.service.ChallengeService;
import it.pose.battlepass.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChallengesGui {

    private final ChallengeService challenges;
    private final GuiConfig guiConfig;

    public ChallengesGui(ChallengeService challenges, GuiConfig guiConfig) {
        this.challenges = challenges;
        this.guiConfig = guiConfig;
    }

    public void open(Player player) {
        GuiConfig.ChallengeSection cfg = guiConfig.challenges();

        GuiHolder holder = new GuiHolder(GuiHolder.Kind.CHALLENGES, 0);
        Inventory inv = Bukkit.createInventory(holder, cfg.size(), TextUtil.color(cfg.title()));
        holder.setInventory(inv);

        if (cfg.filler().enabled()) {
            ItemStack filler = new ItemBuilder(cfg.filler().material()).name(cfg.filler().name()).build();
            for (int s : cfg.filler().slots()) setSafe(inv, s, filler);
        }

        Map<String, ChallengeProgress> progress = challenges.progressFor(player.getUniqueId());
        Map<String, Challenge> all = challenges.all();
        List<Integer> slots = cfg.slots();

        int i = 0;
        for (Challenge c : all.values()) {
            if (i >= slots.size()) break;
            int slot = slots.get(i++);
            setSafe(inv, slot, render(c, progress.get(c.id()), cfg));
        }

        player.openInventory(inv);
    }

    private ItemStack render(Challenge c, ChallengeProgress p, GuiConfig.ChallengeSection cfg) {
        int current = p == null ? 0 : p.progress();
        boolean completed = p != null && p.completed();

        String state;
        if (completed) state = "completed";
        else state = c.period().name().toLowerCase(Locale.ROOT);

        IconTemplate template = cfg.icon(state);
        if (template == null) template = cfg.icon("daily");
        if (template == null) return null;

        int percent = c.amount() <= 0 ? 100 : Math.min(100, (current * 100) / c.amount());
        Map<String, String> ph = new HashMap<>();
        ph.put("name", c.name());
        ph.put("description", c.description());
        ph.put("period", c.period().name().toLowerCase(Locale.ROOT));
        ph.put("xp", String.valueOf(c.xp()));
        ph.put("progress", String.valueOf(current));
        ph.put("goal", String.valueOf(c.amount()));
        ph.put("percent", String.valueOf(percent));
        ph.put("progress_bar", cfg.progressBar().render(current, c.amount()));

        return template.render(ph);
    }

    private void setSafe(Inventory inv, int slot, ItemStack item) {
        if (slot < 0 || slot >= inv.getSize() || item == null) return;
        inv.setItem(slot, item);
    }
}
