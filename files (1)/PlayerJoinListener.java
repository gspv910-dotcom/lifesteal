package dev.lifesteal.listeners;

import dev.lifesteal.LifeStealPlugin;
import dev.lifesteal.managers.HeartManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener implements Listener {

    private final LifeStealPlugin plugin;
    private final HeartManager heartManager;

    public PlayerJoinListener(LifeStealPlugin plugin) {
        this.plugin = plugin;
        this.heartManager = plugin.getHeartManager();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Only run for first-time players
        // Returning players keep whatever hearts they had (stored in the attribute system)
        if (!player.hasPlayedBefore()) {
            heartManager.initPlayer(player);
        }
    }
}
