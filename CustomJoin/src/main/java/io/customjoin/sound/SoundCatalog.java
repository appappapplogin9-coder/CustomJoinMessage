package io.customjoin.sound;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;

/** Каталог звуков входа из секции {@code sounds} в config.yml. Порядок сохраняется. */
public final class SoundCatalog {

    private final Logger logger;
    private final Map<String, JoinSound> sounds = new LinkedHashMap<>();

    public SoundCatalog(Logger logger) {
        this.logger = logger;
    }

    public void load(FileConfiguration config) {
        sounds.clear();
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) {
            logger.warning("В config.yml нет секции 'sounds' — каталог звуков пуст.");
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(id);
            if (entry == null) {
                continue;
            }
            String key = entry.getString("key");
            if (key == null || key.isBlank()) {
                logger.warning("Звук '" + id + "' пропущен: не указан key.");
                continue;
            }
            String normalizedId = id.toLowerCase(Locale.ROOT);
            sounds.put(normalizedId, new JoinSound(
                    normalizedId,
                    entry.getString("name", normalizedId),
                    key.toLowerCase(Locale.ROOT),
                    (float) entry.getDouble("volume", 1.0D),
                    (float) entry.getDouble("pitch", 1.0D)));
        }
    }

    public JoinSound get(String id) {
        return id == null ? null : sounds.get(id.toLowerCase(Locale.ROOT));
    }

    public boolean contains(String id) {
        return get(id) != null;
    }

    public Collection<JoinSound> all() {
        return sounds.values();
    }

    public List<JoinSound> asList() {
        return new ArrayList<>(sounds.values());
    }

    public List<String> ids() {
        return new ArrayList<>(sounds.keySet());
    }

    public int size() {
        return sounds.size();
    }

    public boolean isEmpty() {
        return sounds.isEmpty();
    }

    /** Случайный звук, или {@code null} если каталог пуст. */
    public JoinSound random() {
        if (sounds.isEmpty()) {
            return null;
        }
        List<JoinSound> list = asList();
        return list.get(ThreadLocalRandom.current().nextInt(list.size()));
    }

    /** Случайный звук, отличный от текущего, если это возможно. */
    public JoinSound randomExcept(String excludedId) {
        if (sounds.size() <= 1 || excludedId == null) {
            return random();
        }
        JoinSound picked;
        do {
            picked = random();
        } while (picked != null && picked.id().equalsIgnoreCase(excludedId));
        return picked;
    }
}
