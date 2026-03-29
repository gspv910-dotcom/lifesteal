package dev.lifesteal;

import dev.lifesteal.commands.LifeStealCommand;
import dev.lifesteal.listeners.CombatListener;
import dev.lifesteal.listeners.HeartItemListener;
import dev.lifesteal.listeners.PlayerJoinListener;
import dev.lifesteal.managers.HeartManager;
import org.bukkit.plugin.java.JavaPlugin;

public class LifeStealPlugin extends JavaPlugin {

    private static LifeStealPlugin instance;
    private HeartManager heartManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.heartManager = new HeartManager(this);

        getServer().getPluginManager().registerEvents(new CombatListener(this), this);
        getServer().getPluginManager().registerEvents(new HeartItemListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);

        LifeStealCommand cmd = new LifeStealCommand(this);
        getCommand("lifesteal").setExecutor(cmd);
        getCommand("lifesteal").setTabCompleter(cmd);

        getLogger().info("[LifeSteal] Plugin enabled! Max hearts: " + HeartManager.MAX_HEARTS);
    }

    @Override
    public void onDisable() {
        getLogger().info("[LifeSteal] Plugin disabled.");
    }

    public static LifeStealPlugin getInstance() { return instance; }
    public HeartManager getHeartManager()       { return heartManager; }
}
