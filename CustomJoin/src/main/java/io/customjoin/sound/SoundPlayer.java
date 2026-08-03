package io.customjoin.sound;

import io.customjoin.Kind;
import io.customjoin.config.PluginConfig;
import io.customjoin.config.PluginConfig.SoundSettings;
import io.customjoin.util.FoliaScheduler;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

/**
 * Проигрывание звуков входа и выхода.
 *
 * <p>На Folia каждый игрок принадлежит своему региону, поэтому нельзя из потока
 * зашедшего игрока просто перебрать всех онлайн и позвать у них playSound.
 * Каждому слушателю звук ставится через его собственный планировщик.
 */
public final class SoundPlayer {

    private final Plugin plugin;
    private final PluginConfig config;

    public SoundPlayer(Plugin plugin, PluginConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    /** Проигрывает звук только указанному игроку — для предпрослушивания. */
    public void playSelf(Player player, JoinSound sound) {
        Sound adventureSound = sound.toAdventure(config.sound(Kind.JOIN).category());
        FoliaScheduler.runForEntity(plugin, player, () -> player.playSound(adventureSound));
    }

    /** Проигрывает звук входа тем, кто должен его услышать. */
    public void playJoin(Player joined, JoinSound sound) {
        play(sound, config.sound(Kind.JOIN), joined, true);
    }

    /**
     * Проигрывает звук выхода остальным игрокам. Уходящий исключается: его задачи
     * планировщик уже не выполнит, да и услышать свой выход он не может.
     */
    public void playQuit(Player quitter, JoinSound sound) {
        play(sound, config.sound(Kind.QUIT), quitter, false);
    }

    /**
     * @param source        зашедший или вышедший игрок
     * @param includeSource слышит ли звук он сам
     */
    private void play(JoinSound sound, SoundSettings settings, Player source, boolean includeSource) {
        Sound adventureSound = sound.toAdventure(settings.category());
        long delay = settings.delayTicks();
        UUID skip = includeSource ? null : source.getUniqueId();
        // Позиция снимается здесь, в потоке события: позже она недоступна.
        Location origin = source.getLocation();

        switch (settings.audience()) {
            case SELF -> {
                // Звук «только для себя» на выходе слушать уже некому.
                if (includeSource) {
                    schedule(source, adventureSound, delay);
                }
            }
            case RADIUS -> {
                double radiusSquared = settings.radius() * settings.radius();
                // Список игроков перебирается на глобальном тике, а не в регионе игрока.
                FoliaScheduler.runGlobal(plugin, () -> {
                    for (Player listener : Bukkit.getOnlinePlayers()) {
                        if (listener.getUniqueId().equals(skip)) {
                            continue;
                        }
                        if (!listener.getWorld().equals(origin.getWorld())) {
                            continue;
                        }
                        // Позиция читается в потоке самого слушателя — иначе это
                        // кросс-региональный доступ, за который Folia бросает исключение.
                        FoliaScheduler.runForEntityLater(plugin, listener, () -> {
                            if (listener.isOnline()
                                    && listener.getWorld().equals(origin.getWorld())
                                    && listener.getLocation().distanceSquared(origin) <= radiusSquared) {
                                listener.playSound(adventureSound);
                            }
                        }, delay);
                    }
                });
            }
            case EVERYONE -> FoliaScheduler.runGlobal(plugin, () -> {
                for (Player listener : Bukkit.getOnlinePlayers()) {
                    if (listener.getUniqueId().equals(skip)) {
                        continue;
                    }
                    schedule(listener, adventureSound, delay);
                }
            });
        }
    }

    private void schedule(Player listener, Sound sound, long delay) {
        FoliaScheduler.runForEntityLater(plugin, listener, () -> {
            if (listener.isOnline()) {
                listener.playSound(sound);
            }
        }, delay);
    }
}
