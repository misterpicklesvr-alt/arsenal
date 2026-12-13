package dev.arsenal;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.SmallFireball;
import org.bukkit.entity.Tameable;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Implements every weapon's right-click ability and on-hit passive. */
public final class Abilities {
    private final Plugin plugin;
    /** True while we deal damage ourselves, so our own damage does not re-trigger passives. */
    private boolean busy;

    public Abilities(Plugin plugin) {
        this.plugin = plugin;
    }

    public boolean isBusy() {
        return busy;
    }

    // ------------------------------------------------------------------ active abilities

    /** Casts the weapon's right-click ability. Returns true if it fired (so the cooldown should start). */
    public boolean cast(Player p, Weapon w) {
        return switch (w) {
            case STORMCALLER -> thunderCall(p);
            case EMBERFANG -> hellfireBolt(p);
            case FROSTBRAND -> frostNova(p);
            case NIGHTFANG -> shadowVeil(p);
            case VOIDREAPER -> riftStep(p);
            case GRAVITY_HAMMER -> gravitySlam(p);
            case PHANTOM_BOW -> false;
        };
    }

    private boolean thunderCall(Player p) {
        Block target = p.getTargetBlockExact(30);
        if (target == null) {
            fail(p, "No target in range.");
            return false;
        }
        Location at = target.getLocation().add(0.5, 1, 0.5);
        World world = at.getWorld();
        world.strikeLightningEffect(at); // visual + sound only: no fire, no block damage
        world.spawnParticle(Particle.ELECTRIC_SPARK, at, 60, 1.2, 1.5, 1.2, 0.2);
        for (LivingEntity le : targetsNear(p, at, 3, 3, 3)) {
            hurt(p, le, 10);
            le.setVelocity(le.getVelocity().add(new Vector(0, 0.35, 0)));
        }
        return true;
    }

    private boolean hellfireBolt(Player p) {
        Vector velocity = p.getEyeLocation().getDirection().multiply(1.6);
        SmallFireball fireball = p.launchProjectile(SmallFireball.class, velocity);
        fireball.setIsIncendiary(false); // ignites what it hits, but does not light blocks
        p.getWorld().playSound(p.getLocation(), "minecraft:entity.blaze.shoot", 1f, 0.8f);
        return true;
    }

