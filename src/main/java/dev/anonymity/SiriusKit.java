package dev.anonymity;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.potion.PotionType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sirius's loadout: a Protection V netherite set (gold Eye trim on the
 * chestplate), the Wings Of Sirius elytra and a full elytra-mace kit.
 * A fresh copy is handed out every time the player becomes Sirius.
 *
 * <p>Layout follows the usual elytra-mace meta: dive in on the elytra with
 * rockets, swap the elytra for the chestplate on the way down (right-click
 * the chestplate/elytra in the hotbar), then smash with the Density mace, or
 * the Breach mace against heavy armour. Wind charges re-launch you for another
 * smash; pearls, totems, gapples and splash pots keep you alive.</p>
 */
final class SiriusKit {

    /** Colour palette sampled from the Sirius skin: coral, peach, gold, cream. */
    private static final TextColor[] PALETTE = {
            TextColor.color(0xF5897A),
            TextColor.color(0xF5A97A),
            TextColor.color(0xF5C27A),
            TextColor.color(0xF5DA7A),
            TextColor.color(0xFAF0C8),
    };

    private SiriusKit() {
    }

    /** Wipes the player's inventory and gives them the full, freshly stocked kit. */
    static void equip(Player player) {
        PlayerInventory inv = player.getInventory();
        inv.clear();
        inv.setArmorContents(null);
        inv.setItemInOffHand(null);

        // ---- armour (worn)
        inv.setHelmet(armor(Material.NETHERITE_HELMET, "Helmet of Sirius", null, enchants(
                Enchantment.PROTECTION, 5, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1,
                Enchantment.RESPIRATION, 3, Enchantment.AQUA_AFFINITY, 1)));
        inv.setChestplate(armor(Material.NETHERITE_CHESTPLATE, "Chestplate of Sirius", TrimPattern.EYE, enchants(
                Enchantment.PROTECTION, 5, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1)));
        inv.setLeggings(armor(Material.NETHERITE_LEGGINGS, "Leggings of Sirius", null, enchants(
                Enchantment.PROTECTION, 5, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1,
                Enchantment.SWIFT_SNEAK, 3)));
        inv.setBoots(armor(Material.NETHERITE_BOOTS, "Boots of Sirius", null, enchants(
                Enchantment.PROTECTION, 5, Enchantment.FEATHER_FALLING, 4, Enchantment.DEPTH_STRIDER, 3,
                Enchantment.SOUL_SPEED, 3, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1)));
        inv.setItemInOffHand(new ItemStack(Material.TOTEM_OF_UNDYING));

        // ---- hotbar
        inv.setItem(0, named(Material.NETHERITE_SWORD, "Blade of Sirius", enchants(
                Enchantment.SHARPNESS, 5, Enchantment.FIRE_ASPECT, 2, Enchantment.SWEEPING_EDGE, 3,
                Enchantment.LOOTING, 3, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1)));
        inv.setItem(1, named(Material.MACE, "Mace of Sirius", enchants(
                Enchantment.DENSITY, 5, Enchantment.WIND_BURST, 3, Enchantment.FIRE_ASPECT, 2,
                Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1)));
        inv.setItem(2, named(Material.MACE, "Breach of Sirius", enchants(
                Enchantment.BREACH, 4, Enchantment.WIND_BURST, 3, Enchantment.FIRE_ASPECT, 2,
                Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1)));
        inv.setItem(3, new ItemStack(Material.WIND_CHARGE, 64));
        inv.setItem(4, rockets(64));
        inv.setItem(5, new ItemStack(Material.ENDER_PEARL, 16));
        inv.setItem(6, new ItemStack(Material.GOLDEN_APPLE, 64));
        inv.setItem(7, new ItemStack(Material.TOTEM_OF_UNDYING));
        inv.setItem(8, named(Material.ELYTRA, "Wings Of Sirius", enchants(
                Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1)));

        // ---- inventory row 1: tools and restocks
        inv.setItem(9, named(Material.NETHERITE_AXE, "Axe of Sirius", enchants(
                Enchantment.SHARPNESS, 5, Enchantment.EFFICIENCY, 5, Enchantment.UNBREAKING, 3,
                Enchantment.MENDING, 1)));
        inv.setItem(10, named(Material.SHIELD, "Shield of Sirius", enchants(
                Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1)));
        inv.setItem(11, rockets(64));
        inv.setItem(12, rockets(64));
        inv.setItem(13, new ItemStack(Material.WIND_CHARGE, 64));
        inv.setItem(14, new ItemStack(Material.ENDER_PEARL, 16));
        inv.setItem(15, new ItemStack(Material.ENDER_PEARL, 16));
        inv.setItem(16, new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 16));
        inv.setItem(17, new ItemStack(Material.GOLDEN_CARROT, 64));

