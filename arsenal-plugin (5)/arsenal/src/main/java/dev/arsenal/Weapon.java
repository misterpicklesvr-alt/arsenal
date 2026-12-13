package dev.arsenal;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;

import java.util.Locale;

/** Every custom weapon in the plugin. */
public enum Weapon {
    STORMCALLER("Stormcaller", Material.DIAMOND_SWORD, NamedTextColor.AQUA, 7, 1.6,
            "Thunder Call", 10,
            "20% chance to smite foes with lightning for +5 damage.",
            "Call a lightning strike down on the block you are looking at."),
    EMBERFANG("Emberfang", Material.GOLDEN_SWORD, NamedTextColor.GOLD, 6, 1.8,
            "Hellfire Bolt", 4,
            "Sets targets ablaze.",
            "Hurl a fireball that ignites enemies without burning the world."),
    FROSTBRAND("Frostbrand", Material.IRON_SWORD, NamedTextColor.BLUE, 6, 1.6,
            "Frost Nova", 12,
            "Chills targets, slowing and freezing them.",
            "Release a frost shockwave that damages and slows nearby enemies."),
    NIGHTFANG("Nightfang", Material.STONE_SWORD, NamedTextColor.DARK_PURPLE, 4, 3.0,
            "Shadow Veil", 20,
            "Backstabs deal 175% damage.",
            "Vanish and surge forward: invisibility and speed for 6 seconds."),
    VOIDREAPER("Voidreaper", Material.NETHERITE_HOE, NamedTextColor.LIGHT_PURPLE, 8, 1.2,
            "Rift Step", 6,
            "Withers targets and steals 25% of damage dealt as health.",
            "Tear a rift and blink up to 8 blocks forward."),
    GRAVITY_HAMMER("Graviton Hammer", Material.MACE, NamedTextColor.GREEN, 9, 0.7,
            "Gravity Slam", 9,
            "Hits pop enemies slightly off the ground.",
            "Slam the ground, damaging and launching everything nearby."),
    PHANTOM_BOW("Phantom Bow", Material.BOW, NamedTextColor.WHITE, 0, 0,
            "Precision Shot", 0,
            "Arrows home in on the nearest enemy in front of them.",
            "Sneak while shooting for a piercing, harder-hitting arrow that does not home.");

    private final String displayName;
    private final Material material;
    private final NamedTextColor color;
    private final double damage;
    private final double speed;
    private final String ability;
    private final int cooldownSeconds;
    private final String passive;
    private final String active;

    Weapon(String displayName, Material material, NamedTextColor color, double damage, double speed,
           String ability, int cooldownSeconds, String passive, String active) {
        this.displayName = displayName;
        this.material = material;
        this.color = color;
        this.damage = damage;
        this.speed = speed;
        this.ability = ability;
        this.cooldownSeconds = cooldownSeconds;
        this.passive = passive;
        this.active = active;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String displayName() { return displayName; }
    public Material material() { return material; }
    public NamedTextColor color() { return color; }
    /** Total attack damage shown on the tooltip (0 = leave vanilla stats alone). */
    public double damage() { return damage; }
    /** Attacks per second (0 = leave vanilla stats alone). */
    public double speed() { return speed; }
    public String ability() { return ability; }
    public int cooldownSeconds() { return cooldownSeconds; }
    public String passive() { return passive; }
    public String active() { return active; }

    public static Weapon byId(String id) {
        if (id == null) return null;
        for (Weapon w : values()) {
            if (w.id().equalsIgnoreCase(id)) return w;
        }
        return null;
    }
}
