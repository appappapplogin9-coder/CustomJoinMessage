package io.customjoin.command;

import io.customjoin.CustomJoinPlugin;
import io.customjoin.Kind;
import io.customjoin.Permissions;
import io.customjoin.data.PlayerProfile;
import io.customjoin.message.MessageRenderer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Управление личным сообщением: {@code /joinmessage} и {@code /quitmessage}. */
public final class MessageCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("set", "preview", "off", "colors");
    private static final List<String> ADMIN_SUBCOMMANDS = List.of("reload", "clear");

    private final CustomJoinPlugin plugin;
    private final Kind kind;

    public MessageCommand(CustomJoinPlugin plugin, Kind kind) {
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
                if (requireAdmin(sender)) {
                    plugin.reloadPluginConfig();
                    plugin.messages().send(sender, "reloaded",
                            Placeholder.unparsed("count", String.valueOf(plugin.catalog().size())));
                }
            }
            case "clear" -> {
                if (requireAdmin(sender)) {
                    if (args.length < 2) {
                        plugin.messages().send(sender, "unknown-subcommand",
                                Placeholder.unparsed("cmd", "/" + label));
                    } else {
                        clearOther(sender, args[1]);
                    }
                }
            }
            case "colors" -> send(sender, "colors");
            case "set" -> {
                Player player = asPlayer(sender);
                if (player != null) {
                    if (args.length < 2) {
                        send(player, "empty");
                    } else {
                        set(player, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
                    }
                }
            }
            case "off" -> {
                Player player = asPlayer(sender);
                if (player != null) {
                    plugin.profiles().setMessage(player.getUniqueId(), kind, null);
                    send(player, "cleared");
                }
            }
            case "preview" -> {
                Player player = asPlayer(sender);
                if (player != null) {
                    preview(player);
                }
            }
            default -> plugin.messages().send(sender, "unknown-subcommand",
                    Placeholder.unparsed("cmd", "/" + label));
        }
        return true;
    }

    private void showCard(CommandSender sender) {
        send(sender, "header");

        String current = sender instanceof Player player
                ? plugin.profiles().get(player.getUniqueId()).message(kind)
                : null;
        if (current != null) {
            send(sender, "current", Placeholder.component("message",
                    plugin.renderer().render((Player) sender, kind, current)));
        } else {
            send(sender, "none");
        }

        boolean colors = sender.hasPermission(Permissions.COLOR);
        int limit = plugin.config().limitFor(sender.hasPermission(Permissions.EXTENDED_LENGTH));
        send(sender, "limit",
                Placeholder.unparsed("limit", String.valueOf(limit)),
                Placeholder.component("color-state",
                        plugin.messages().get(colors ? "message.color-allowed" : "message.color-denied")));
        send(sender, "help");
        if (sender.hasPermission(Permissions.ADMIN)) {
            send(sender, "help-admin");
        }
    }

    private void set(Player player, String input) {
        MessageRenderer.Result result = plugin.renderer().validate(input, player);
        if (!result.ok()) {
            switch (result.failure()) {
                case EMPTY -> send(player, "empty");
                case TOO_LONG -> send(player, "too-long",
                        Placeholder.unparsed("length", String.valueOf(result.length())),
                        Placeholder.unparsed("limit", String.valueOf(
                                plugin.config().limitFor(player.hasPermission(Permissions.EXTENDED_LENGTH)))));
                case BLACKLISTED -> send(player, "blacklisted");
                case BAD_FORMAT -> send(player, "bad-format");
            }
            return;
        }
        plugin.profiles().setMessage(player.getUniqueId(), kind, result.stored());
        send(player, "set", Placeholder.component("message", result.component()));
    }

    private void preview(Player player) {
        PlayerProfile profile = plugin.profiles().get(player.getUniqueId());
        String stored = profile.message(kind);
        if (stored == null) {
            send(player, "none");
            return;
        }
        send(player, "preview",
                Placeholder.component("message", plugin.renderer().render(player, kind, stored)));
    }

    private void clearOther(CommandSender sender, String name) {
        Player online = Bukkit.getPlayerExact(name);
        OfflinePlayer target = online != null ? online : Bukkit.getOfflinePlayerIfCached(name);
        if (target == null) {
            plugin.messages().send(sender, "player-not-found", Placeholder.unparsed("player", name));
            return;
        }
        plugin.profiles().clear(target.getUniqueId());
        plugin.messages().send(sender, "cleared-other", Placeholder.unparsed("player", name));
    }

    /** Плейсхолдер с именем команды: один набор текстов обслуживает вход и выход. */
    private TagResolver cmd() {
        return Placeholder.unparsed("cmd", kind.messageCommand());
    }

    private void send(CommandSender target, String key, TagResolver... placeholders) {
        TagResolver[] all = new TagResolver[placeholders.length + 1];
        all[0] = cmd();
        System.arraycopy(placeholders, 0, all, 1, placeholders.length);
        plugin.messages().send(target, kind.messageLang(), Kind.JOIN.messageLang(), key, all);
    }

    private Player asPlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        plugin.messages().send(sender, "players-only");
        return null;
    }

    private boolean requireAdmin(CommandSender sender) {
        if (sender.hasPermission(Permissions.ADMIN)) {
            return true;
        }
        plugin.messages().send(sender, "no-permission");
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(SUBCOMMANDS);
            if (sender.hasPermission(Permissions.ADMIN)) {
                options.addAll(ADMIN_SUBCOMMANDS);
            }
            return filter(options, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("clear") && sender.hasPermission(Permissions.ADMIN)) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
