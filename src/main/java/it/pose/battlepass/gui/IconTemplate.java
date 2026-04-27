package it.pose.battlepass.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class IconTemplate {

    private final Material material;
    private final String name;
    private final List<String> lore;
    private final Integer customModelData;
    private final boolean glow;

    public IconTemplate(Material material, String name, List<String> lore,
                        Integer customModelData, boolean glow) {
        this.material = material == null ? Material.STONE : material;
        this.name = name == null ? "" : name;
        this.lore = lore == null ? List.of() : List.copyOf(lore);
        this.customModelData = customModelData;
        this.glow = glow;
    }

    public static IconTemplate fromSection(ConfigurationSection section, IconTemplate fallback) {
        if (section == null) return fallback;
        Material mat = parseMaterial(section.getString("material"), fallback != null ? fallback.material : Material.STONE);
        String name = section.getString("name", fallback != null ? fallback.name : "");
        List<String> lore = section.isList("lore") ? section.getStringList("lore")
                : (fallback != null ? fallback.lore : List.of());
        Integer cmd = section.contains("custom-model-data") ? section.getInt("custom-model-data") : null;
        boolean glow = section.getBoolean("glow", fallback != null && fallback.glow);
        return new IconTemplate(mat, name, lore, cmd, glow);
    }

    public static Material parseMaterial(String raw, Material fallback) {
        if (raw == null) return fallback;
        Material mat = Material.matchMaterial(raw.toUpperCase(Locale.ROOT));
        return mat != null ? mat : fallback;
    }

    public ItemStack render(Map<String, String> placeholders) {
        return render(placeholders, Map.of());
    }

    public ItemStack render(Map<String, String> placeholders, Map<String, List<String>> listPlaceholders) {
        List<String> rendered = new ArrayList<>(lore.size());
        for (String line : lore) {
            String key = listKey(line);
            if (key != null && listPlaceholders.containsKey(key)) {
                List<String> expanded = listPlaceholders.get(key);
                if (expanded.isEmpty()) continue;
                for (String s : expanded) rendered.add(applyScalar(s, placeholders));
            } else {
                rendered.add(applyScalar(line, placeholders));
            }
        }
        return new ItemBuilder(material)
                .name(applyScalar(name, placeholders))
                .lore(rendered)
                .customModelData(customModelData)
                .glow(glow)
                .hideAttributes()
                .build();
    }

    private static String listKey(String line) {
        String trimmed = line.trim();
        if (trimmed.length() < 3 || trimmed.charAt(0) != '{' || trimmed.charAt(trimmed.length() - 1) != '}') return null;
        return trimmed.substring(1, trimmed.length() - 1);
    }

    private static String applyScalar(String input, Map<String, String> placeholders) {
        if (input == null || input.isEmpty() || placeholders == null || placeholders.isEmpty()) return input;
        String out = input;
        for (Map.Entry<String, String> e : placeholders.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        return out;
    }
}
