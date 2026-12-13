package dev.arsenal;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.bukkit.Particle;

import java.util.Locale;

public final class WeaponListener implements Listener {
    private final Plugin plugin;
    private final WeaponItems items;
    private final Abilities abilities;
    private final Cooldowns cooldowns;

    public WeaponListener(Plugin plugin, WeaponItems items, Abilities abilities, Cooldowns cooldowns) {
        this.plugin = plugin;
        this.items = items;
        this.abilities = abilities;
        this.cooldowns = cooldowns;
    }

    /** Right-click abilities. */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        if (event.useItemInHand() == Event.Result.DENY) return; // e.g. region protection said no

        Player p = event.getPlayer();
        Weapon w = items.identify(event.getItem());
        if (w == null || w == Weapon.PHANTOM_BOW) return;

        // Let players still open chests, doors, etc. unless they are sneaking.
        if (action == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                && event.getClickedBlock().getType().isInteractable() && !p.isSneaking()) {
            return;
        }

        event.setCancelled(true); // stops hoe tilling, axe stripping, etc.

        long left = cooldowns.remainingMillis(p.getUniqueId(), w);
        if (left > 0) {
            p.sendActionBar(Component.text(
                    w.ability() + " ready in " + String.format(Locale.ROOT, "%.1fs", left / 1000.0),
                    NamedTextColor.RED));
            return;
        }
        if (abilities.cast(p, w)) {
            cooldowns.start(p.getUniqueId(), w);
            p.sendActionBar(Component.text(w.ability() + "!", w.color()));
        }
    }

    /** On-hit passives for melee weapons. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (abilities.isBusy()) return;
        if (!(event.getDamager() instanceof Player p)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;

        Weapon w = items.identify(p.getInventory().getItemInMainHand());
        if (w == null || w == Weapon.PHANTOM_BOW) return;
        abilities.onHit(p, target, w, event);
    }

    /** Phantom Bow: homing arrows, or piercing precision arrows while sneaking. */
    @EventHandler(ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player p)) return;
        if (items.identify(event.getBow()) != Weapon.PHANTOM_BOW) return;
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;

        if (p.isSneaking()) {
            arrow.setDamage(arrow.getDamage() * 1.5);
            arrow.setPierceLevel(2);
            return;
        }
        startHoming(p, arrow);
    }

    private void startHoming(Player shooter, AbstractArrow arrow) {
        new BukkitRunnable() {
            int ticks = 0;
            LivingEntity lock = null;

            @Override
            public void run() {
                Vector vel = arrow.getVelocity();
                if (!arrow.isValid() || ticks++ > 100 || vel.lengthSquared() < 0.05) {
                    cancel();
                    return;
                }
                if (lock == null || !lock.isValid() || lock.isDead()) {
                    lock = findTarget(shooter, arrow, vel);
                }
                if (lock != null) {
                    double speed = vel.length();
                    Vector desired = lock.getBoundingBox().getCenter().subtract(arrow.getLocation().toVector());
                    if (desired.lengthSquared() > 0.0001) {
                        Vector steered = vel.clone().normalize().multiply(0.7)
                                .add(desired.normalize().multiply(0.3));
                        if (steered.lengthSquared() > 0.0001) {
                            arrow.setVelocity(steered.normalize().multiply(speed));
                        }
                    }
                }
                arrow.getWorld().spawnParticle(Particle.WITCH, arrow.getLocation(), 2, 0.03, 0.03, 0.03, 0);
            }
        }.runTaskTimer(plugin, 2L, 1L);
    }

    /** Nearest valid living entity roughly in front of the arrow. */
    private LivingEntity findTarget(Player shooter, AbstractArrow arrow, Vector vel) {
        Vector heading = vel.clone().normalize();
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : arrow.getNearbyEntities(12, 12, 12)) {
            if (!abilities.isTarget(shooter, e)) continue;
            LivingEntity le = (LivingEntity) e;
            Vector to = le.getBoundingBox().getCenter().subtract(arrow.getLocation().toVector());
            double dist = to.length();
            if (dist < 0.5 || to.clone().normalize().dot(heading) < 0.4) continue;
            if (dist < bestDist) {
                bestDist = dist;
                best = le;
            }
        }
        return best;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        items.refreshAll(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.clear(event.getPlayer().getUniqueId());
    }
}
