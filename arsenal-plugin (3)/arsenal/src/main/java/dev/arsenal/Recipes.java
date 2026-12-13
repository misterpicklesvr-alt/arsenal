package dev.arsenal;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Optional crafting recipes for each weapon. */
public final class Recipes {
    private final Plugin plugin;
    private final WeaponItems items;
    private final List<NamespacedKey> registered = new ArrayList<>();

    public Recipes(Plugin plugin, WeaponItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void registerAll() {
        add(Weapon.STORMCALLER, new String[]{"CLC", " S ", " L "},
                Map.of('C', Material.COPPER_BLOCK, 'L', Material.LIGHTNING_ROD, 'S', Material.DIAMOND_SWORD));
        add(Weapon.EMBERFANG, new String[]{"BMB", " S ", " B "},
                Map.of('B', Material.BLAZE_ROD, 'M', Material.MAGMA_CREAM, 'S', Material.GOLDEN_SWORD));
        add(Weapon.FROSTBRAND, new String[]{"BAB", " S ", " A "},
                Map.of('B', Material.BLUE_ICE, 'A', Material.AMETHYST_SHARD, 'S', Material.IRON_SWORD));
        add(Weapon.NIGHTFANG, new String[]{"EOE", " S ", " O "},
                Map.of('E', Material.ENDER_PEARL, 'O', Material.OBSIDIAN, 'S', Material.STONE_SWORD));
        add(Weapon.VOIDREAPER, new String[]{"NEN", " H ", " N "},
                Map.of('N', Material.NETHERITE_SCRAP, 'E', Material.ENDER_EYE, 'H', Material.NETHERITE_HOE));
        add(Weapon.GRAVITY_HAMMER, new String[]{"IHI", " M ", " I "},
                Map.of('I', Material.IRON_BLOCK, 'H', Material.HEAVY_CORE, 'M', Material.MACE));
        add(Weapon.PHANTOM_BOW, new String[]{"MEM", " B ", " M "},
                Map.of('M', Material.PHANTOM_MEMBRANE, 'E', Material.ENDER_EYE, 'B', Material.BOW));
    }

    private void add(Weapon weapon, String[] shape, Map<Character, Material> ingredients) {
        NamespacedKey key = new NamespacedKey(plugin, "recipe_" + weapon.id());
        ShapedRecipe recipe = new ShapedRecipe(key, items.create(weapon));
        recipe.shape(shape);
        ingredients.forEach(recipe::setIngredient);
        if (Bukkit.addRecipe(recipe)) {
            registered.add(key);
        }
    }

    public void unregisterAll() {
        for (NamespacedKey key : registered) {
            Bukkit.removeRecipe(key);
        }
        registered.clear();
    }
}
