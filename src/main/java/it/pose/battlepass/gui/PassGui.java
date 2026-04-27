package it.pose.battlepass.gui;

import it.pose.battlepass.config.GuiConfig;
import it.pose.battlepass.config.PassConfig;
import it.pose.battlepass.model.PlayerProgress;
import it.pose.battlepass.model.Reward;
import it.pose.battlepass.model.Tier;
import it.pose.battlepass.model.Track;
import it.pose.battlepass.service.BattlePassService;
import it.pose.battlepass.gui.IconTemplate;
import it.pose.battlepass.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PassGui {

    private final BattlePassService battlePass;
    private final GuiConfig guiConfig;

    public PassGui(BattlePassService battlePass, GuiConfig guiConfig) {
        this.battlePass = battlePass;
        this.guiConfig = guiConfig;
    }

    public void open(Player player, int page) {
        GuiConfig.PassSection cfg = guiConfig.pass();
        PassConfig pass = battlePass.passConfig();
        PlayerProgress progress = battlePass.loadOrCreate(player.getUniqueId());

        List<Integer> tierNumbers = new ArrayList<>(pass.tiers().keySet());
        int totalPages = Math.max(1, (int) Math.ceil(tierNumbers.size() / (double) cfg.tiersPerPage()));
        page = Math.max(0, Math.min(page, totalPages - 1));

        int currentTier = progress.currentTier(pass.xpPerTier());
        Map<String, String> base = basePlaceholders(player, progress, pass, page, totalPages, currentTier);

        GuiHolder holder = new GuiHolder(GuiHolder.Kind.PASS, page);
        Inventory inv = Bukkit.createInventory(holder, cfg.size(), TextUtil.color(applyAll(cfg.title(), base)));
        holder.setInventory(inv);

        if (cfg.filler().enabled()) {
            ItemStack filler = new ItemBuilder(cfg.filler().material()).name(cfg.filler().name()).build();
            for (int s : cfg.filler().slots()) setSafe(inv, s, filler);
        }

        int columns = cfg.tiersPerPage();
        for (int col = 0; col < columns; col++) {
            int idx = page * columns + col;
            if (idx >= tierNumbers.size()) break;
            int tierNum = tierNumbers.get(idx);
            Tier tier = pass.tier(tierNum);

            Map<String, String> tierPh = new HashMap<>(base);
            tierPh.put("tier", String.valueOf(tierNum));
            tierPh.put("current_tier", String.valueOf(currentTier));

            String progressionState = progressionState(tierNum, currentTier);

            setSafe(inv, slotAt(cfg.tierIndicatorSlots(), col),
                    renderProgressionIcon(cfg.tierIndicator(), progressionState, tierPh));
            setSafe(inv, slotAt(cfg.tierLabelSlots(), col),
                    renderProgressionIcon(cfg.tierLabel(), progressionState, tierPh));
            setSafe(inv, slotAt(cfg.freeRewardSlots(), col),
                    renderReward(cfg, Track.FREE, tier, progress, currentTier, player, tierPh));
            setSafe(inv, slotAt(cfg.premiumRewardSlots(), col),
                    renderReward(cfg, Track.PREMIUM, tier, progress, currentTier, player, tierPh));
        }

        renderButton(inv, cfg.button("previous-page"), base, page > 0);
        renderButton(inv, cfg.button("next-page"), base, page < totalPages - 1);
        renderButton(inv, cfg.button("info"), base, true);

        player.openInventory(inv);
    }

    public void handleClick(Player player, int slot, int page) {
        GuiConfig.PassSection cfg = guiConfig.pass();
        GuiConfig.ButtonDef prev = cfg.button("previous-page");
        GuiConfig.ButtonDef next = cfg.button("next-page");
        if (prev != null && slot == prev.slot()) { open(player, page - 1); return; }
        if (next != null && slot == next.slot()) { open(player, page + 1); return; }

        int freeIdx = cfg.freeRewardSlots().indexOf(slot);
        int premiumIdx = cfg.premiumRewardSlots().indexOf(slot);
        Track track;
        int col;
        if (freeIdx >= 0) { track = Track.FREE; col = freeIdx; }
        else if (premiumIdx >= 0) { track = Track.PREMIUM; col = premiumIdx; }
        else return;

        List<Integer> tierNumbers = new ArrayList<>(battlePass.passConfig().tiers().keySet());
        int idx = page * cfg.tiersPerPage() + col;
        if (idx < 0 || idx >= tierNumbers.size()) return;

        battlePass.claim(player, tierNumbers.get(idx), track);
        open(player, page);
    }

    private Map<String, String> basePlaceholders(Player player, PlayerProgress progress, PassConfig pass,
                                                 int page, int totalPages, int currentTier) {
        int per = pass.xpPerTier();
        Map<String, String> map = new HashMap<>();
        map.put("season_id", pass.season().id());
        map.put("season_name", pass.season().displayName());
        map.put("player", player.getName());
        map.put("page", String.valueOf(page + 1));
        map.put("pages", String.valueOf(totalPages));
        map.put("tier", String.valueOf(currentTier));
        map.put("max_tier", String.valueOf(pass.maxTier()));
        map.put("xp", String.valueOf(progress.xp()));
        map.put("xp_into", String.valueOf(progress.xpIntoTier(per)));
        map.put("xp_per_tier", String.valueOf(per));
        map.put("xp_to_next", String.valueOf(per - progress.xpIntoTier(per)));
        map.put("premium", progress.isPremium() ? "yes" : "no");
        return map;
    }

    private String progressionState(int tier, int currentTier) {
        if (tier < currentTier) return "completed";
        if (tier == currentTier) return "current";
        return "upcoming";
    }

    private ItemStack renderProgressionIcon(Map<String, IconTemplate> icons, String state,
                                            Map<String, String> placeholders) {
        if (icons.isEmpty()) return null;
        IconTemplate template = icons.get(state);
        if (template == null) {
            template = icons.get(state.equals("upcoming") ? "locked" : "unlocked");
        }
        if (template == null) template = icons.values().iterator().next();
        return template.render(placeholders);
    }

    private ItemStack renderReward(GuiConfig.PassSection cfg, Track track, Tier tier,
                                   PlayerProgress progress, int currentTier, Player viewer,
                                   Map<String, String> placeholders) {
        Reward reward = tier.reward(track);
        boolean unlocked = tier.number() <= currentTier;
        boolean claimed = progress.hasClaimed(tier.number(), track);
        boolean premiumAccess = battlePass.canAccessPremium(viewer, progress);

        String state;
        if (reward.isEmpty()) state = "empty";
        else if (claimed) state = "claimed";
        else if (!unlocked) state = "locked";
        else if (track == Track.PREMIUM && !premiumAccess) state = "premium-locked";
        else state = "available";

        Map<String, IconTemplate> icons = (track == Track.PREMIUM) ? cfg.premiumReward() : cfg.freeReward();
        if (icons.isEmpty()) return null;

        IconTemplate template = icons.get(state);
        if (template == null) template = icons.get("available");
        if (template == null) template = icons.values().iterator().next();

        Map<String, String> ph = new HashMap<>(placeholders);
        ph.put("track", track.name().toLowerCase());

        Map<String, List<String>> lists = new HashMap<>();
        List<String> rewardLines = new ArrayList<>();
        for (String c : reward.commands()) rewardLines.add("§8• §7" + c);
        lists.put("rewards", rewardLines);

        return template.render(ph, lists);
    }

    private void renderButton(Inventory inv, GuiConfig.ButtonDef def, Map<String, String> placeholders,
                              boolean visible) {
        if (def == null || def.slot() < 0 || !visible) return;
        setSafe(inv, def.slot(), def.icon().render(placeholders));
    }

    private int slotAt(List<Integer> list, int index) {
        if (list == null || index < 0 || index >= list.size()) return -1;
        return list.get(index);
    }

    private void setSafe(Inventory inv, int slot, ItemStack item) {
        if (slot < 0 || slot >= inv.getSize() || item == null) return;
        inv.setItem(slot, item);
    }

    private static String applyAll(String input, Map<String, String> placeholders) {
        if (input == null) return "";
        String out = input;
        for (Map.Entry<String, String> e : placeholders.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        return out;
    }
}
