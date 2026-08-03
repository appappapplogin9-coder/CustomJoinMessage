package io.customjoin.sound;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;

/**
 * Один звук из каталога.
 *
 * @param id     идентификатор для команды, например {@code pling}
 * @param name   отображаемое имя
 * @param key    ключ звука Minecraft, например {@code block.note_block.pling}
 * @param volume громкость
 * @param pitch  высота тона
 */
public record JoinSound(String id, String name, String key, float volume, float pitch) {

    /** Собирает Adventure-звук для проигрывания в указанной категории. */
    public Sound toAdventure(Sound.Source source) {
        return Sound.sound(Key.key(key), source, volume, pitch);
    }
}
