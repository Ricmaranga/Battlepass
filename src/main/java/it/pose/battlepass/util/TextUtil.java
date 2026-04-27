package it.pose.battlepass.util;

import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.List;

public final class TextUtil {

    private TextUtil() {}

    public static String color(String input) {
        if (input == null) return "";
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    public static List<String> color(List<String> input) {
        if (input == null) return List.of();
        List<String> out = new ArrayList<>(input.size());
        for (String s : input) out.add(color(s));
        return out;
    }
}
