package io.customjoin.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/**
 * Разбор пользовательского текста.
 *
 * <p>Личное сообщение о входе видят все на сервере, поэтому игрокам доступен только
 * белый список тегов: цвета, градиенты и начертание. Интерактивные теги
 * ({@code click}, {@code hover}, {@code insertion}) и подстановки
 * ({@code translate}, {@code selector}, {@code score}, {@code nbt}) недоступны
 * никому, включая администраторов.
 */
public final class Text {

    /** Полный набор тегов — только для текстов из config.yml, которые пишет админ. */
    private static final MiniMessage FULL = MiniMessage.miniMessage();

    /** Безопасный набор тегов — для всего, что ввёл игрок. */
    private static final MiniMessage SAFE = MiniMessage.builder()
            .tags(TagResolver.builder()
                    .resolver(StandardTags.color())
                    .resolver(StandardTags.decorations())
                    .resolver(StandardTags.gradient())
                    .resolver(StandardTags.rainbow())
                    .resolver(StandardTags.reset())
                    .resolver(StandardTags.font())
                    .build())
            .build();

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private Text() {
    }

    /** Разбирает текст из конфига со всеми тегами. */
    public static Component config(String input, TagResolver... placeholders) {
        return FULL.deserialize(input, placeholders);
    }

    /** Разбирает пользовательский ввод по белому списку тегов. */
    public static Component userColored(String input, TagResolver... placeholders) {
        return SAFE.deserialize(input, placeholders);
    }

    /** Превращает ввод в чистый текст: теги показываются как есть, а не выполняются. */
    public static Component userPlain(String input) {
        return Component.text(input);
    }

    /** Чистый текст компонента без какого-либо форматирования. */
    public static String plain(Component component) {
        return PLAIN.serialize(component);
    }

    /** Количество видимых символов — цветовые теги в лимит не входят. */
    public static int visibleLength(Component component) {
        String plain = plain(component);
        return plain.codePointCount(0, plain.length());
    }

    /** Экранирует MiniMessage-теги, чтобы вставить строку как литерал. */
    public static String escape(String input) {
        return FULL.escapeTags(input);
    }

    /**
     * Приводит ввод к одной строке: убирает управляющие символы, схлопывает пробелы
     * и вырезает секцию-знак, которым можно протащить legacy-цвета мимо MiniMessage.
     */
    public static String sanitize(String input) {
        return input.replace('§', ' ')
                .replaceAll("[\\p{Cntrl}\\p{Cc}]", " ")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }
}
