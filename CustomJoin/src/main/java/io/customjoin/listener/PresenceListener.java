package io.customjoin.listener;

import io.customjoin.CustomJoinPlugin;
import io.customjoin.Kind;
import io.customjoin.data.PlayerProfile;
import io.customjoin.sound.JoinSound;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Личные сообщения и звуки при входе и выходе. */
public final class PresenceListener implements Listener {

    private final CustomJoinPlugin plugin;

    /** Когда игрок последний раз выходил — для защиты от спама перезаходами. */
    private final Map<UUID, Long> lastQuit = new ConcurrentHashMap<>();

    public PresenceListener(CustomJoinPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
        boolean rejoinTooFast = onRejoinCooldown(player.getUniqueId());
        // Отметка о выходе больше не нужна — держим в карте только оффлайн-игроков.
        lastQuit.remove(player.getUniqueId());

        Component message = buildMessage(player, profile, Kind.JOIN, rejoinTooFast);
        if (message != null) {
            event.joinMessage(message);
        }
        playSound(player, profile, Kind.JOIN);
    }

    /**
     * Приоритет NORMAL, а не MONITOR: обработчик меняет сообщение о выходе,
     * а на MONITOR событие трогать нельзя.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId());

        Component message = buildMessage(player, profile, Kind.QUIT, false);
        if (message != null) {
            event.quitMessage(message);
        }
        playSound(player, profile, Kind.QUIT);

        if (plugin.config().rejoinCooldownSeconds() > 0) {
            lastQuit.put(player.getUniqueId(), System.currentTimeMillis());
        }
    }

    /** Итоговое сообщение или {@code null}, если менять его не нужно. */
    private Component buildMessage(Player player, PlayerProfile profile, Kind kind, boolean rejoinTooFast) {
        var settings = plugin.config().message(kind);
        if (!settings.enabled()) {
            return null;
        }
        String stored = profile.message(kind);
        boolean custom = stored != null
                && player.hasPermission(kind.messagePermission())
                && !rejoinTooFast;

        if (custom) {
            return plugin.renderer().render(player, kind, stored);
        }
        return settings.overrideDefault() ? plugin.renderer().renderDefault(player, kind) : null;
    }

    private void playSound(Player player, PlayerProfile profile, Kind kind) {
        String soundId = profile.sound(kind);
        if (!plugin.config().sound(kind).enabled() || soundId == null) {
            return;
        }
        if (!player.hasPermission(kind.soundPermission())) {
            return;
        }
        JoinSound sound = plugin.catalog().get(soundId);
        if (sound == null) {
            // Звук удалили из config.yml — просто молчим, данные игрока не трогаем.
            return;
        }
        if (kind == Kind.JOIN) {
            plugin.sounds().playJoin(player, sound);
        } else {
            plugin.sounds().playQuit(player, sound);
        }
    }

    private boolean onRejoinCooldown(UUID uuid) {
        long cooldownSeconds = plugin.config().rejoinCooldownSeconds();
        if (cooldownSeconds <= 0) {
            return false;
        }
        Long quitAt = lastQuit.get(uuid);
        if (quitAt == null) {
            return false;
        }
        return System.currentTimeMillis() - quitAt < cooldownSeconds * 1000L;
    }
}
