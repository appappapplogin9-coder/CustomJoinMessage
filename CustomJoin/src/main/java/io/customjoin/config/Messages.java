package io.customjoin.config;

import io.customjoin.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;

/**
 * Тексты плагина из секции {@code lang}. Ключи плоские, через точку:
 * {@code message.set}, {@code sound.list-entry} и так далее.
 */
public final class Messages {

    private final Map<String, String> texts = new HashMap<>();
    private Component prefix = Component.empty();

    public void load(FileConfiguration config) {
        texts.clear();
        ConfigurationSection section = config.getConfigurationSection("lang");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(true)) {
            if (!section.isConfigurationSection(key)) {
                texts.put(key, section.getString(key, ""));
            }
        }
        prefix = Text.config(texts.getOrDefault("prefix", ""));
    }

    /** Сырая строка из конфига; {@code null}, если ключа нет. */
    public String raw(String key) {
        return texts.get(key);
    }

    /**
     * Сырая строка с откатом на другое пространство: тексты выхода задаются
     * в конфиге только там, где они реально отличаются от текстов входа.
     */
    public String raw(String namespace, String fallbackNamespace, String key) {
        String raw = texts.get(namespace + "." + key);
        return raw != null ? raw : texts.get(fallbackNamespace + "." + key);
    }

    public boolean has(String key) {
        return texts.containsKey(key) && !texts.get(key).isBlank();
    }

    /** Готовый компонент по ключу. Плейсхолдер {@code <prefix>} подставляется всегда. */
    public Component get(String key, TagResolver... placeholders) {
        return render(texts.get(key), key, placeholders);
    }

    /** То же, но с откатом на другое пространство имён. */
    public Component get(String namespace, String fallbackNamespace, String key, TagResolver... placeholders) {
        return render(raw(namespace, fallbackNamespace, key), namespace + "." + key, placeholders);
    }

    private Component render(String raw, String key, TagResolver... placeholders) {
        if (raw == null) {
            return Component.text("[CustomJoin] отсутствует текст: " + key);
        }
        TagResolver[] all = new TagResolver[placeholders.length + 1];
        all[0] = Placeholder.component("prefix", prefix);
        System.arraycopy(placeholders, 0, all, 1, placeholders.length);
        return Text.config(raw, all);
    }

    public void send(CommandSender target, String key, TagResolver... placeholders) {
        target.sendMessage(get(key, placeholders));
    }

    public void send(CommandSender target, String namespace, String fallbackNamespace, String key,
                     TagResolver... placeholders) {
        target.sendMessage(get(namespace, fallbackNamespace, key, placeholders));
    }

    public Component prefix() {
        return prefix;
    }
}
