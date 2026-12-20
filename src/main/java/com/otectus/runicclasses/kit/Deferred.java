package com.otectus.runicclasses.kit;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Epoch- and dimension-guarded deferred server work drained at server tick END (HIGH-03, HIGH-06).
 *
 * <p>Captures entity UUIDs, selection epoch, and dimension key rather than strong entity references
 * across ticks. If the owning player changes class, changes dimension, dies, or disconnects before
 * drain, the callback is discarded cleanly.
 */
public final class Deferred {

    private static final Queue<Consumer<MinecraftServer>> QUEUE = new ConcurrentLinkedQueue<>();
    private static final int MAX_PER_TICK = 4096;

    private Deferred() {}

    /** Legacy unguarded deferred task (prefer {@link #forPlayer} / {@link #forTarget}). */
    public static void later(Runnable task) {
        QUEUE.add(server -> task.run());
    }

    /** Schedules work bound to {@code owner}'s current UUID, selection epoch, and dimension. */
    public static void forPlayer(ServerPlayer owner, Consumer<ServerPlayer> action) {
        UUID ownerId = owner.getUUID();
        ResourceKey<Level> dim = owner.level().dimension();
        long epoch = epochOf(owner);
        QUEUE.add(server -> {
            if (server == null) return;
            ServerPlayer live = server.getPlayerList().getPlayer(ownerId);
            if (live == null || live.isRemoved() || !live.isAlive()) return;
            if (!live.level().dimension().equals(dim)) return;
            if (epochOf(live) != epoch) return;
            action.accept(live);
        });
    }

    /** Schedules work bound to {@code owner}'s epoch/dimension AND a live same-dimension target UUID. */
    public static void forTarget(ServerPlayer owner, LivingEntity target, BiConsumer<ServerPlayer, LivingEntity> action) {
        UUID ownerId = owner.getUUID();
        UUID targetId = target.getUUID();
        ResourceKey<Level> dim = owner.level().dimension();
        long epoch = epochOf(owner);
        QUEUE.add(server -> {
            if (server == null) return;
            ServerPlayer liveOwner = server.getPlayerList().getPlayer(ownerId);
            if (liveOwner == null || liveOwner.isRemoved() || !liveOwner.isAlive()) return;
            if (!liveOwner.level().dimension().equals(dim)) return;
            if (epochOf(liveOwner) != epoch) return;
            ServerLevel level = liveOwner.serverLevel();
            Entity entity = level.getEntity(targetId);
            if (!(entity instanceof LivingEntity liveTarget) || !liveTarget.isAlive() || liveTarget.isRemoved()) return;
            action.accept(liveOwner, liveTarget);
        });
    }

    /** Schedules work bound to an entity in {@code level} (e.g., ally rescue/buff after a FinalHit). */
    public static void forAlly(ServerPlayer owner, LivingEntity ally, BiConsumer<ServerPlayer, LivingEntity> action) {
        forTarget(owner, ally, action);
    }

    public static void drain(@Nullable MinecraftServer server) {
        Consumer<MinecraftServer> task;
        int ran = 0;
        while (ran++ < MAX_PER_TICK && (task = QUEUE.poll()) != null) {
            try {
                task.accept(server);
            } catch (RuntimeException e) {
                RunicClasses.LOGGER.error("A deferred class effect failed", e);
            }
        }
    }

    public static void drain() {
        drain(net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer());
    }

    public static void clear() {
        QUEUE.clear();
    }

    private static long epochOf(ServerPlayer player) {
        ClassState state = RCCapabilities.get(player);
        return state == null ? 0L : state.selectionEpoch;
    }
}
