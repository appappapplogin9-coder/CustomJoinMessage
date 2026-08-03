package io.customjoin.message;

import io.customjoin.Kind;
import io.customjoin.Permissions;
import io.customjoin.config.PluginConfig;
import io.customjoin.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permissible;

/** Разбор и отрисовка личных сообщений о входе. */
public final class MessageRenderer {

    /** Почему ввод не принят. */
    public enum Failure {
        EMPTY, TOO_LONG, BLACKLISTED, BAD_FORMAT
    }

    /**
     * Результат проверки ввода: либо готовый компонент, либо причина отказа.
     *
     * @param component отрисованный текст игрока (без обёртки формата)
     * @param stored    строка, которую нужно сохранить в players.yml
     * @param length    число видимых символов
     */
    public record Result(Component component, String stored, int length, Failure failure) {

        public boolean ok() {
            return failure == null;
        }

        static Result fail(Failure failure, int length) {
            return new Result(null, null, length, failure);
        }
    }

    private final PluginConfig config;

    public MessageRenderer(PluginConfig config) {
        this.config = config;
    }

    /** Проверяет ввод игрока и готовит его к сохранению. */
    public Result validate(String input, Permissible sender) {
        String sanitized = Text.sanitize(input);
        if (sanitized.isEmpty()) {
            return Result.fail(Failure.EMPTY, 0);
        }

        boolean colors = sender.hasPermission(Permissions.COLOR);
        Component rendered;
        try {
            rendered = colors ? Text.userColored(sanitized) : Text.userPlain(sanitized);
        } catch (ParsingException e) {
            return Result.fail(Failure.BAD_FORMAT, 0);
        }

        String plain = Text.plain(rendered);
        if (plain.isBlank()) {
            return Result.fail(Failure.EMPTY, 0);
        }

        int length = plain.codePointCount(0, plain.length());
        int limit = config.limitFor(sender.hasPermission(Permissions.EXTENDED_LENGTH));
        if (length > limit) {
            return Result.fail(Failure.TOO_LONG, length);
        }
        if (config.isBlacklisted(plain)) {
            return Result.fail(Failure.BLACKLISTED, length);
        }

        // Хранится всегда исходный текст: если игрок позже потеряет право на цвета,
        // теги просто перестанут применяться, а сообщение не потеряется.
        return new Result(rendered, sanitized, length, null);
    }

    /**
     * Отрисовывает сохранённое сообщение так, как его увидят другие.
     * Права проверяются заново — на случай, если их успели снять.
     */
    public Component render(Player player, Kind kind, String stored) {
        Component body = player.hasPermission(Permissions.COLOR)
                ? safeParse(stored)
                : Text.userPlain(stored);
        return Text.config(config.message(kind).format(),
                Placeholder.unparsed("player", player.getName()),
                Placeholder.component("message", body));
    }

    /** Обычное сообщение для тех, у кого личного нет. */
    public Component renderDefault(Player player, Kind kind) {
        return Text.config(config.message(kind).defaultFormat(),
                Placeholder.unparsed("player", player.getName()));
    }

    private Component safeParse(String stored) {
        try {
            return Text.userColored(stored);
        } catch (ParsingException e) {
            // Строка из players.yml могла быть поправлена руками — не роняем вход игрока.
            return Component.text(stored);
        }
    }
}
