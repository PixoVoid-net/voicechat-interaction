package dev.pixovoid.voicechatinteraction.message;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class MessageProvider {

    private final Map<String, String> messages;

    public MessageProvider(Plugin plugin) {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        Map<String, String> loaded = new HashMap<>();

        for (String key : yaml.getKeys(false)) {
            loaded.put(key, yaml.getString(key, key));
        }

        this.messages = Collections.unmodifiableMap(loaded);
    }

    public String get(String key) {
        return color(messages.getOrDefault(key, key));
    }

    public String get(String key, Map<String, String> replacements) {
        String message = messages.getOrDefault(key, key);
        for (Map.Entry<String, String> replacement : replacements.entrySet()) {
            message = message.replace("{" + replacement.getKey() + "}", replacement.getValue());
        }
        return color(message);
    }

    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }
}