        // ---- inventory row 2: spare totems and utility
        for (int slot = 18; slot <= 24; slot++) {
            inv.setItem(slot, new ItemStack(Material.TOTEM_OF_UNDYING));
        }
        inv.setItem(25, new ItemStack(Material.COBWEB, 64));
        inv.setItem(26, new ItemStack(Material.WATER_BUCKET));

        // ---- inventory row 3: potions
        inv.setItem(27, potion(Material.SPLASH_POTION, PotionType.STRONG_STRENGTH));
        inv.setItem(28, potion(Material.SPLASH_POTION, PotionType.STRONG_STRENGTH));
        inv.setItem(29, potion(Material.SPLASH_POTION, PotionType.STRONG_SWIFTNESS));
        inv.setItem(30, potion(Material.SPLASH_POTION, PotionType.STRONG_SWIFTNESS));
        inv.setItem(31, potion(Material.SPLASH_POTION, PotionType.STRONG_HEALING));
        inv.setItem(32, potion(Material.SPLASH_POTION, PotionType.STRONG_HEALING));
        inv.setItem(33, potion(Material.SPLASH_POTION, PotionType.STRONG_TURTLE_MASTER));
        inv.setItem(34, potion(Material.SPLASH_POTION, PotionType.STRONG_REGENERATION));
        inv.setItem(35, potion(Material.POTION, PotionType.LONG_FIRE_RESISTANCE));
    }

    // ------------------------------------------------------------ builders

    private static ItemStack armor(Material material, String name, TrimPattern trim,
                                   Map<Enchantment, Integer> enchants) {
        ItemStack item = named(material, name, enchants);
        if (trim != null) {
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof ArmorMeta armorMeta) {
                armorMeta.setTrim(new ArmorTrim(TrimMaterial.GOLD, trim));
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack named(Material material, String name, Map<Enchantment, Integer> enchants) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(gradient(name));
        enchants.forEach((enchantment, level) -> meta.addEnchant(enchantment, level, true));
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack rockets(int amount) {
        ItemStack item = new ItemStack(Material.FIREWORK_ROCKET, amount);
        FireworkMeta meta = (FireworkMeta) item.getItemMeta();
        meta.setPower(3); // flight duration 3: the longest boost, no explosion damage
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack potion(Material material, PotionType type) {
        ItemStack item = new ItemStack(material);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.setBasePotionType(type);
        item.setItemMeta(meta);
        return item;
    }

    /** Renders text with a per-letter gradient across the skin palette. */
    static Component gradient(String text) {
        Component out = Component.empty().decoration(TextDecoration.ITALIC, false);
        int n = text.length();
        for (int i = 0; i < n; i++) {
            float t = n == 1 ? 0f : (float) i / (n - 1);
            out = out.append(Component.text(text.charAt(i), colorAt(t)));
        }
        return out;
    }

    private static TextColor colorAt(float t) {
        float scaled = t * (PALETTE.length - 1);
        int index = Math.min((int) scaled, PALETTE.length - 2);
        return TextColor.lerp(scaled - index, PALETTE[index], PALETTE[index + 1]);
    }

    /** Small varargs helper: enchant, level, enchant, level, ... preserving order. */
    private static Map<Enchantment, Integer> enchants(Object... pairs) {
        Map<Enchantment, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put((Enchantment) pairs[i], (Integer) pairs[i + 1]);
        }
        return map;
    }
}
