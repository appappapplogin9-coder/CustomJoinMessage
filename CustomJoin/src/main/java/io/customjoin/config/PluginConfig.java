package io.customjoin.config;

import io.customjoin.Kind;
import net.kyori.adventure.sound.Sound;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/** Типизированный доступ к config.yml. Значения читаются один раз при загрузке. */
public final class PluginConfig {

    /** Кто слышит звук. */
    public enum Audience {
        EVERYONE, SELF, RADIUS
    }

    /** Настройки сообщения — одинаковый набор для входа и для выхода. */
    public record MessageSettings(boolean enabled, String format, boolean overrideDefault, String defaultFormat) {
    }

    /** Настройки звука — одинаковый набор для входа и для выхода. */
    public record SoundSettings(boolean enabled, Audience audience, double radius,
                               Sound.Source category, long delayTicks) {
    }

    private final Logger logger;

    private long autosaveSeconds;
    private long rejoinCooldownSeconds;

    // Лимит символов и чёрный список общие: два разных лимита только путали бы игроков.
    private int maxLength;
    private int extendedLength;
    private List<String> blacklist;

    private MessageSettings joinMessage;
    private MessageSettings quitMessage;
    private SoundSettings joinSound;
    private SoundSettings quitSound;

    private long previewCooldownSeconds;

    public PluginConfig(Logger logger) {
        this.logger = logger;
    }

    public void load(FileConfiguration config) {
        autosaveSeconds = config.getLong("general.autosave-seconds", 60L);
        rejoinCooldownSeconds = Math.max(0L, config.getLong("general.rejoin-cooldown-seconds", 0L));

        maxLength = Math.max(1, config.getInt("join-message.max-length", 24));
        extendedLength = Math.max(maxLength, config.getInt("join-message.extended-length", 48));
        blacklist = config.getStringList("join-message.blacklist").stream()
                .filter(s -> !s.isBlank())
                .map(s -> s.toLowerCase(Locale.ROOT))
                .toList();

        joinMessage = loadMessage(config, Kind.JOIN,
                "<dark_gray>[<green>+</green>]</dark_gray> <white><player></white> <dark_gray>»</dark_gray> <gray><message></gray>",
                "<dark_gray>[<green>+</green>]</dark_gray> <white><player></white> <gray>зашёл на сервер</gray>");
        quitMessage = loadMessage(config, Kind.QUIT,
                "<dark_gray>[<red>-</red>]</dark_gray> <white><player></white> <dark_gray>»</dark_gray> <gray><message></gray>",
                "<dark_gray>[<red>-</red>]</dark_gray> <white><player></white> <gray>вышел с сервера</gray>");

        joinSound = loadSound(config, Kind.JOIN, 10L);
        quitSound = loadSound(config, Kind.QUIT, 0L);

        previewCooldownSeconds = Math.max(0L, config.getLong("join-sound.preview-cooldown-seconds", 2L));
    }

    private MessageSettings loadMessage(FileConfiguration config, Kind kind,
                                        String defaultFormatValue, String defaultPlainValue) {
        String path = kind.messageSection();
        return new MessageSettings(
                config.getBoolean(path + ".enabled", true),
                config.getString(path + ".format", defaultFormatValue),
                config.getBoolean(path + ".override-default", true),
                config.getString(path + ".default-format", defaultPlainValue));
    }

    private SoundSettings loadSound(FileConfiguration config, Kind kind, long defaultDelay) {
        String path = kind.soundSection();
        return new SoundSettings(
                config.getBoolean(path + ".enabled", true),
                parseAudience(path, config.getString(path + ".audience", "EVERYONE")),
                Math.max(1.0D, config.getDouble(path + ".radius", 32.0D)),
                parseCategory(path, config.getString(path + ".category", "MASTER")),
                Math.max(0L, config.getLong(path + ".delay-ticks", defaultDelay)));
    }

    private Audience parseAudience(String path, String raw) {
        try {
            return Audience.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            logger.warning("Неизвестное значение " + path + ".audience: '" + raw + "'. Используется EVERYONE.");
            return Audience.EVERYONE;
        }
    }

    private Sound.Source parseCategory(String path, String raw) {
        try {
            return Sound.Source.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            logger.warning("Неизвестное значение " + path + ".category: '" + raw + "'. Используется MASTER.");
            return Sound.Source.MASTER;
        }
    }

    /** Лимит символов с учётом права на расширенный лимит. */
    public int limitFor(boolean extended) {
        return extended ? extendedLength : maxLength;
    }

    /** Содержит ли текст запрещённое слово. */
    public boolean isBlacklisted(String plainText) {
        String lower = plainText.toLowerCase(Locale.ROOT);
        return blacklist.stream().anyMatch(lower::contains);
    }

    public MessageSettings message(Kind kind) {
        return kind == Kind.JOIN ? joinMessage : quitMessage;
    }

    public SoundSettings sound(Kind kind) {
        return kind == Kind.JOIN ? joinSound : quitSound;
    }

    public long autosaveSeconds() {
        return autosaveSeconds;
    }

    public long rejoinCooldownSeconds() {
        return rejoinCooldownSeconds;
    }

    public long previewCooldownSeconds() {
        return previewCooldownSeconds;
    }
}
