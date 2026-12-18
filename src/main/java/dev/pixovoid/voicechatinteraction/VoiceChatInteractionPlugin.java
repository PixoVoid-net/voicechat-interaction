package dev.pixovoid.voicechatinteraction;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import dev.pixovoid.voicechatinteraction.command.VoiceChatInteractionCommand;
import dev.pixovoid.voicechatinteraction.config.PluginConfig;
import dev.pixovoid.voicechatinteraction.message.MessageProvider;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.logging.Level;

public final class VoiceChatInteractionPlugin extends JavaPlugin {

    private NamespacedKey toggleKey;
    private volatile PluginConfig pluginConfig;
    private volatile MessageProvider messages;
    private VoiceChatEventBridge eventBridge;

    @Override
    public void onEnable() {
        this.toggleKey = new NamespacedKey(this, "interaction_toggle");

        saveDefaultConfig();
        saveResourceIfMissing("messages.yml");
        reloadPluginData();

        registerCommand();
        registerVoiceChatIntegration();

        getLogger().info("PixoVoid VoiceChat Interaction enabled.");
    }

    @Override
    public void onDisable() {
        if (eventBridge != null) {
            eventBridge.shutdown();
            eventBridge = null;
        }
        getLogger().info("PixoVoid VoiceChat Interaction disabled.");
    }

    public PluginConfig pluginConfig() {
        return pluginConfig;
    }

    public MessageProvider messages() {
        return messages;
    }

    public NamespacedKey toggleKey() {
        return toggleKey;
    }

    public VoiceChatEventBridge eventBridge() {
        return eventBridge;
    }

    public void reloadPluginData() {
        reloadConfig();
        this.pluginConfig = PluginConfig.from(getConfig(), getLogger());
        this.messages = new MessageProvider(this);
    }

    private void saveResourceIfMissing(String resourceName) {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            throw new IllegalStateException("Could not create plugin data directory.");
        }
        if (!new java.io.File(getDataFolder(), resourceName).exists()) {
            saveResource(resourceName, false);
        }
    }

    private void registerCommand() {
        var command = Objects.requireNonNull(
                getCommand("voicechat_interaction"),
                "voicechat_interaction is missing from plugin.yml"
        );
        VoiceChatInteractionCommand handler = new VoiceChatInteractionCommand(this);
        command.setExecutor(handler);
        command.setTabCompleter(handler);
    }

    private void registerVoiceChatIntegration() {
        RegisteredServiceProvider<BukkitVoicechatService> registration =
                getServer().getServicesManager().getRegistration(BukkitVoicechatService.class);

        if (registration == null) {
            getLogger().severe("Simple Voice Chat service was not found. The plugin will be disabled.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        eventBridge = new VoiceChatEventBridge(this);
        try {
            registration.getProvider().registerPlugin(eventBridge);
            getLogger().info("Simple Voice Chat integration registered.");
        } catch (RuntimeException exception) {
            getLogger().log(Level.SEVERE, "Could not register the Simple Voice Chat integration.", exception);
            getServer().getPluginManager().disablePlugin(this);
        }
    }
}
