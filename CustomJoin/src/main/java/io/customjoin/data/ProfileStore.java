package io.customjoin.data;

import io.customjoin.Kind;
import io.customjoin.util.FoliaScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * Хранилище настроек игроков в {@code players.yml}.
 *
 * <p>Весь файл читается один раз при запуске и живёт в памяти, поэтому вход игрока
 * не трогает диск. Запись идёт вне игровых потоков и только если что-то поменялось.
 */
public final class ProfileStore {

    private final Plugin plugin;
    private final File file;
    private final Map<UUID, PlayerProfile> profiles = new ConcurrentHashMap<>();
    private final AtomicBoolean dirty = new AtomicBoolean(false);
    private final Object writeLock = new Object();

    private ScheduledTask autosaveTask;

    public ProfileStore(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
    }

    public void load() {
        profiles.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("players");
        if (root == null) {
            return;
        }
        int broken = 0;
        for (String rawId : root.getKeys(false)) {
            ConfigurationSection entry = root.getConfigurationSection(rawId);
            if (entry == null) {
                continue;
            }
            UUID uuid;
            try {
                uuid = UUID.fromString(rawId);
            } catch (IllegalArgumentException e) {
                broken++;
                continue;
            }
            // Ключи message/sound остались от версии без выхода — читаем их как есть.
            PlayerProfile profile = new PlayerProfile(
                    entry.getString("message"),
                    entry.getString("sound"),
                    entry.getString("quit-message"),
                    entry.getString("quit-sound"));
            if (!profile.isEmpty()) {
                profiles.put(uuid, profile);
            }
        }
        if (broken > 0) {
            plugin.getLogger().warning("players.yml: пропущено записей с некорректным UUID: " + broken);
        }
    }

    public void startAutosave(long periodSeconds) {
        stopAutosave();
        if (periodSeconds > 0) {
            autosaveTask = FoliaScheduler.repeatAsync(plugin, this::flushIfDirty, periodSeconds);
        }
    }

    public void stopAutosave() {
        if (autosaveTask != null) {
            autosaveTask.cancel();
            autosaveTask = null;
        }
    }

    public PlayerProfile get(UUID uuid) {
        return profiles.getOrDefault(uuid, PlayerProfile.EMPTY);
    }

    public void setMessage(UUID uuid, Kind kind, String message) {
        update(uuid, get(uuid).withMessage(kind, message));
    }

    public void setSound(UUID uuid, Kind kind, String soundId) {
        update(uuid, get(uuid).withSound(kind, soundId));
    }

    public boolean clear(UUID uuid) {
        boolean existed = profiles.remove(uuid) != null;
        if (existed) {
            dirty.set(true);
        }
        return existed;
    }

    private void update(UUID uuid, PlayerProfile profile) {
        if (profile.isEmpty()) {
            profiles.remove(uuid);
        } else {
            profiles.put(uuid, profile);
        }
        dirty.set(true);
    }

    /** Сохраняет вне игрового потока, если были изменения. */
    public void flushIfDirty() {
        if (dirty.compareAndSet(true, false)) {
            write();
        }
    }

    /** Сохраняет прямо сейчас в текущем потоке — для onDisable. */
    public void saveNow() {
        dirty.set(false);
        write();
    }

    private void write() {
        Map<UUID, PlayerProfile> snapshot = Collections.unmodifiableMap(new ConcurrentHashMap<>(profiles));
        synchronized (writeLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.options().setHeader(java.util.List.of(
                    "Настройки игроков CustomJoin. Файл перезаписывается плагином —",
                    "правь его только при выключенном сервере."));
            for (Map.Entry<UUID, PlayerProfile> entry : snapshot.entrySet()) {
                String path = "players." + entry.getKey();
                PlayerProfile profile = entry.getValue();
                yaml.set(path + ".message", profile.joinMessage());
                yaml.set(path + ".sound", profile.joinSound());
                yaml.set(path + ".quit-message", profile.quitMessage());
                yaml.set(path + ".quit-sound", profile.quitSound());
            }
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    plugin.getLogger().warning("Не удалось создать папку плагина: " + parent);
                }
                yaml.save(file);
            } catch (IOException e) {
                dirty.set(true);
                plugin.getLogger().log(Level.SEVERE, "Не удалось сохранить players.yml", e);
            }
        }
    }
}
