# PixoVoid.dev | VoiceChat Interaction

A Paper plugin that turns microphone activity received by [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) into Minecraft vibration events.

## Features

- Detects microphone volume from decoded Opus audio.
- Configurable RMS threshold in dBFS.
- Configurable per-player cooldown.
- Optional group and whisper packet filtering.
- Optional sneak-to-disable behavior.
- Per-player persistent toggle stored in the player's Persistent Data Container.
- Configurable default toggle state.
- Reloadable configuration and translations.
- Paper and Folia scheduling through the player's entity scheduler.
- No external runtime services, telemetry, or network requests.

## Requirements

- Paper 26.3 or newer, including 26.4.
- Java 25 or newer at runtime.
- Simple Voice Chat Bukkit/Paper plugin installed and enabled.
- Java 25 or newer to build. A local JDK 27 can be used; the project emits Java 25 bytecode.

The plugin is compiled against Paper 26.3 API and uses only API features shared with supported 26.3+ servers. The `api-version` in `plugin.yml` is deliberately set to 26.1.

## Build

```bash
mvn clean verify
```

The output JAR is:

```text
target/VoiceChat-Interaction-2.0.0.jar
```

Install that JAR and the Simple Voice Chat Bukkit/Paper plugin in the server's `plugins` directory. Restart the server after installing or updating either plugin.

## Commands

| Command | Description | Permission |
|---|---|---|
| `/vci toggle` | Toggle your own interaction | `voicechat_interaction.command` |
| `/vci toggle <player>` | Toggle another online player | `voicechat_interaction.command.others` |
| `/vci reload` | Reload config and messages | `voicechat_interaction.command.reload` |

The `voicechat_interaction` command is also available as an alias.

## Configuration

The plugin creates `plugins/VoiceChat-Interaction/config.yml` on first startup.

```yaml
# Process microphone packets from voice chat groups.
enable_group_voice: false

# Process whisper microphone packets.
enable_whisper_voice: false

# When false, sneaking players do not trigger vibration events.
enable_sneak_voice: false

# Minimum RMS audio level in dBFS. Valid range: -127 to 0.
# A value closer to zero is less sensitive.
activation_db_threshold: -50

# Initial toggle state for players without a stored preference.
toggle_default_state: true

# Minimum time between triggers per player, measured in server ticks.
activation_cooldown_ticks: 20
```

`messages.yml` is copied to the plugin directory and can be edited. Run `/vci reload` to apply changes.

## How it works

Simple Voice Chat supplies microphone packet events. The plugin decodes the Opus payload, calculates the RMS level of the resulting PCM samples, and compares the resulting dBFS value with the configured threshold.

When the threshold is met, the plugin schedules the Bukkit interaction on the speaking player's entity scheduler. It then emits the `minecraft:eat` game event at that player's location. Sculk sensors and other vibration listeners can react to that event.

The plugin does not record, save, transmit, or otherwise retain audio. Audio samples are processed in memory only for threshold detection.

## Folia notes

The microphone callback is not assumed to run on a Bukkit region thread. Entity state, persistent data, world access, location access, and game-event emission are performed in the speaking player's entity scheduler task. This avoids using the global Bukkit scheduler for player-bound work.

Folia compatibility is declared in `plugin.yml`. Real-world compatibility should still be tested against the exact Folia and Simple Voice Chat builds deployed by a server.

## Permissions

- `voicechat_interaction.command`: Toggle your own state.
- `voicechat_interaction.command.others`: Toggle another online player's state.
- `voicechat_interaction.command.reload`: Reload plugin configuration and messages.

All permissions default to operators.

## License

MIT. See [LICENSE](LICENSE).

Simple Voice Chat is a separate third-party project and is not included in this repository or distributed with this plugin. Its own license and terms apply.
