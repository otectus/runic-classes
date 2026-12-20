package com.otectus.runicclasses.kit;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player transient combat memory, isolated per mechanic and cleared on class transitions,
 * death, logout, and server stop (HIGH-03, HIGH-05, MED-03).
 */
public final class CombatMemory {

    /** Bound aggressor record carrying attacker, victim identity, optional pet owner, dimension and time (HIGH-05). */
    public record AggressionRecord(UUID victimId, @Nullable UUID victimOwnerId, ResourceKey<Level> dimension, long tick) {}

    private static final int MAX_AGGRESSORS = 2048;
    private static final int MAX_RECORDS_PER_ATTACKER = 16;
    private static final long MAX_AGGRESSION_AGE_TICKS = 200L;

    private static final Map<UUID, CombatMemory> MEMORY = new ConcurrentHashMap<>();
    private static final Map<UUID, ArrayDeque<AggressionRecord>> AGGRESSORS = new ConcurrentHashMap<>();

    public long lastAttackTick = Long.MIN_VALUE / 2;
    public long lastHurtTick = Long.MIN_VALUE / 2;
    public long lastCombatTick = Long.MIN_VALUE / 2;
    public long lastMoveTick;
    public Vec3 lastPos = Vec3.ZERO;

    /** Monk Stillness pulse tracking (MED-05: explicit server-owned regen cadence without removing foreign effects). */
    public boolean stillnessActive;
    public long stillnessNextPulseTick;

    /** Cleric Mending Touch same-tick drink guard (MED-04). */
    public long lastMendingDrinkTick = Long.MIN_VALUE;

    /** Native Forge XP Bonus fractional carry (1B). */
    public double xpCarry;

    /** Druid Lord of the Grove budgeted chunk-safe scan cursor (MED-03: <= 81 blocks/tick across 5 ticks). */
    public boolean groveScanActive;
    public int groveScanIndex;
    public int groveCenterX;
    public int groveCenterY;
    public int groveCenterZ;
    public int groveRadius;
    public ResourceKey<Level> groveDimension;

    private final Map<String, Long> windows = new HashMap<>();
    private final Map<String, Integer> counters = new HashMap<>();
    private final Map<String, Map<UUID, Long>> perTarget = new HashMap<>();
    private final Map<String, ArrayDeque<Long>> recent = new HashMap<>();

    // Separate per-mechanic streak state so Fighter, Monk, and Rogue NEVER share streakTarget (HIGH-03).
    public UUID battleRhythmTarget;
    public int battleRhythmCount;
    public long battleRhythmLastTick;

    public UUID quiveringTarget;
    public int quiveringCount;
    public long quiveringLastTick;

    public UUID deathmarkTarget;
    public final ArrayDeque<double[]> deathmarkLog = new ArrayDeque<>();

    private CombatMemory() {}

    public static CombatMemory of(Player player) {
        return MEMORY.computeIfAbsent(player.getUUID(), id -> new CombatMemory());
    }

    public static void clear(UUID player) {
        MEMORY.remove(player);
    }

    /** Clears all class-specific combat memory on class change or reset (HIGH-03). */
    public static void onTransition(UUID player) {
        MEMORY.remove(player);
    }

    /** Invalidates position, target streaks, and in-progress scans on dimension change (MED-01). */
    public static void onDimensionChange(UUID player) {
        CombatMemory m = MEMORY.get(player);
        if (m == null) return;
        m.lastPos = Vec3.ZERO;
        m.lastMoveTick = 0L;
        m.stillnessActive = false;
        m.groveScanActive = false;
        m.battleRhythmTarget = null;
        m.battleRhythmCount = 0;
        m.quiveringTarget = null;
        m.quiveringCount = 0;
        m.deathmarkTarget = null;
        m.deathmarkLog.clear();
        m.perTarget.clear();
        m.closePowerWindows();
    }

    public static void onDeath(UUID player) {
        MEMORY.remove(player);
    }

    public static void clearAll() {
        MEMORY.clear();
        AGGRESSORS.clear();
    }

    public static int size() {
        return MEMORY.size();
    }

    // -- windows ---------------------------------------------------------------------------------

    public void open(String key, long until) {
        windows.put(key, until);
    }

    public boolean isOpen(String key, long now) {
        Long until = windows.get(key);
        return until != null && until > now;
    }

    public boolean consume(String key, long now) {
        Long until = windows.remove(key);
        return until != null && until > now;
    }

