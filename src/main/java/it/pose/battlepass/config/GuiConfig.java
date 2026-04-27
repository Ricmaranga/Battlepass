package it.pose.battlepass.config;

import it.pose.battlepass.gui.IconTemplate;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GuiConfig {

    private final File file;

    private PassSection pass = PassSection.empty();
    private ChallengeSection challenges = ChallengeSection.empty();

    public GuiConfig(File file) {
        this.file = file;
    }

    public void load() {
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        pass = loadPass(cfg.getConfigurationSection("pass"));
        challenges = loadChallenges(cfg.getConfigurationSection("challenges"));
    }

    public PassSection pass() { return pass; }
    public ChallengeSection challenges() { return challenges; }

    private PassSection loadPass(ConfigurationSection s) {
        if (s == null) return PassSection.empty();

        String title = s.getString("title", "&8Battle Pass");
        int size = clampInventorySize(s.getInt("size", 54));
        int tiersPerPage = Math.max(1, Math.min(9, s.getInt("tiers-per-page", 9)));

        ConfigurationSection slotsSec = s.getConfigurationSection("slots");
        List<Integer> tierSlots = readSlotList(slotsSec, "tier-indicator");
        List<Integer> freeSlots = readSlotList(slotsSec, "free-reward");
        List<Integer> premiumSlots = readSlotList(slotsSec, "premium-reward");
        List<Integer> labelSlots = readSlotList(slotsSec, "tier-label");

        Filler filler = readFiller(s.getConfigurationSection("filler"));

        Map<String, ButtonDef> buttons = new HashMap<>();
        ConfigurationSection bs = s.getConfigurationSection("buttons");
        if (bs != null) {
            for (String key : bs.getKeys(false)) {
                ConfigurationSection bd = bs.getConfigurationSection(key);
                if (bd == null) continue;
                int slot = bd.getInt("slot", -1);
                IconTemplate icon = IconTemplate.fromSection(bd, null);
                buttons.put(key, new ButtonDef(slot, icon));
            }
        }

        Map<String, IconTemplate> tierIcons = readStates(s.getConfigurationSection("tier-indicator"));
        Map<String, IconTemplate> labelIcons = readStates(s.getConfigurationSection("tier-label"));
        Map<String, IconTemplate> freeIcons = readStates(s.getConfigurationSection("free-reward"));
        Map<String, IconTemplate> premiumIcons = readStates(s.getConfigurationSection("premium-reward"));

        return new PassSection(title, size, tiersPerPage, tierSlots, freeSlots, premiumSlots,
                labelSlots, filler, buttons, tierIcons, labelIcons, freeIcons, premiumIcons);
    }

    private ChallengeSection loadChallenges(ConfigurationSection s) {
        if (s == null) return ChallengeSection.empty();

        String title = s.getString("title", "&8Battle Pass Challenges");
        int size = clampInventorySize(s.getInt("size", 27));
        List<Integer> slots = s.getIntegerList("slots");
        Filler filler = readFiller(s.getConfigurationSection("filler"));

        ProgressBar bar = ProgressBar.from(s.getConfigurationSection("progress-bar"));
        Map<String, IconTemplate> icons = readStates(s.getConfigurationSection("challenge"));

        return new ChallengeSection(title, size, slots, filler, bar, icons);
    }

    private Map<String, IconTemplate> readStates(ConfigurationSection section) {
        Map<String, IconTemplate> map = new HashMap<>();
        if (section == null) return map;
        for (String key : section.getKeys(false)) {
            ConfigurationSection child = section.getConfigurationSection(key);
            if (child == null) continue;
            map.put(key.toLowerCase(Locale.ROOT), IconTemplate.fromSection(child, null));
        }
        return map;
    }

    private List<Integer> readSlotList(ConfigurationSection section, String key) {
        if (section == null) return List.of();
        List<Integer> list = section.getIntegerList(key);
        return list == null ? List.of() : list;
    }

    private Filler readFiller(ConfigurationSection section) {
        if (section == null || !section.getBoolean("enabled", false)) {
            return new Filler(false, Material.AIR, " ", List.of());
        }
        Material mat = IconTemplate.parseMaterial(section.getString("material"), Material.GRAY_STAINED_GLASS_PANE);
        String name = section.getString("name", " ");
        List<Integer> slots = section.getIntegerList("slots");
        return new Filler(true, mat, name, slots == null ? List.of() : slots);
    }

    private int clampInventorySize(int size) {
        int rounded = Math.max(9, Math.min(54, size));
        return (rounded / 9) * 9;
    }

    public record PassSection(
            String title,
            int size,
            int tiersPerPage,
            List<Integer> tierIndicatorSlots,
            List<Integer> freeRewardSlots,
            List<Integer> premiumRewardSlots,
            List<Integer> tierLabelSlots,
            Filler filler,
            Map<String, ButtonDef> buttons,
            Map<String, IconTemplate> tierIndicator,
            Map<String, IconTemplate> tierLabel,
            Map<String, IconTemplate> freeReward,
            Map<String, IconTemplate> premiumReward
    ) {
        public static PassSection empty() {
            return new PassSection("&8Battle Pass", 54, 9,
                    List.of(), List.of(), List.of(), List.of(),
                    new Filler(false, Material.AIR, " ", List.of()),
                    Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
        }

        public ButtonDef button(String key) { return buttons.get(key); }

        public IconTemplate tierIcon(String state) { return tierIndicator.get(state); }
        public IconTemplate tierLabelIcon(String state) { return tierLabel.get(state); }
        public IconTemplate freeIcon(String state) { return freeReward.get(state); }
        public IconTemplate premiumIcon(String state) { return premiumReward.get(state); }
    }

    public record ChallengeSection(
            String title,
            int size,
            List<Integer> slots,
            Filler filler,
            ProgressBar progressBar,
            Map<String, IconTemplate> icons
    ) {
        public static ChallengeSection empty() {
            return new ChallengeSection("&8Battle Pass Challenges", 27, List.of(),
                    new Filler(false, Material.AIR, " ", List.of()),
                    new ProgressBar(20, "&a|", "&7|", "&8[", "&8]"),
                    Map.of());
        }

        public IconTemplate icon(String state) { return icons.get(state); }
    }

    public record Filler(boolean enabled, Material material, String name, List<Integer> slots) {}

    public record ButtonDef(int slot, IconTemplate icon) {}

    public record ProgressBar(int length, String filled, String empty, String prefix, String suffix) {
        public static ProgressBar from(ConfigurationSection section) {
            if (section == null) return new ProgressBar(20, "&a|", "&7|", "&8[", "&8]");
            int length = Math.max(1, Math.min(64, section.getInt("length", 20)));
            String filled = section.getString("filled", "&a|");
            String empty = section.getString("empty", "&7|");
            String prefix = section.getString("prefix", "&8[");
            String suffix = section.getString("suffix", "&8]");
            return new ProgressBar(length, filled, empty, prefix, suffix);
        }

        public String render(int progress, int goal) {
            int filledCount = goal <= 0 ? length : Math.min(length, (progress * length) / goal);
            StringBuilder sb = new StringBuilder(prefix);
            for (int i = 0; i < length; i++) sb.append(i < filledCount ? filled : empty);
            sb.append(suffix);
            return sb.toString();
        }
    }
}
