package io.customjoin.command;

import io.customjoin.CustomJoinPlugin;
import io.customjoin.Kind;
import io.customjoin.Permissions;
import io.customjoin.data.PlayerProfile;
import io.customjoin.sound.JoinSound;
import io.customjoin.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Каталог и выбор личного звука: {@code /joinsound} и {@code /quitsound}. */
public final class SoundCommand implements CommandExecutor, TabCompleter {

    private static final int PAGE_SIZE = 10;
    private static final List<String> SUBCOMMANDS = List.of("list", "set", "preview", "random", "off");

    private final CustomJoinPlugin plugin;
    private final Kind kind;
    private final Map<UUID, Long> lastPreview = new ConcurrentHashMap<>();

    public SoundCommand(CustomJoinPlugin plugin, Kind kind) {
        this.plugin = plugin;
        this.kind = kind;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            showCard(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                if (sender.hasPermission(Permissions.ADMIN)) {
                    plugin.reloadPluginConfig();
                    plugin.messages().send(sender, "reloaded",
                            Placeholder.unparsed("count", String.valueOf(plugin.catalog().size())));
                } else {
                    plugin.messages().send(sender, "no-permission");
                }
            }
            case "list" -> showList(sender, args.length > 1 ? parsePage(args[1]) : 1);
            case "set" -> {
                Player player = asPlayer(sender);
                if (player != null) {
                    if (args.length < 2) {
                        showList(player, 1);
                    } else {
                        set(player, args[1]);
                    }
                }
            }
            case "preview", "play" -> {
                Player player = asPlayer(sender);
                if (player != null) {
                    if (args.length < 2) {
                        showList(player, 1);
                    } else {
                        preview(player, args[1]);
                    }
                }
            }
            case "random" -> {
                Player player = asPlayer(sender);
                if (player != null) {
                    random(player);
                }
            }
            case "off" -> {
                Player player = asPlayer(sender);
                if (player != null) {
                    plugin.profiles().setSound(player.getUniqueId(), kind, null);
                    send(player, "cleared");
                }
            }
            default -> plugin.messages().send(sender, "unknown-subcommand",
                    Placeholder.unparsed("cmd", "/" + label));
        }
        return true;
    }

    private void showCard(CommandSender sender) {
        send(sender, "header");

        JoinSound current = sender instanceof Player player
                ? plugin.catalog().get(plugin.profiles().get(player.getUniqueId()).sound(kind))
                : null;
        if (current != null) {
            send(sender, "current",
                    Placeholder.unparsed("name", current.name()),
                    Placeholder.unparsed("id", current.id()));
        } else {
            send(sender, "none");
        }
        send(sender, "help");
    }

    private void showList(CommandSender sender, int requestedPage) {
        List<JoinSound> all = plugin.catalog().asList();
        if (all.isEmpty()) {
            send(sender, "disabled");
            return;
        }

        int pages = (all.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int page = Math.min(Math.max(requestedPage, 1), pages);
        String currentId = sender instanceof Player player
                ? plugin.profiles().get(player.getUniqueId()).sound(kind)
                : null;

        send(sender, "list-header",
                Placeholder.unparsed("page", String.valueOf(page)),
                Placeholder.unparsed("pages", String.valueOf(pages)));

        int from = (page - 1) * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, all.size());
        for (JoinSound sound : all.subList(from, to)) {
            Component line = template("list-entry", sound)
                    .append(Component.space())
                    .append(template("list-play", sound))
                    .append(Component.space())
                    .append(template("list-pick", sound));
            if (sound.id().equalsIgnoreCase(currentId)) {
                line = line.append(plugin.messages().get("sound.list-current-mark"));
            }
            sender.sendMessage(line);
        }

        Component prev = page > 1 ? pageButton("list-prev", page - 1) : Component.empty();
        Component next = page < pages ? pageButton("list-next", page + 1) : Component.empty();
        send(sender, "list-footer",
                Placeholder.component("prev", prev),
                Placeholder.component("next", next),
                Placeholder.unparsed("page", String.valueOf(page)),
                Placeholder.unparsed("pages", String.valueOf(pages)));
    }

    /**
     * Подставляет данные звука в шаблон текстом, а не резолвером: значения попадают
     * внутрь аргументов тегов click/hover, где плейсхолдеры MiniMessage не работают.
     * Там же подставляется имя команды, поэтому один шаблон годится и для выхода.
     */
    private Component template(String key, JoinSound sound) {
        String raw = raw(key);
        if (raw == null) {
            return Component.empty();
        }
        String filled = raw
                .replace("<cmd>", kind.soundCommand())
                .replace("<id>", safe(sound.id()))
                .replace("<name>", safe(sound.name()))
                .replace("<key>", safe(sound.key()));
        return Text.config(filled, Placeholder.component("prefix", plugin.messages().prefix()));
    }

    private Component pageButton(String key, int targetPage) {
        String raw = raw(key);
        if (raw == null) {
            return Component.empty();
        }
        return Text.config(raw
                .replace("<cmd>", kind.soundCommand())
                .replace("<page>", String.valueOf(targetPage)));
    }

    /** Убирает кавычки и угловые скобки, чтобы значение не ломало разбор шаблона. */
    private String safe(String value) {
        return value.replace("'", "").replace("<", "").replace(">", "");
    }

    private void set(Player player, String id) {
        JoinSound sound = plugin.catalog().get(id);
        if (sound == null) {
            send(player, "unknown", Placeholder.unparsed("id", id));
            return;
        }
        plugin.profiles().setSound(player.getUniqueId(), kind, sound.id());
        send(player, "set",
                Placeholder.unparsed("name", sound.name()),
                Placeholder.unparsed("id", sound.id()));
        plugin.sounds().playSelf(player, sound);
    }

    private void preview(Player player, String id) {
        JoinSound sound = plugin.catalog().get(id);
        if (sound == null) {
            send(player, "unknown", Placeholder.unparsed("id", id));
            return;
        }
        long cooldownMillis = plugin.config().previewCooldownSeconds() * 1000L;
        if (cooldownMillis > 0) {
            long now = System.currentTimeMillis();
            Long last = lastPreview.get(player.getUniqueId());
            if (last != null && now - last < cooldownMillis) {
                long left = Math.max(1L, (cooldownMillis - (now - last) + 999L) / 1000L);
                send(player, "cooldown", Placeholder.unparsed("seconds", String.valueOf(left)));
                return;
            }
            lastPreview.put(player.getUniqueId(), now);
        }
        plugin.sounds().playSelf(player, sound);
    }

    private void random(Player player) {
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
        JoinSound sound = plugin.catalog().randomExcept(profile.sound(kind));
        if (sound == null) {
            send(player, "disabled");
            return;
        }
        set(player, sound.id());
    }

    private String raw(String key) {
        return plugin.messages().raw(kind.soundLang(), Kind.JOIN.soundLang(), key);
    }

    private void send(CommandSender target, String key, TagResolver... placeholders) {
        TagResolver[] all = new TagResolver[placeholders.length + 1];
        all[0] = Placeholder.unparsed("cmd", kind.soundCommand());
        System.arraycopy(placeholders, 0, all, 1, placeholders.length);
        plugin.messages().send(target, kind.soundLang(), Kind.JOIN.soundLang(), key, all);
    }

    private int parsePage(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private Player asPlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        plugin.messages().send(sender, "players-only");
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(SUBCOMMANDS);
            if (sender.hasPermission(Permissions.ADMIN)) {
                options.add("reload");
            }
            return filter(options, args[0]);
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("set") || sub.equals("preview") || sub.equals("play")) {
                return filter(plugin.catalog().ids(), args[1]);
            }
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
