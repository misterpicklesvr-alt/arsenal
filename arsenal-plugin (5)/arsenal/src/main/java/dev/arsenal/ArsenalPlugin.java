package dev.arsenal;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class ArsenalPlugin extends JavaPlugin {
    private Recipes recipes;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        WeaponItems items = new WeaponItems(this, getConfig().getBoolean("unbreakable", true),
                getConfig().getBoolean("custom-textures", true));
        Abilities abilities = new Abilities(this);
        Cooldowns cooldowns = new Cooldowns();

        getServer().getPluginManager().registerEvents(new WeaponListener(this, items, abilities, cooldowns), this);

        PluginCommand cmd = getCommand("arsenal");
        if (cmd != null) {
            ArsenalCommand handler = new ArsenalCommand(items);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        if (getConfig().getBoolean("recipes", true)) {
            recipes = new Recipes(this, items);
            recipes.registerAll();
        }

        getLogger().info("Arsenal " + getPluginMeta().getVersion() + " enabled with " + Weapon.values().length
                + " weapons. Custom textures: " + (getConfig().getBoolean("custom-textures", true) ? "ON" : "OFF"));
    }

    @Override
    public void onDisable() {
        if (recipes != null) {
            recipes.unregisterAll();
        }
    }
}
