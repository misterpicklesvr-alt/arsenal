package dev.arsenal;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

/** Builds weapon items and recognises them again via persistent data. */
public final class WeaponItems {
    private final Plugin plugin;
    private final NamespacedKey weaponKey;
    private final boolean unbreakable;
    private final boolean customTextures;

    public WeaponItems(Plugin plugin, boolean unbreakable, boolean customTextures) {
        this.plugin = plugin;
        this.weaponKey = new NamespacedKey(plugin, "weapon");
        this.unbreakable = unbreakable;
        this.customTextures = customTextures;
    }

    public ItemStack create(Weapon w) {
        ItemStack item = new ItemStack(w.material());
        ItemMeta meta = item.getItemMeta();

        meta.displayName(plain(w.displayName(), w.color()));

        List<Component> lore = new ArrayList<>();
        lore.add(labelled("Passive: ", w.passive()));
        String trigger = w.material() == org.bukkit.Material.BOW ? "Sneak + shoot: " : "Right-click: ";
        String cd = w.cooldownSeconds() > 0 ? " (" + w.cooldownSeconds() + "s cooldown)" : "";
        lore.add(labelled(trigger, w.ability() + " - " + w.active() + cd));
        lore.add(Component.empty());
        lore.add(plain("Arsenal Weapon", NamedTextColor.DARK_GRAY));
        meta.lore(lore);

        if (w.damage() > 0) {
            // Custom modifiers replace the vanilla defaults, so set both damage and speed.
            // Base player values are 1.0 damage and 4.0 attack speed.
            meta.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(
                    new NamespacedKey(plugin, "damage_" + w.id()),
                    w.damage() - 1.0,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.MAINHAND));
            meta.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(
                    new NamespacedKey(plugin, "speed_" + w.id()),
                    w.speed() - 4.0,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.MAINHAND));
        }

        meta.setUnbreakable(unbreakable);
        if (customTextures) {
            // Points at assets/arsenal/items/<id>.json in the resource pack.
            meta.setItemModel(new NamespacedKey(plugin, w.id()));
        }
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(weaponKey, PersistentDataType.STRING, w.id());

        item.setItemMeta(meta);
        return item;
    }

    /** Returns the weapon this stack is, or null if it is not an Arsenal weapon. */
    public Weapon identify(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        String id = item.getItemMeta().getPersistentDataContainer().get(weaponKey, PersistentDataType.STRING);
        return Weapon.byId(id);
    }

    /** Re-applies the custom texture to an existing weapon stack. Returns true if it changed. */
    public boolean refresh(ItemStack item) {
        if (!customTextures) return false;
        Weapon w = identify(item);
        if (w == null) return false;
        ItemMeta meta = item.getItemMeta();
        NamespacedKey model = new NamespacedKey(plugin, w.id());
        if (model.equals(meta.getItemModel())) return false;
        meta.setItemModel(model);
        item.setItemMeta(meta);
        return true;
    }

    /** Refreshes every weapon in a player's inventory. Returns how many were updated. */
    public int refreshAll(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        int changed = 0;
        for (ItemStack stack : contents) {
            if (stack != null && refresh(stack)) changed++;
        }
        if (changed > 0) player.getInventory().setContents(contents);
        return changed;
    }

    private static Component plain(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component labelled(String label, String text) {
        return Component.text(label, NamedTextColor.GOLD)
                .append(Component.text(text, NamedTextColor.GRAY))
                .decoration(TextDecoration.ITALIC, false);
    }
}
