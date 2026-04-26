package com.battlepass.gui;

import com.battlepass.config.PassConfig;
import com.battlepass.model.PlayerProgress;
import com.battlepass.model.Reward;
import com.battlepass.model.Tier;
import com.battlepass.model.Track;
import com.battlepass.service.BattlePassService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class PassGui {

    public static final int TIERS_PER_PAGE = 9;

    private final BattlePassService battlePass;

    public PassGui(BattlePassService battlePass) {
        this.battlePass = battlePass;
    }

    public void open(Player player, int page) {
        PassConfig cfg = battlePass.passConfig();
        List<Integer> tierNumbers = new ArrayList<>(cfg.tiers().keySet());
        int totalPages = Math.max(1, (int) Math.ceil(tierNumbers.size() / (double) TIERS_PER_PAGE));
        page = Math.max(0, Math.min(page, totalPages - 1));

        GuiHolder holder = new GuiHolder(GuiHolder.Kind.PASS, page);
        Inventory inv = Bukkit.createInventory(holder, 54,
                "§8" + cfg.season().displayName() + " §7(Page " + (page + 1) + "/" + totalPages + ")");
        holder.setInventory(inv);

        PlayerProgress progress = battlePass.loadOrCreate(player.getUniqueId());
        int currentTier = progress.currentTier(cfg.xpPerTier());

        ItemStack divider = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        for (int i = 0; i < 9; i++) inv.setItem(36 + i, divider);

        for (int col = 0; col < TIERS_PER_PAGE; col++) {
            int idx = page * TIERS_PER_PAGE + col;
            if (idx >= tierNumbers.size()) break;
            int tierNum = tierNumbers.get(idx);
            Tier tier = cfg.tier(tierNum);

            inv.setItem(col, tierIcon(tierNum, currentTier));
            inv.setItem(9 + col, rewardIcon(tier, Track.FREE, progress, currentTier));
            inv.setItem(18 + col, trackLabel(Track.FREE));
            inv.setItem(27 + col, rewardIcon(tier, Track.PREMIUM, progress, currentTier));
        }

        inv.setItem(45, navButton(Material.ARROW, "§ePrevious page", page > 0));
        inv.setItem(49, infoIcon(player, progress, cfg));
        inv.setItem(53, navButton(Material.ARROW, "§eNext page", page < totalPages - 1));

        player.openInventory(inv);
    }

    public void handleClick(Player player, int slot, int page) {
        if (slot == 45) { open(player, page - 1); return; }
        if (slot == 53) { open(player, page + 1); return; }
        if (slot == 49) return;

        PassConfig cfg = battlePass.passConfig();
        List<Integer> tierNumbers = new ArrayList<>(cfg.tiers().keySet());

        int col = slot % 9;
        int row = slot / 9;
        if (row != 1 && row != 3) return;

        int idx = page * TIERS_PER_PAGE + col;
        if (idx < 0 || idx >= tierNumbers.size()) return;

        Track track = (row == 1) ? Track.FREE : Track.PREMIUM;
        int tier = tierNumbers.get(idx);
        battlePass.claim(player, tier, track);
        open(player, page);
    }

    private ItemStack tierIcon(int tier, int current) {
        Material mat = (tier <= current) ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE;
        return new ItemBuilder(mat).name("§eTier " + tier)
                .lore(List.of(tier <= current ? "§aUnlocked" : "§cLocked"))
                .build();
    }

    private ItemStack rewardIcon(Tier tier, Track track, PlayerProgress progress, int currentTier) {
        Reward reward = tier.reward(track);
        boolean unlocked = tier.number() <= currentTier;
        boolean claimed = progress.hasClaimed(tier.number(), track);
        boolean empty = reward.isEmpty();

        Material mat;
        if (empty) mat = Material.BARRIER;
        else if (claimed) mat = Material.LIME_DYE;
        else if (!unlocked) mat = Material.GRAY_DYE;
        else mat = (track == Track.PREMIUM) ? Material.GOLD_INGOT : Material.PAPER;

        List<String> lore = new ArrayList<>();
        if (empty) lore.add("§7No reward");
        else for (String c : reward.commands()) lore.add("§8• §7" + c);
        lore.add("");
        if (empty) lore.add("§8(empty)");
        else if (claimed) lore.add("§aAlready claimed");
        else if (!unlocked) lore.add("§cReach tier " + tier.number() + " to unlock");
        else if (track == Track.PREMIUM && !progress.isPremium()) lore.add("§ePremium track required");
        else lore.add("§aClick to claim");

        return new ItemBuilder(mat)
                .name((track == Track.PREMIUM ? "§6Premium" : "§aFree") + " §7• §fTier " + tier.number())
                .lore(lore)
                .hideAttributes()
                .build();
    }

    private ItemStack trackLabel(Track track) {
        Material mat = track == Track.PREMIUM ? Material.GOLD_BLOCK : Material.IRON_BLOCK;
        return new ItemBuilder(mat).name(track == Track.PREMIUM ? "§6Premium track" : "§aFree track").build();
    }

    private ItemStack navButton(Material mat, String name, boolean enabled) {
        return new ItemBuilder(enabled ? mat : Material.GRAY_STAINED_GLASS_PANE)
                .name(enabled ? name : "§7—")
                .build();
    }

    private ItemStack infoIcon(Player player, PlayerProgress progress, PassConfig cfg) {
        int tier = progress.currentTier(cfg.xpPerTier());
        int into = progress.xpIntoTier(cfg.xpPerTier());
        return new ItemBuilder(Material.NETHER_STAR)
                .name("§e" + cfg.season().displayName())
                .lore(List.of(
                        "§7Player: §f" + player.getName(),
                        "§7Tier: §f" + tier + "§8/§f" + cfg.maxTier(),
                        "§7XP: §f" + into + "§8/§f" + cfg.xpPerTier(),
                        "§7Premium: §f" + (progress.isPremium() ? "yes" : "no")
                ))
                .build();
    }
}
