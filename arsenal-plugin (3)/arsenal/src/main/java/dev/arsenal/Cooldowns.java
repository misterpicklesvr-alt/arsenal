package dev.arsenal;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-player, per-weapon ability cooldowns. Main-thread only. */
public final class Cooldowns {
    private final Map<UUID, Map<Weapon, Long>> expiry = new HashMap<>();

    public long remainingMillis(UUID player, Weapon weapon) {
        Map<Weapon, Long> perWeapon = expiry.get(player);
        if (perWeapon == null) return 0;
        Long end = perWeapon.get(weapon);
        if (end == null) return 0;
        return Math.max(0, end - System.currentTimeMillis());
    }

    public void start(UUID player, Weapon weapon) {
        long end = System.currentTimeMillis() + weapon.cooldownSeconds() * 1000L;
        expiry.computeIfAbsent(player, k -> new EnumMap<>(Weapon.class)).put(weapon, end);
    }

    public void clear(UUID player) {
        expiry.remove(player);
    }
}
