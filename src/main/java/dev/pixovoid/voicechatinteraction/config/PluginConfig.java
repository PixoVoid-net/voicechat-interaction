package dev.pixovoid.voicechatinteraction.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.logging.Logger;

public record PluginConfig(
        boolean enableGroupVoice,
        boolean enableWhisperVoice,
        boolean enableSneakVoice,
        int activationDbThreshold,
        boolean toggleDefaultState,
        int activationCooldownTicks
) {

    public static PluginConfig from(FileConfiguration config, Logger logger) {
        return new PluginConfig(
                config.getBoolean("enable_group_voice", false),
                config.getBoolean("enable_whisper_voice", false),
                config.getBoolean("enable_sneak_voice", false),
                validateThreshold(config.getInt("activation_db_threshold", -50), logger),
                config.getBoolean("toggle_default_state", true),
                validateCooldown(config.getInt("activation_cooldown_ticks", 20), logger)
        );
    }

    private static int validateThreshold(int value, Logger logger) {
        if (value >= -127 && value <= 0) {
            return value;
        }
        logger.warning("Invalid activation_db_threshold '" + value + "'. Using -50 dBFS.");
        return -50;
    }

    private static int validateCooldown(int value, Logger logger) {
        if (value >= 0 && value <= 12000) {
            return value;
        }
        logger.warning("Invalid activation_cooldown_ticks '" + value + "'. Expected 0..12000. Using 20.");
        return 20;
    }
}
