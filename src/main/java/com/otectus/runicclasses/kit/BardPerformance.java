package com.otectus.runicclasses.kit;

import com.otectus.runicclasses.perk.handlers.BardPerks;
import com.otectus.runicclasses.power.handlers.BardPowers;
import com.otectus.runicclasses.service.ClassHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;

/** Short-lived, server-authoritative Bard performance state shared by instrument providers. */
public final class BardPerformance {

    private static final String ACTIVE = "bard_performing";
    private static final String LAST_CRESCENDO_BEAT = "bard_performance_crescendo";
    private static final int ACTIVE_TICKS = 30;
    private static final int CRESCENDO_BEAT_INTERVAL = 20;

    private BardPerformance() {}

    /**
     * Records playback that a server-side provider has already validated. Notes refresh Battle Hymn,
     * but chords and packet spam contribute to Crescendo at most once per second.
     */
    public static boolean recordValidatedBeat(ServerPlayer player, long now) {
        if (!eligible(player)) return false;
        CombatMemory memory = CombatMemory.of(player);
        boolean starting = !memory.isOpen(ACTIVE, now);
        memory.open(ACTIVE, now + ACTIVE_TICKS);
        if (now - memory.lastOn(LAST_CRESCENDO_BEAT, player) >= CRESCENDO_BEAT_INTERVAL) {
            memory.markOn(LAST_CRESCENDO_BEAT, player, now);
            BardPerks.performanceBeat(player);
        }
        if (starting) BardPowers.performanceStarted(player, now);
        return true;
    }

    public static boolean active(ServerPlayer player, long now) {
        return eligible(player) && CombatMemory.of(player).isOpen(ACTIVE, now);
    }

    private static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !(player instanceof FakePlayer)
                && "bard".equals(ClassHelper.appliedClass(player));
    }
}
