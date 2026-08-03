package io.customjoin;

/**
 * Вход или выход. Всё, чем отличаются две половины плагина, собрано здесь:
 * секции config.yml, пространства текстов, имена команд и права.
 */
public enum Kind {

    JOIN("join-message", "join-sound", "message", "sound",
            "joinmsg", "joinsound", Permissions.MESSAGE, Permissions.SOUND),

    QUIT("quit-message", "quit-sound", "quit-message", "quit-sound",
            "quitmsg", "quitsound", Permissions.QUIT_MESSAGE, Permissions.QUIT_SOUND);

    private final String messageSection;
    private final String soundSection;
    private final String messageLang;
    private final String soundLang;
    private final String messageCommand;
    private final String soundCommand;
    private final String messagePermission;
    private final String soundPermission;

    Kind(String messageSection, String soundSection, String messageLang, String soundLang,
         String messageCommand, String soundCommand, String messagePermission, String soundPermission) {
        this.messageSection = messageSection;
        this.soundSection = soundSection;
        this.messageLang = messageLang;
        this.soundLang = soundLang;
        this.messageCommand = messageCommand;
        this.soundCommand = soundCommand;
        this.messagePermission = messagePermission;
        this.soundPermission = soundPermission;
    }

    public String messageSection() {
        return messageSection;
    }

    public String soundSection() {
        return soundSection;
    }

    public String messageLang() {
        return messageLang;
    }

    public String soundLang() {
        return soundLang;
    }

    public String messageCommand() {
        return messageCommand;
    }

    public String soundCommand() {
        return soundCommand;
    }

    public String messagePermission() {
        return messagePermission;
    }

    public String soundPermission() {
        return soundPermission;
    }
}
