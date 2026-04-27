package it.pose.battlepass.config;

import it.pose.battlepass.util.TextUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.Map;

public class Messages {

    private final Map<String, String> messages = new HashMap<>();
    private String prefix = "";

    public void load(ConfigurationSection section) {
        messages.clear();
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            messages.put(key, section.getString(key, ""));
        }
        prefix = TextUtil.color(messages.getOrDefault("prefix", ""));
    }

    public String raw(String key) {
        return TextUtil.color(messages.getOrDefault(key, key));
    }

    public String format(String key, Map<String, String> placeholders) {
        String msg = messages.getOrDefault(key, key);
        if (placeholders != null) {
            for (Map.Entry<String, String> e : placeholders.entrySet()) {
                msg = msg.replace("{" + e.getKey() + "}", e.getValue());
            }
        }
        return TextUtil.color(msg);
    }

    public void send(CommandSender to, String key) {
        send(to, key, null);
    }

    public void send(CommandSender to, String key, Map<String, String> placeholders) {
        to.sendMessage(prefix + format(key, placeholders));
    }

    public String prefix() {
        return prefix;
    }
}
