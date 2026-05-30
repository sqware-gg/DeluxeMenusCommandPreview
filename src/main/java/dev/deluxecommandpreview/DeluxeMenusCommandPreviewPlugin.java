package dev.deluxecommandpreview;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class DeluxeMenusCommandPreviewPlugin extends JavaPlugin implements CommandExecutor, TabCompleter {
    private static final Pattern COMMAND_NAME = Pattern.compile("[a-z0-9_-]+");
    private static final String FALLBACK_PREFIX = "deluxemenuscommandpreview";

    private final List<DynamicBridgeCommand> registeredCommands = new ArrayList<>();
    private final DeluxeMenusBridge deluxeMenusBridge = new DeluxeMenusBridge(this);
    private CommandMap commandMap;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        commandMap = resolveCommandMap();

        PluginCommand adminCommand = getCommand("menupreviewbridge");
        if (adminCommand != null) {
            adminCommand.setExecutor(this);
            adminCommand.setTabCompleter(this);
        }

        registerConfiguredCommands();
    }

    @Override
    public void onDisable() {
        unregisterBridgeCommands();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("deluxemenuscommandpreview.admin")) {
            send(sender, message("no-permission"));
            return true;
        }

        if (args.length == 0 || "status".equalsIgnoreCase(args[0])) {
            sendStatus(sender);
            return true;
        }

        if ("reload".equalsIgnoreCase(args[0])) {
            reloadConfig();
            registerConfiguredCommands();
            send(sender, message("reloaded"));
            return true;
        }

        send(sender, "&7Usage: &b/" + label + " <status|reload>");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("deluxemenuscommandpreview.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            return List.of("status", "reload").stream()
                    .filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }

    void executeBridgeCommand(CommandSender sender, BridgeCommandDefinition definition, String label, String[] args) {
        if (!definition.permission().isBlank() && !sender.hasPermission(definition.permission())) {
            send(sender, message("no-permission"));
            return;
        }
        if (definition.playerOnly() && !(sender instanceof Player)) {
            send(sender, message("player-only"));
            return;
        }

        boolean opened = false;
        if (definition.openViaDeluxeMenusApi() && sender instanceof Player player) {
            opened = deluxeMenusBridge.openMenu(player, definition.menu());
        }

        if (!opened && definition.fallbackEnabled()) {
            opened = dispatchFallback(sender, definition, label, args);
        }

        if (!opened) {
            send(sender, message("menu-unavailable"));
        }
    }

    private void registerConfiguredCommands() {
        unregisterBridgeCommands();
        if (commandMap == null) {
            getLogger().severe("Could not access the server command map. No preview commands were registered.");
            return;
        }

        List<BridgeCommandDefinition> definitions = readDefinitions();
        boolean skipExisting = getConfig().getBoolean("settings.skip-existing-commands", true);
        boolean logRegistration = getConfig().getBoolean("settings.log-registration", true);

        for (BridgeCommandDefinition definition : definitions) {
            if (skipExisting && isCommandOwnedByAnotherPlugin(definition.command())) {
                getLogger().warning("Skipped /" + definition.command() + " because another plugin already owns it.");
                continue;
            }

            List<String> aliases = availableAliases(definition, skipExisting);
            DynamicBridgeCommand command = new DynamicBridgeCommand(this, definition, aliases);
            if (!commandMap.register(FALLBACK_PREFIX, command)) {
                getLogger().warning("Could not register /" + definition.command() + ".");
                continue;
            }

            registeredCommands.add(command);
            if (logRegistration) {
                getLogger().info("Registered /" + definition.command()
                        + (aliases.isEmpty() ? "" : " aliases=" + aliases)
                        + " -> DeluxeMenus menu '" + definition.menu() + "'.");
            }
        }

        syncCommandTree();
    }

    private List<BridgeCommandDefinition> readDefinitions() {
        ConfigurationSection section = getConfig().getConfigurationSection("commands");
        if (section == null) {
            return List.of();
        }

        List<BridgeCommandDefinition> definitions = new ArrayList<>();
        for (String id : section.getKeys(false)) {
            String path = "commands." + id;
            if (!getConfig().getBoolean(path + ".enabled", true)) {
                continue;
            }

            String command = normalizeCommandName(getConfig().getString(path + ".command", id));
            if (!isValidCommandName(command)) {
                getLogger().warning("Skipping command preview '" + id + "' because command name is invalid.");
                continue;
            }

            String menu = getConfig().getString(path + ".menu", command);
            List<String> aliases = readAliases(path + ".aliases", command);
            definitions.add(new BridgeCommandDefinition(
                    id,
                    command,
                    aliases,
                    getConfig().getString(path + ".description", "Open " + menu + "."),
                    getConfig().getString(path + ".usage", "/" + command),
                    getConfig().getString(path + ".permission", "").trim(),
                    getConfig().getBoolean(path + ".player-only", true),
                    menu == null ? command : menu.trim(),
                    getConfig().getBoolean(path + ".open-via-deluxemenus-api", true),
                    getConfig().getBoolean(path + ".fallback.enabled", true),
                    getConfig().getString(path + ".fallback.as", "console").trim().toLowerCase(Locale.ROOT),
                    getConfig().getString(path + ".fallback.command", "dm open <menu> <player>")
            ));
        }
        return definitions;
    }

    private List<String> readAliases(String path, String command) {
        Set<String> aliases = new HashSet<>();
        for (String alias : getConfig().getStringList(path)) {
            String normalized = normalizeCommandName(alias);
            if (isValidCommandName(normalized) && !normalized.equals(command)) {
                aliases.add(normalized);
            } else if (!normalized.isBlank()) {
                getLogger().warning("Skipped invalid alias '" + alias + "' for /" + command + ".");
            }
        }
        return aliases.stream().sorted().toList();
    }

    private List<String> availableAliases(BridgeCommandDefinition definition, boolean skipExisting) {
        if (!skipExisting) {
            return definition.aliases();
        }

        List<String> aliases = new ArrayList<>();
        for (String alias : definition.aliases()) {
            if (isCommandOwnedByAnotherPlugin(alias)) {
                getLogger().warning("Skipped alias /" + alias + " for /" + definition.command()
                        + " because another plugin already owns it.");
                continue;
            }
            aliases.add(alias);
        }
        return aliases;
    }

    private boolean dispatchFallback(CommandSender sender, BridgeCommandDefinition definition, String label, String[] args) {
        String command = applyPlaceholders(definition.fallbackCommand(), sender, definition, label, args);
        while (command.startsWith("/")) {
            command = command.substring(1).trim();
        }
        if (command.isBlank()) {
            return false;
        }

        if ("player".equalsIgnoreCase(definition.fallbackAs())) {
            if (!(sender instanceof Player player)) {
                return false;
            }
            return Bukkit.dispatchCommand(player, command);
        }
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    private String applyPlaceholders(String command, CommandSender sender, BridgeCommandDefinition definition, String label, String[] args) {
        String playerName = sender instanceof Player player ? player.getName() : sender.getName();
        String uuid = sender instanceof Player player ? player.getUniqueId().toString() : "";
        String result = command
                .replace("<player>", playerName)
                .replace("<uuid>", uuid)
                .replace("<menu>", definition.menu())
                .replace("<label>", label)
                .replace("<command>", definition.command())
                .replace("<args>", String.join(" ", args));

        for (int i = 0; i < args.length; i++) {
            result = result.replace("<arg:" + (i + 1) + ">", args[i]);
        }
        return result;
    }

    private void unregisterBridgeCommands() {
        if (commandMap == null || registeredCommands.isEmpty()) {
            registeredCommands.clear();
            return;
        }

        Map<String, Command> knownCommands = knownCommands();
        for (DynamicBridgeCommand command : registeredCommands) {
            command.unregister(commandMap);
            if (knownCommands != null) {
                removeKnownCommand(knownCommands, command.getName(), command);
                removeKnownCommand(knownCommands, FALLBACK_PREFIX + ":" + command.getName(), command);
                for (String alias : command.getAliases()) {
                    removeKnownCommand(knownCommands, alias, command);
                    removeKnownCommand(knownCommands, FALLBACK_PREFIX + ":" + alias, command);
                }
            }
        }
        registeredCommands.clear();
    }

    private void removeKnownCommand(Map<String, Command> knownCommands, String label, Command command) {
        Command current = knownCommands.get(label.toLowerCase(Locale.ROOT));
        if (current == command) {
            knownCommands.remove(label.toLowerCase(Locale.ROOT));
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Command> knownCommands() {
        Class<?> type = commandMap.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField("knownCommands");
                field.setAccessible(true);
                Object value = field.get(commandMap);
                if (value instanceof Map<?, ?> map) {
                    return (Map<String, Command>) map;
                }
            } catch (ReflectiveOperationException ignored) {
                type = type.getSuperclass();
            }
        }
        return null;
    }

    private boolean isCommandOwnedByAnotherPlugin(String label) {
        Command existing = commandMap.getCommand(label.toLowerCase(Locale.ROOT));
        return existing != null && !(existing instanceof DynamicBridgeCommand);
    }

    private CommandMap resolveCommandMap() {
        try {
            Method method = Bukkit.getServer().getClass().getMethod("getCommandMap");
            Object value = method.invoke(Bukkit.getServer());
            if (value instanceof CommandMap map) {
                return map;
            }
        } catch (ReflectiveOperationException ignored) {
            // Handled below.
        }
        return null;
    }

    private void syncCommandTree() {
        if (!getConfig().getBoolean("settings.sync-command-tree-after-registration", true)) {
            return;
        }
        try {
            Method method;
            try {
                method = Bukkit.getServer().getClass().getMethod("syncCommands");
            } catch (NoSuchMethodException ignored) {
                method = Bukkit.getServer().getClass().getDeclaredMethod("syncCommands");
                method.setAccessible(true);
            }
            method.invoke(Bukkit.getServer());
        } catch (ReflectiveOperationException ignored) {
            getLogger().info("Command tree sync is not available on this platform; online players may need to relog after reload.");
        }
    }

    private void sendStatus(CommandSender sender) {
        send(sender, "&7Registered bridge commands: &b" + registeredCommands.size());
        for (DynamicBridgeCommand command : registeredCommands) {
            send(sender, "&8- &b/" + command.getName() + " &7menu=&f" + command.definition().menu()
                    + (command.getAliases().isEmpty() ? "" : " &7aliases=&f" + command.getAliases()));
        }
    }

    private String normalizeCommandName(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private boolean isValidCommandName(String value) {
        return value != null && COMMAND_NAME.matcher(value).matches();
    }

    private String message(String key) {
        return getConfig().getString("messages." + key, "");
    }

    private void send(CommandSender sender, String message) {
        String prefix = getConfig().getString("messages.prefix", "");
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', prefix + message));
    }
}
