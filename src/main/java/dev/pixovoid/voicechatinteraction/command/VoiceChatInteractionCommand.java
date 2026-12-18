package dev.pixovoid.voicechatinteraction.command;

import dev.pixovoid.voicechatinteraction.VoiceChatEventBridge;
import dev.pixovoid.voicechatinteraction.VoiceChatInteractionPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class VoiceChatInteractionCommand implements CommandExecutor, TabCompleter {

    private final VoiceChatInteractionPlugin plugin;

    public VoiceChatInteractionCommand(VoiceChatInteractionPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(plugin.messages().get("usage"));
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "toggle" -> handleToggle(sender, args);
            case "reload" -> handleReload(sender);
            default -> sender.sendMessage(plugin.messages().get("unknown_command"));
        }
        return true;
    }

    private void handleToggle(CommandSender sender, String[] args) {
        VoiceChatEventBridge bridge = plugin.eventBridge();
        if (bridge == null) {
            sender.sendMessage(plugin.messages().get("bridge_not_loaded"));
            return;
        }

        if (args.length == 1) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.messages().get("only_players"));
                return;
            }
            if (!sender.hasPermission("voicechat_interaction.command")) {
                sender.sendMessage(plugin.messages().get("no_permission_self"));
                return;
            }
            togglePlayer(sender, player, bridge, "toggle_self");
            return;
        }

        if (args.length == 2) {
            if (!sender.hasPermission("voicechat_interaction.command.others")) {
                sender.sendMessage(plugin.messages().get("no_permission_others"));
                return;
            }

            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(plugin.messages().get("player_not_found", Map.of("player", args[1])));
                return;
            }
            togglePlayer(sender, target, bridge, "toggle_other");
            return;
        }

        sender.sendMessage(plugin.messages().get("usage"));
    }

    private void togglePlayer(
            CommandSender sender,
            Player target,
            VoiceChatEventBridge bridge,
            String messageKey
    ) {
        boolean enabled = !bridge.isToggleEnabled(target);
        bridge.setToggleEnabled(target, enabled);

        String state = plugin.messages().get(enabled ? "enabled" : "disabled");
        if (messageKey.equals("toggle_self")) {
            target.sendMessage(plugin.messages().get(messageKey, Map.of("state", state)));
        } else {
            target.sendMessage(plugin.messages().get(
                    messageKey,
                    Map.of("state", state, "sender", sender.getName())
            ));
            sender.sendMessage(plugin.messages().get(
                    "toggle_other",
                    Map.of("state", state, "sender", sender.getName())
            ));
        }
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("voicechat_interaction.command.reload")) {
            sender.sendMessage(plugin.messages().get("no_permission_reload"));
            return;
        }

        try {
            plugin.reloadPluginData();
            sender.sendMessage(plugin.messages().get("reload_success"));
        } catch (RuntimeException exception) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Could not reload plugin data.", exception);
            sender.sendMessage(plugin.messages().get("reload_failed"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("toggle", "reload").stream()
                    .filter(value -> value.startsWith(prefix))
                    .filter(value -> !value.equals("reload")
                            || sender.hasPermission("voicechat_interaction.command.reload"))
                    .toList();
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase("toggle")
                && sender.hasPermission("voicechat_interaction.command.others")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .sorted()
                    .toList();
        }

        return List.of();
    }
}
