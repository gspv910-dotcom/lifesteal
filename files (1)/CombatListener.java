package dev.lifesteal.listeners;

import dev.lifesteal.LifeStealPlugin;
import dev.lifesteal.managers.HeartManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

public class CombatListener implements Listener {

    private final LifeStealPlugin plugin;
    private final HeartManager heartManager;

    public CombatListener(LifeStealPlugin plugin) {
        this.plugin = plugin;
        this.heartManager = plugin.getHeartManager();
    }

    // -------------------------------------------------------
    //  Block PvP when either participant is at 1 heart
    // -------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        Player victim = getPlayerVictim(event);
        Player attacker = getPlayerAttacker(event);

        if (victim == null || attacker == null) return;
        if (victim.equals(attacker)) return; // self-damage (e.g. /kill) — allow

        // If either party is at 1 heart, deny the hit
        if (heartManager.isAtMinHearts(attacker)) {
            event.setCancelled(true);
            attacker.sendMessage(heartManager.color(
                    "&c&lPvP Disabled! &cYou only have &41 heart&c. "
                  + "Craft or consume a &c❤ Heart &cto re-enable PvP."));
            return;
        }

        if (heartManager.isAtMinHearts(victim)) {
            event.setCancelled(true);
            attacker.sendMessage(heartManager.color(
                    "&7" + victim.getName() + " &conly has &41 heart &cand cannot be attacked."));
        }
    }

    // -------------------------------------------------------
    //  On PvP kill: victim loses heart, killer gains heart
    // -------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = resolveKillerPlayer(victim);

        // Only process player-vs-player kills
        // Natural deaths (lava, drowning, mobs, fall, etc.) are ignored
        if (killer == null || killer.equals(victim)) return;

        // ---- Victim loses 1 heart (capped at 1, no elimination) ----
        heartManager.removeHeart(victim);

        // ---- Killer gains 1 heart (capped at 20) ----
        int killerBefore = heartManager.getHearts(killer);
        if (killerBefore < HeartManager.MAX_HEARTS) {
            heartManager.addHeart(killer);
            killer.sendMessage(heartManager.color(
                    "&aYou killed &f" + victim.getName()
                  + " &aand gained a heart! &c❤ "
                  + heartManager.getHearts(killer) + " &7/ &c" + HeartManager.MAX_HEARTS));
        } else {
            killer.sendMessage(heartManager.color(
                    "&aYou killed &f" + victim.getName()
                  + " &abut you are already at max hearts (&c❤ " + HeartManager.MAX_HEARTS + "&a)."));
        }
    }

    // -------------------------------------------------------
    //  Helpers — resolve attacker / victim as Players
    // -------------------------------------------------------

    /**
     * Returns the Player victim of the event, or null if victim is not a player.
     */
    private Player getPlayerVictim(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player) {
            return (Player) event.getEntity();
        }
        return null;
    }

    /**
     * Returns the Player attacker, unwrapping projectiles if needed.
     * Returns null if the damage source is not ultimately a player.
     */
    private Player getPlayerAttacker(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();

        if (damager instanceof Player) {
            return (Player) damager;
        }

        // Arrow / trident / snowball etc.
        if (damager instanceof Projectile) {
            Projectile proj = (Projectile) damager;
            if (proj.getShooter() instanceof Player) {
                return (Player) proj.getShooter();
            }
        }

        return null;
    }

    /**
     * Resolves the Player who delivered the killing blow to a dead player.
     * Handles both melee and projectile kills.
     * Returns null if the kill was NOT by a player (mob, lava, fall, drowning, etc.).
     */
    private Player resolveKillerPlayer(Player victim) {
        // getKiller() returns the last Player to hit this entity within 3 seconds
        return victim.getKiller();
    }
}
