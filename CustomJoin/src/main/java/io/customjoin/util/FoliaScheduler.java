package io.customjoin.util;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Обёртки над планировщиками Folia. Прямые вызовы Bukkit.getScheduler() на Folia
 * падают, поэтому весь код плагина ходит только через этот класс.
 */
public final class FoliaScheduler {

    private FoliaScheduler() {
    }

    /** Выполняет задачу в контексте конкретной сущности (её регион). */
    public static void runForEntity(Plugin plugin, Entity entity, Runnable task) {
        entity.getScheduler().run(plugin, ignored -> task.run(), null);
    }

    /** То же, но с задержкой в тиках. Задержка меньше одного тика недопустима. */
    public static void runForEntityLater(Plugin plugin, Entity entity, Runnable task, long delayTicks) {
        if (delayTicks <= 0) {
            runForEntity(plugin, entity, task);
            return;
        }
        entity.getScheduler().runDelayed(plugin, ignored -> task.run(), null, delayTicks);
    }

    /** Выполняет задачу вне игровых потоков — для файлового ввода-вывода. */
    public static void runAsync(Plugin plugin, Runnable task) {
        Bukkit.getAsyncScheduler().runNow(plugin, ignored -> task.run());
    }

    /** Выполняет задачу на глобальном тике — безопасная точка для обхода списка игроков. */
    public static void runGlobal(Plugin plugin, Runnable task) {
        Bukkit.getGlobalRegionScheduler().execute(plugin, task);
    }

    /** Повторяющаяся асинхронная задача, интервал в секундах. */
    public static ScheduledTask repeatAsync(Plugin plugin, Runnable task, long periodSeconds) {
        Consumer<ScheduledTask> consumer = ignored -> task.run();
        return Bukkit.getAsyncScheduler()
                .runAtFixedRate(plugin, consumer, periodSeconds, periodSeconds, TimeUnit.SECONDS);
    }
}