    public void close(String key) {
        windows.remove(key);
    }

    /** Closes consumable power-armed windows when a power is unequipped or class changes (HIGH-03). */
    public void closePowerWindows() {
        windows.remove("fury_rising");
        windows.remove("last_stand");
        windows.remove("volley_armed");
        windows.remove("beacon");
        windows.remove("grand_working_ready");
        windows.remove("avatar");
        recent.remove("volley_hits");
        recent.remove("grand_working");
        recent.remove("aegis");
        counters.remove("arcane_upwelling");
        counters.remove("arc_capacitor");
        deathmarkLog.clear();
        deathmarkTarget = null;
    }

    // -- counters --------------------------------------------------------------------------------

    public int increment(String key) {
        return counters.merge(key, 1, Integer::sum);
    }

    public void reset(String key) {
        counters.remove(key);
    }

    // -- per target ------------------------------------------------------------------------------

    public long lastOn(String key, Entity target) {
        Map<UUID, Long> map = perTarget.get(key);
        Long at = map == null ? null : map.get(target.getUUID());
        return at == null ? Long.MIN_VALUE / 2 : at;
    }

    public void markOn(String key, Entity target, long now) {
        Map<UUID, Long> map = perTarget.computeIfAbsent(key, k -> new HashMap<>());
        map.put(target.getUUID(), now);
        if (map.size() > 256) {
            map.values().removeIf(t -> now - t > 20 * 60);
            while (map.size() > 256) map.remove(map.keySet().iterator().next());
        }
    }

    // -- "N within T" ----------------------------------------------------------------------------

    public int recordWithin(String key, long now, long windowTicks) {
        ArrayDeque<Long> log = recent.computeIfAbsent(key, k -> new ArrayDeque<>());
        log.addLast(now);
        while (!log.isEmpty() && now - log.peekFirst() > windowTicks) log.pollFirst();
        while (log.size() > 64) log.pollFirst();
        return log.size();
    }

    public void clearWithin(String key) {
        recent.remove(key);
    }

    // -- aggressors (HIGH-05) --------------------------------------------------------------------

    /** Records an entity wounding a specific player or tamed animal with victim identity, owner, dimension, and time. */
    public static void markAggressor(Entity attacker, LivingEntity victim, long now) {
        if (attacker == null || victim == null) return;
        UUID ownerId = (victim instanceof TamableAnimal pet && pet.isTame()) ? pet.getOwnerUUID() : null;
        if (!(victim instanceof Player) && ownerId == null) return;
        ResourceKey<Level> dim = victim.level().dimension();
        ArrayDeque<AggressionRecord> log = AGGRESSORS.computeIfAbsent(attacker.getUUID(), k -> new ArrayDeque<>(4));
        synchronized (log) {
            log.addLast(new AggressionRecord(victim.getUUID(), ownerId, dim, now));
            while (!log.isEmpty() && now - log.peekFirst().tick() > MAX_AGGRESSION_AGE_TICKS) log.pollFirst();
            while (log.size() > MAX_RECORDS_PER_ATTACKER) log.pollFirst();
        }
        if (AGGRESSORS.size() > MAX_AGGRESSORS) {
            AGGRESSORS.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    e.getValue().removeIf(r -> now - r.tick() > MAX_AGGRESSION_AGE_TICKS);
                    return e.getValue().isEmpty();
                }
            });
        }
    }

    /** True if {@code attacker} wounded {@code paladin} or a protected ally of {@code paladin} in this dimension within {@code windowTicks}. */
    public static boolean woundedAllyRecently(Player paladin, Entity attacker, long now, long windowTicks) {
        if (paladin == null || attacker == null) return false;
        ArrayDeque<AggressionRecord> log = AGGRESSORS.get(attacker.getUUID());
        if (log == null) return false;
        ResourceKey<Level> dim = paladin.level().dimension();
        synchronized (log) {
            for (Iterator<AggressionRecord> it = log.iterator(); it.hasNext(); ) {
                AggressionRecord r = it.next();
                if (now - r.tick() > MAX_AGGRESSION_AGE_TICKS) {
                    it.remove();
                    continue;
                }
                if (now - r.tick() <= windowTicks
                        && dim.equals(r.dimension())
                        && AllyPolicy.protectsVictim(paladin, r.victimId(), r.victimOwnerId())) {
                    return true;
                }
            }
        }
        return false;
    }
}
