package dev.deluxecommandpreview;

import java.util.List;

final class BridgeCommandDefinition {
    private final String id;
    private final String command;
    private final List<String> aliases;
    private final String description;
    private final String usage;
    private final String permission;
    private final boolean playerOnly;
    private final String menu;
    private final boolean openViaDeluxeMenusApi;
    private final boolean fallbackEnabled;
    private final String fallbackAs;
    private final String fallbackCommand;

    BridgeCommandDefinition(
            String id,
            String command,
            List<String> aliases,
            String description,
            String usage,
            String permission,
            boolean playerOnly,
            String menu,
            boolean openViaDeluxeMenusApi,
            boolean fallbackEnabled,
            String fallbackAs,
            String fallbackCommand
    ) {
        this.id = id;
        this.command = command;
        this.aliases = List.copyOf(aliases);
        this.description = description;
        this.usage = usage;
        this.permission = permission;
        this.playerOnly = playerOnly;
        this.menu = menu;
        this.openViaDeluxeMenusApi = openViaDeluxeMenusApi;
        this.fallbackEnabled = fallbackEnabled;
        this.fallbackAs = fallbackAs;
        this.fallbackCommand = fallbackCommand;
    }

    String id() {
        return id;
    }

    String command() {
        return command;
    }

    List<String> aliases() {
        return aliases;
    }

    String description() {
        return description;
    }

    String usage() {
        return usage;
    }

    String permission() {
        return permission;
    }

    boolean playerOnly() {
        return playerOnly;
    }

    String menu() {
        return menu;
    }

    boolean openViaDeluxeMenusApi() {
        return openViaDeluxeMenusApi;
    }

    boolean fallbackEnabled() {
        return fallbackEnabled;
    }

    String fallbackAs() {
        return fallbackAs;
    }

    String fallbackCommand() {
        return fallbackCommand;
    }
}
