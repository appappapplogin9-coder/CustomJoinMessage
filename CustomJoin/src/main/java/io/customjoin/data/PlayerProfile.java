package io.customjoin.data;

import io.customjoin.Kind;

/**
 * Настройки одного игрока: по сообщению и звуку на вход и на выход.
 * Любое из полей может быть {@code null} — это значит «не задано»,
 * и плагин использует поведение по умолчанию.
 *
 * @param joinMessage личное сообщение о входе в исходном виде (как ввёл игрок)
 * @param joinSound   идентификатор звука входа из каталога
 * @param quitMessage личное сообщение о выходе
 * @param quitSound   идентификатор звука выхода
 */
public record PlayerProfile(String joinMessage, String joinSound, String quitMessage, String quitSound) {

    public static final PlayerProfile EMPTY = new PlayerProfile(null, null, null, null);

    public String message(Kind kind) {
        return kind == Kind.JOIN ? joinMessage : quitMessage;
    }

    public String sound(Kind kind) {
        return kind == Kind.JOIN ? joinSound : quitSound;
    }

    public PlayerProfile withMessage(Kind kind, String value) {
        return kind == Kind.JOIN
                ? new PlayerProfile(value, joinSound, quitMessage, quitSound)
                : new PlayerProfile(joinMessage, joinSound, value, quitSound);
    }

    public PlayerProfile withSound(Kind kind, String value) {
        return kind == Kind.JOIN
                ? new PlayerProfile(joinMessage, value, quitMessage, quitSound)
                : new PlayerProfile(joinMessage, joinSound, quitMessage, value);
    }

    public boolean isEmpty() {
        return joinMessage == null && joinSound == null && quitMessage == null && quitSound == null;
    }
}
