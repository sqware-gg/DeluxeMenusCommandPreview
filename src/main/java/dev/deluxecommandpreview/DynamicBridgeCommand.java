package dev.deluxecommandpreview;

import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

final class DynamicBridgeCommand extends Command {
    private final DeluxeMenusCommandPreviewPlugin plugin;
    private final BridgeCommandDefinition definition;

    DynamicBridgeCommand(DeluxeMenusCommandPreviewPlugin plugin, BridgeCommandDefinition definition, List<String> aliases) {
        super(definition.command(), definition.description(), definition.usage(), aliases);
        this.plugin = plugin;
        this.definition = definition;
        if (!definition.permission().isBlank()) {
            setPermission(definition.permission());
        }
    }

    BridgeCommandDefinition definition() {
        return definition;
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        plugin.executeBridgeCommand(sender, definition, commandLabel, args);
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        return List.of();
    }
}
