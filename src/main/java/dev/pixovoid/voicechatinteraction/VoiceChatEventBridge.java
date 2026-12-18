package dev.pixovoid.voicechatinteraction;

import de.maxhenkel.voicechat.api.ServerPlayer;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import dev.pixovoid.voicechatinteraction.util.SoundAnalyzer;
import org.bukkit.Bukkit;
import org.bukkit.GameEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public final class VoiceChatEventBridge implements VoicechatPlugin, Listener {

    private final VoiceChatInteractionPlugin plugin;
    private final ConcurrentHashMap<UUID, Long> lastTriggerNanos = new ConcurrentHashMap<>();
    private volatile boolean active = true;

    public VoiceChatEventBridge(VoiceChatInteractionPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public String getPluginId() {
        return "pixovoid_voicechat_interaction";
    }

    @Override
    public void initialize(de.maxhenkel.voicechat.api.VoicechatApi api) {
        // No API initialization is required.
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, this::onVoiceChatServerStarted);
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
    }

    private void onVoiceChatServerStarted(VoicechatServerStartedEvent event) {
        if (active) {
            plugin.getLogger().info("Simple Voice Chat server is ready.");
        }
    }

    private void onMicrophonePacket(MicrophonePacketEvent event) {
        if (!active) {
            return;
        }

        VoicechatConnection connection = event.getSenderConnection();
        if (connection == null) {
            return;
        }

        PluginConfigSnapshot config = PluginConfigSnapshot.from(plugin.pluginConfig());
        if (!config.enableGroupVoice() && connection.isInGroup()) {
            return;
        }

        MicrophonePacket packet = (MicrophonePacket) event.getPacket();
        if (!config.enableWhisperVoice() && packet.isWhispering()) {
            return;
        }

        byte[] encodedAudio = packet.getOpusEncodedData();
        if (encodedAudio == null || encodedAudio.length == 0) {
            return;
        }

        ServerPlayer voicePlayer = connection.getPlayer();
        if (voicePlayer == null) {
            return;
        }

        Object bukkitHandle = voicePlayer.getPlayer();
        if (!(bukkitHandle instanceof Player player)) {
            return;
        }

        short[] pcmSamples = decode(event, encodedAudio);
        if (pcmSamples == null || SoundAnalyzer.computeDecibelLevel(pcmSamples) < config.activationDbThreshold()) {
            return;
        }

        UUID playerId = voicePlayer.getUuid();
        try {
            player.getScheduler().run(plugin, task -> processOnEntityScheduler(player, playerId, config), null);
        } catch (RuntimeException exception) {
            if (active) {
                plugin.getLogger().log(Level.FINE, "Could not schedule voice interaction for " + playerId, exception);
            }
        }
    }

    private short[] decode(MicrophonePacketEvent event, byte[] encodedAudio) {
        try {
            OpusDecoder decoder = event.getVoicechat().createDecoder();
            if (decoder == null) {
                return null;
            }
            decoder.resetState();
            return decoder.decode(encodedAudio);
        } catch (Exception exception) {
            plugin.getLogger().log(Level.FINEST, "Could not decode a microphone packet.", exception);
            return null;
        }
    }

    private void processOnEntityScheduler(Player player, UUID playerId, PluginConfigSnapshot config) {
        if (!active || !player.isOnline()) {
            return;
        }

        if (!config.enableSneakVoice() && player.isSneaking()) {
            return;
        }

        if (!isToggleEnabled(player)) {
            return;
        }

        long now = System.nanoTime();
        long cooldownNanos = TimeUnit.MILLISECONDS.toNanos(config.activationCooldownTicks() * 50L);
        Long previous = lastTriggerNanos.get(playerId);

        if (previous != null && now - previous < cooldownNanos) {
            return;
        }

        lastTriggerNanos.put(playerId, now);
        player.getWorld().sendGameEvent(
                player,
                GameEvent.EAT,
                player.getLocation().toVector()
        );
    }

    public boolean isToggleEnabled(Player player) {
        Byte storedValue = player.getPersistentDataContainer().get(
                plugin.toggleKey(),
                org.bukkit.persistence.PersistentDataType.BYTE
        );
        return storedValue == null ? plugin.pluginConfig().toggleDefaultState() : storedValue != 0;
    }

    public void setToggleEnabled(Player player, boolean enabled) {
        player.getPersistentDataContainer().set(
                plugin.toggleKey(),
                org.bukkit.persistence.PersistentDataType.BYTE,
                (byte) (enabled ? 1 : 0)
        );
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        lastTriggerNanos.remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        active = false;
        lastTriggerNanos.clear();
        org.bukkit.event.HandlerList.unregisterAll(this);
    }

    private record PluginConfigSnapshot(
            boolean enableGroupVoice,
            boolean enableWhisperVoice,
            boolean enableSneakVoice,
            int activationDbThreshold,
            boolean toggleDefaultState,
            int activationCooldownTicks
    ) {
        private static PluginConfigSnapshot from(dev.pixovoid.voicechatinteraction.config.PluginConfig config) {
            return new PluginConfigSnapshot(
                    config.enableGroupVoice(),
                    config.enableWhisperVoice(),
                    config.enableSneakVoice(),
                    config.activationDbThreshold(),
                    config.toggleDefaultState(),
                    config.activationCooldownTicks()
            );
        }
    }
}
