package dev.deluxecommandpreview;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

final class DeluxeMenusBridge {
    private final JavaPlugin plugin;
    private final Set<String> warned = new HashSet<>();

    DeluxeMenusBridge(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    boolean openMenu(Player player, String menuName) {
        if (menuName == null || menuName.isBlank()) {
            return false;
        }

        Plugin deluxeMenus = plugin.getServer().getPluginManager().getPlugin("DeluxeMenus");
        if (deluxeMenus == null || !deluxeMenus.isEnabled()) {
            warnOnce("missing", "DeluxeMenus is not enabled; using fallback commands where configured.");
            return false;
        }

        try {
            Class<?> menuClass = Class.forName("com.extendedclip.deluxemenus.menu.Menu");
            Method getMenuByName = menuClass.getMethod("getMenuByName", String.class);
            Object menu = getMenuByName.invoke(null, menuName);
            if (menu == null) {
                warnOnce("unknown-menu:" + menuName, "DeluxeMenus menu '" + menuName + "' was not found.");
                return false;
            }

            Method openMenu = menu.getClass().getMethod("openMenu", Player.class);
            openMenu.invoke(menu, player);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            warnOnce("api", "Could not open DeluxeMenus menu through the API: " + e.getMessage());
            return false;
        }
    }

    private void warnOnce(String key, String message) {
        if (warned.add(key)) {
            plugin.getLogger().warning(message);
        }
    }
}
