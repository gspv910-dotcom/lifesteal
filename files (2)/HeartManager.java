package dev.lifesteal.managers;

import dev.lifesteal.LifeStealPlugin;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;

public class HeartManager {

    // -------------------------------------------------------
    //  Constants — hardcoded as requested
    // -------------------------------------------------------

    /** The absolute maximum hearts any player can have. */
    public static final int MAX_HEARTS = 20;

    /** The floor. Players can never go below 1 heart (no elimination). */
    public static final int MIN_HEARTS = 1;

    // -------------------------------------------------------
    //  Fields
    // -------------------------------------------------------

    private final LifeStealPlugin plugin;
    private final int defaultHearts;
    private final NamespacedKey heartItemKey;
    private final NamespacedKey recipeKey;

    // -------------------------------------------------------
    //  Constructor
    // -------------------------------------------------------

    public HeartManager(LifeStealPlugin plugin) {
        this.plugin        = plugin;
        this.defaultHearts = plugin.getConfig().getInt("default-hearts", 10);
        this.heartItemKey  = new NamespacedKey(plugin, "lifesteal_heart");
        this.recipeKey     = new NamespacedKey(plugin, "lifesteal_heart_recipe");

        registerHeartRecipe();
    }

    // -------------------------------------------------------
    //  Heart Read / Write
    // -------------------------------------------------------

    /**
     * Returns the player's current max-health expressed in hearts (hp / 2).
     */
    public int getHearts(Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (attr == null) return defaultHearts;
        return (int) Math.round(attr.getBaseValue() / 2.0);
    }

    /**
     * Sets the player's max-health, clamped between MIN_HEARTS (1) and MAX_HEARTS (20).
     * Also reduces current HP if it now exceeds the new max.
     */
    public void setHearts(Player player, int hearts) {
        int clamped = Math.max(MIN_HEARTS, Math.min(MAX_HEARTS, hearts));
        AttributeInstance attr = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (attr == null) return;

        double newMax = clamped * 2.0;
        attr.setBaseValue(newMax);

        // Prevent HP from exceeding new max (e.g. after a heart is removed)
        if (player.getHealth() > newMax) {
            player.setHealth(newMax);
        }

        sendActionBar(player, color("&c❤ &fHearts: &c" + clamped + " &7/ &c" + MAX_HEARTS));
    }

    /**
     * Initialises a brand-new player to the configured default hearts.
     */
    public void initPlayer(Player player) {
        setHearts(player, defaultHearts);
        player.sendMessage(color("&aWelcome to &c&lLifeSteal&a! You start with &c❤ "
                + defaultHearts + " &ahearts. Max is &c❤ " + MAX_HEARTS + "&a."));
    }

    // -------------------------------------------------------
    //  Convenience modifiers
    // -------------------------------------------------------

    /**
     * Adds one heart. Returns true if successful, false if already at MAX_HEARTS.
     */
    public boolean addHeart(Player player) {
        int current = getHearts(player);
        if (current >= MAX_HEARTS) {
            player.sendMessage(color("&cYou are already at the maximum of &4❤ " + MAX_HEARTS + " &chearts!"));
            return false;
        }
        setHearts(player, current + 1);
        player.sendMessage(color("&a&l+ 1 Heart! &7You now have &c❤ " + getHearts(player) + " &7/ &c" + MAX_HEARTS + " &7hearts."));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);
        return true;
    }

    /**
     * Removes one heart from a player who was killed by another player.
     * If the player is already at MIN_HEARTS (1), their hearts stay at 1.
     * They still respawn normally — just no further loss.
     */
    public boolean removeHeart(Player player) {
        int current = getHearts(player);
        if (current <= MIN_HEARTS) {
            // Already at floor — clamp and do nothing else
            setHearts(player, MIN_HEARTS);
            player.sendMessage(color("&7You died but kept your last heart."));
            return false;
        }
        setHearts(player, current - 1);
        int after = getHearts(player);
        player.sendMessage(color("&c&l- 1 Heart! &7You now have &c❤ " + after + " &7/ &c" + MAX_HEARTS + " &7hearts."));

        // Warn the player if they're now at 1 heart (PvP will be disabled)
        if (after <= MIN_HEARTS) {
            player.sendMessage(color("&4&l⚠ WARNING: &cYou are at &41 heart&c! PvP has been disabled for you."));
            player.sendMessage(color("&7Craft or collect a &c❤ Heart &7to re-enable PvP."));
        }

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 0.5f);
        return true;
    }

    // -------------------------------------------------------
    //  PvP protection check
    // -------------------------------------------------------

    /**
     * Returns true when the player is at 1 heart — PvP should be blocked for them.
     */
    public boolean isAtMinHearts(Player player) {
        return getHearts(player) <= MIN_HEARTS;
    }

    // -------------------------------------------------------
    //  Heart Item
    // -------------------------------------------------------

    /**
     * Creates the LifeSteal heart item (custom Totem with PDC tag).
     *
     * Crafting layout requested:
     *
     *   [  ] [N ] [  ]      N = Netherite Ingot
     *   [D ] [T ] [I ]      T = Totem of Undying (centre)
     *   [  ] [G ] [  ]      D = Diamond (west), I = Iron Ingot (east), G = Gold Block (south)
     */
    public ItemStack createHeartItem(int amount) {
        ItemStack item = new ItemStack(Material.TOTEM_OF_UNDYING, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(color("&c&l❤ Heart"));
        meta.setLore(Arrays.asList(
                color("&7Right-click to consume this heart."),
                color("&7Grants you &c+1 max heart&7."),
                color(""),
                color("&8Max hearts: &c" + MAX_HEARTS)
        ));

        // Tag so we can identify it later
        meta.getPersistentDataContainer().set(heartItemKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Returns true if the given ItemStack is a LifeSteal heart item.
     */
    public boolean isHeartItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.getPersistentDataContainer().has(heartItemKey, PersistentDataType.BYTE);
    }

    // -------------------------------------------------------
    //  Crafting Recipe
    // -------------------------------------------------------

    /**
     * Registers the shaped crafting recipe for the heart item.
     *
     * Shape (3×3 grid):
     *   row 1:  _  N  _
     *   row 2:  D  T  I
     *   row 3:  _  G  _
     *
     *   N = Netherite Ingot
     *   T = Totem of Undying  (centre)
     *   D = Diamond Block     (west  / left)
     *   I = Iron Block        (east  / right)
     *   G = Gold Block        (south / bottom)
     */
    private void registerHeartRecipe() {
        // Remove stale recipe on reload
        Bukkit.removeRecipe(recipeKey);

        ShapedRecipe recipe = new ShapedRecipe(recipeKey, createHeartItem(1));

        recipe.shape(
                " N ",   // row 1: Netherite Ingot top-centre
                "DTI",   // row 2: Diamond | Totem | Iron
                " G "    // row 3: Gold Block bottom-centre
        );

        recipe.setIngredient('N', Material.NETHERITE_INGOT);
        recipe.setIngredient('T', Material.TOTEM_OF_UNDYING);
        recipe.setIngredient('D', Material.DIAMOND_BLOCK);
        recipe.setIngredient('I', Material.IRON_BLOCK);
        recipe.setIngredient('G', Material.GOLD_BLOCK);

        Bukkit.addRecipe(recipe);
        plugin.getLogger().info("[LifeSteal] Heart crafting recipe registered.");
    }

    // -------------------------------------------------------
    //  Utility
    // -------------------------------------------------------

    public String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    private void sendActionBar(Player player, String msg) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(msg));
    }
}
