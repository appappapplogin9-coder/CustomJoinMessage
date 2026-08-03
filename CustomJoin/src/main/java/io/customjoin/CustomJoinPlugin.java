package io.customjoin;

import io.customjoin.command.MessageCommand;
import io.customjoin.command.SoundCommand;
import io.customjoin.config.Messages;
import io.customjoin.config.PluginConfig;
import io.customjoin.data.ProfileStore;
import io.customjoin.listener.PresenceListener;
import io.customjoin.message.MessageRenderer;
import io.customjoin.sound.SoundCatalog;
import io.customjoin.sound.SoundPlayer;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

/** Точка входа: личные сообщения и звуки при заходе на сервер. */
public final class CustomJoinPlugin extends JavaPlugin {

    private final Messages messages = new Messages();

    private PluginConfig config;
    private SoundCatalog catalog;
    private ProfileStore profiles;
    private MessageRenderer renderer;
    private SoundPlayer sounds;

    @Override
    public void onEnable() {
        config = new PluginConfig(getLogger());
        catalog = new SoundCatalog(getLogger());

        saveDefaultConfig();
        reloadPluginConfig();

        profiles = new ProfileStore(this);
        profiles.load();
        profiles.startAutosave(config.autosaveSeconds());

        renderer = new MessageRenderer(config);
        sounds = new SoundPlayer(this, config);

        getServer().getPluginManager().registerEvents(new PresenceListener(this), this);
        register("joinmessage", new MessageCommand(this, Kind.JOIN));
        register("joinsound", new SoundCommand(this, Kind.JOIN));
        register("quitmessage", new MessageCommand(this, Kind.QUIT));
        register("quitsound", new SoundCommand(this, Kind.QUIT));

        getLogger().info("Включён. Звуков в каталоге: " + catalog.size() + ".");
    }

    @Override
    public void onDisable() {
        if (profiles != null) {
            profiles.stopAutosave();
            profiles.saveNow();
        }
    }

    private <T extends CommandExecutor & TabCompleter> void register(String name, T handler) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Команда '" + name + "' не найдена в plugin.yml.");
            return;
        }
        command.setExecutor(handler);
        command.setTabCompleter(handler);
    }

    /** Перечитывает config.yml: настройки, тексты и каталог звуков. */
    public void reloadPluginConfig() {
        reloadConfig();
        config.load(getConfig());
        messages.load(getConfig());
        catalog.load(getConfig());
        if (profiles != null) {
            profiles.startAutosave(config.autosaveSeconds());
        }
    }

    public PluginConfig config() {
        return config;
    }

    public Messages messages() {
        return messages;
    }

    public SoundCatalog catalog() {
        return catalog;
    }

    public ProfileStore profiles() {
        return profiles;
    }

    public MessageRenderer renderer() {
        return renderer;
    }

    public SoundPlayer sounds() {
        return sounds;
    }
}
