package dev.lifesteal.listeners;

import dev.lifesteal.LifeStealPlugin;
import dev.lifesteal.managers.HeartManager;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class HeartItemListener implements Listener {

    private final LifeStealPlugin plugin;
    private final HeartManager heartManager;

    public HeartItemListener(LifeStealPlugin plugin) {
        this.plugin = plugin;
        this.heartManager = plugin.getHeartManager();
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Ignore off-hand firing to prevent double-trigger
        if (event.getHand() == EquipmentSlot.OFF_HAND) return;

        // Only care about right-click actions
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (!heartManager.isHeartItem(item)) return;

        // Always cancel so the totem doesn't do anything weird
        event.setCancelled(true);

        // Already at cap?
        if (heartManager.getHearts(player) >= HeartManager.MAX_HEARTS) {
            player.sendMessage(heartManager.color(
                    "&cYou are already at the maximum of &4❤ " + HeartManager.MAX_HEARTS + " &chearts!"));
            return;
        }

        // Consume one item from the stack
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        }

        // Add the heart
        int before = heartManager.getHearts(player);
        heartManager.addHeart(player);
        int after = heartManager.getHearts(player);

        // Feedback
        player.sendMessage(heartManager.color(
                "&aYou consumed a &c❤ Heart&a! "
              + "&7(" + before + " → &c" + after + " &7/ &c" + HeartManager.MAX_HEARTS + "&7)"));

        // Fancy effects
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 1, 0), 8, 0.4, 0.4, 0.4, 0);

        // Let the player know PvP is back if they were previously at 1 heart
        if (before <= HeartManager.MIN_HEARTS && after > HeartManager.MIN_HEARTS) {
            player.sendMessage(heartManager.color("&a&lPvP Re-enabled! &aYou now have more than 1 heart."));
        }
    }
}