    private boolean frostNova(Player p) {
        Location c = p.getLocation();
        World world = c.getWorld();
        for (LivingEntity le : targetsNear(p, c, 5, 3, 5)) {
            hurt(p, le, 4);
            le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 2));
            le.setFreezeTicks(le.getMaxFreezeTicks());
        }
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            for (double r = 1; r <= 5; r += 1) {
                world.spawnParticle(Particle.SNOWFLAKE,
                        c.getX() + Math.cos(a) * r, c.getY() + 0.2, c.getZ() + Math.sin(a) * r,
                        1, 0, 0.1, 0, 0.02);
            }
        }
        world.playSound(c, "minecraft:block.glass.break", 1.2f, 0.6f);
        return true;
    }

    private boolean shadowVeil(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 120, 0, false, false));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 120, 1));
        Location l = p.getLocation().add(0, 1, 0);
        p.getWorld().spawnParticle(Particle.LARGE_SMOKE, l, 40, 0.4, 0.6, 0.4, 0.02);
        p.getWorld().playSound(p.getLocation(), "minecraft:entity.evoker.cast_spell", 1f, 0.7f);
        return true;
    }

    private boolean riftStep(Player p) {
        Location start = p.getLocation();
        Vector dir = start.getDirection().normalize();
        Location best = start.clone();
        for (double d = 0.5; d <= 8; d += 0.5) {
            Location c = start.clone().add(dir.clone().multiply(d));
            if (!c.getBlock().isPassable() || !c.clone().add(0, 1, 0).getBlock().isPassable()) break;
            best = c;
        }
        if (best.distanceSquared(start) < 1) {
            fail(p, "Path blocked.");
            return false;
        }
        World world = start.getWorld();
        world.spawnParticle(Particle.REVERSE_PORTAL, start.clone().add(0, 1, 0), 50, 0.3, 0.6, 0.3, 0.3);
        p.teleport(best);
        p.setFallDistance(0);
        world.spawnParticle(Particle.REVERSE_PORTAL, best.clone().add(0, 1, 0), 50, 0.3, 0.6, 0.3, 0.3);
        world.playSound(best, "minecraft:entity.enderman.teleport", 1f, 1.2f);
        return true;
    }

    private boolean gravitySlam(Player p) {
        Location c = p.getLocation();
        World world = c.getWorld();
        for (LivingEntity le : targetsNear(p, c, 5, 3, 5)) {
            hurt(p, le, 6);
            Vector away = le.getLocation().toVector().subtract(c.toVector()).setY(0);
            if (away.lengthSquared() > 0.0001) away.normalize().multiply(0.5);
            le.setVelocity(away.setY(1.0));
        }
        world.spawnParticle(Particle.EXPLOSION, c, 1);
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            world.spawnParticle(Particle.CLOUD,
                    c.getX() + Math.cos(a) * 4, c.getY() + 0.2, c.getZ() + Math.sin(a) * 4,
                    1, 0, 0.05, 0, 0.05);
        }
        world.playSound(c, "minecraft:entity.generic.explode", 1f, 0.7f);
        return true;
    }

    // ------------------------------------------------------------------ passives

    /** Applies the weapon's on-hit passive. Runs from the damage event, so the event may be modified. */
    public void onHit(Player p, LivingEntity t, Weapon w, EntityDamageByEntityEvent e) {
        World world = t.getWorld();
        Location mid = t.getLocation().add(0, t.getHeight() / 2, 0);
        switch (w) {
            case STORMCALLER -> {
                if (ThreadLocalRandom.current().nextDouble() < 0.20) {
                    world.strikeLightningEffect(t.getLocation());
                    world.spawnParticle(Particle.ELECTRIC_SPARK, mid, 30, 0.4, 0.6, 0.4, 0.15);
                    e.setDamage(e.getDamage() + 5);
                }
            }
            case EMBERFANG -> {
                t.setFireTicks(Math.max(t.getFireTicks(), 100));
                world.spawnParticle(Particle.FLAME, mid, 15, 0.3, 0.5, 0.3, 0.03);
            }
            case FROSTBRAND -> {
                t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1));
                t.setFreezeTicks(t.getMaxFreezeTicks());
                world.spawnParticle(Particle.SNOWFLAKE, mid, 20, 0.3, 0.5, 0.3, 0.03);
            }
            case NIGHTFANG -> {
                if (isBehind(p, t)) {
                    e.setDamage(e.getDamage() * 1.75);
                    world.spawnParticle(Particle.CRIT, mid, 25, 0.3, 0.5, 0.3, 0.3);
                    world.playSound(mid, "minecraft:entity.player.attack.crit", 1f, 0.8f);
                    p.sendActionBar(Component.text("Backstab!", NamedTextColor.DARK_PURPLE));
                }
            }
            case VOIDREAPER -> {
                t.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 0));
                heal(p, e.getFinalDamage() * 0.25);
                world.spawnParticle(Particle.SOUL, mid, 10, 0.3, 0.5, 0.3, 0.02);
            }
            case GRAVITY_HAMMER -> {
                // Knockback is applied after the event, so lift the target one tick later.
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (t.isValid()) t.setVelocity(t.getVelocity().setY(0.45));
                });
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ helpers

    private void heal(Player p, double amount) {
        AttributeInstance max = p.getAttribute(Attribute.MAX_HEALTH);
        double cap = max == null ? 20.0 : max.getValue();
        p.setHealth(Math.min(cap, p.getHealth() + amount));
    }

    private boolean isBehind(Player attacker, LivingEntity victim) {
        Vector a = attacker.getLocation().getDirection().setY(0);
        Vector b = victim.getLocation().getDirection().setY(0);
        if (a.lengthSquared() < 0.0001 || b.lengthSquared() < 0.0001) return false;
        return a.normalize().dot(b.normalize()) > 0.35;
    }

    private void hurt(Player source, LivingEntity target, double amount) {
        busy = true;
        try {
            target.setNoDamageTicks(0); // make sure ability damage is not swallowed by invulnerability frames
            target.damage(amount, source);
        } finally {
            busy = false;
        }
    }

    private void fail(Player p, String message) {
        p.sendActionBar(Component.text(message, NamedTextColor.RED));
    }

    /** Valid ability targets near a point: living, not the caster, not their pets, not spectators/creative players. */
    public List<LivingEntity> targetsNear(Player owner, Location center, double rx, double ry, double rz) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : center.getWorld().getNearbyEntities(center, rx, ry, rz)) {
            if (isTarget(owner, e)) out.add((LivingEntity) e);
        }
        return out;
    }

    public boolean isTarget(Player owner, Entity e) {
        if (!(e instanceof LivingEntity le) || e.equals(owner) || e instanceof ArmorStand || le.isDead()) {
            return false;
        }
        if (e instanceof Player other
                && (other.getGameMode() == GameMode.CREATIVE || other.getGameMode() == GameMode.SPECTATOR)) {
            return false;
        }
        if (e instanceof Tameable t && t.isTamed() && t.getOwner() != null
                && t.getOwner().getUniqueId().equals(owner.getUniqueId())) {
            return false;
        }
        return true;
    }
}
