package com.otectus.runicclasses.service;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.KitDispatcher;
import com.otectus.runicclasses.kit.PerkAttributes;
import com.otectus.runicclasses.network.RCNetwork;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single server-authoritative class transition pipeline (1C, HIGH-03, HIGH-07, MED-01).
 *
 * <p>Routes login, confirmed selection, commands, respec, clone/respawn, dimension travel, and
 * datapack reloads through one transition boundary that:
 * <ul>
 *   <li>Quarantines unknown or future-schema records without stripping persisted bookkeeping.</li>
 *   <li>Clears transient combat memory and bumps {@link ClassState#selectionEpoch} on any swap,
 *       invalidating pending deferred callbacks while retaining unexpired cooldown debt.</li>
 *   <li>Freezes refused floor raises until inputs change instead of spamming retries every 10 ticks.</li>
 *   <li>Reindexes {@link KitDispatcher} immediately and syncs client state at most once per revision.</li>
 * </ul>
 */
public final class ClassTransition {

    private record RefusedApply(ResourceLocation targetId, int dataRevision) {}

    private static final Set<UUID> REPORTED_UNKNOWN = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, RefusedApply> REFUSED_APPLIES = new ConcurrentHashMap<>();

    private ClassTransition() {}

    public static boolean reconcile(ServerPlayer player) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) return false;
        if (state.futureSchemaQuarantined) {
            PerkAttributes.clear(player);
            KitDispatcher.removePlayer(player.getUUID());
            return false;
        }

        ClassHelper.Selection selection = ClassHelper.selection(player);
        switch (selection.kind()) {
            case NO_CONTAINER -> {
                return false;
            }
            case UNKNOWN -> {
                // Quarantine unknown definitions: suppress live effects and transient modifiers while
                // preserving persisted bookkeeping until repaired (HIGH-07).
                if (REPORTED_UNKNOWN.add(player.getUUID())) {
                    RunicClasses.LOGGER.warn("{} holds class origin {} with no class definition; quarantining live effects until repaired.",
                            player.getGameProfile().getName(), selection.origin());
                }
                PerkAttributes.clear(player);
                KitDispatcher.removePlayer(player.getUUID());
                return false;
            }
            default -> REPORTED_UNKNOWN.remove(player.getUUID());
        }

        // Mirror current host selection metadata when changed.
        if (selection.isChosen() && selection.origin() != null) {
            String chosenStr = selection.origin().toString();
            if (!chosenStr.equals(state.selectedId) || !Hosts.selection().id().equals(state.selectionHost)) {
                state.selectedId = chosenStr;
                state.selectionHost = Hosts.selection().id();
            }
        }

        ClassDefinition target = selection.kind() == ClassHelper.Kind.CLASS ? selection.definition() : null;
        int defRev = ClassDataManager.server().revision();
        boolean changed = false;

        if (target == null) {
            REFUSED_APPLIES.remove(player.getUUID());
            if (state.hasAppliedClass()) {
                leaveCurrentClass(player, state);
                changed = true;
            }
        } else if (!ClassReconciler.matches(state, target)) {
            RefusedApply lastRefusal = REFUSED_APPLIES.get(player.getUUID());
            if (lastRefusal != null && lastRefusal.targetId().equals(target.id()) && lastRefusal.dataRevision() == defRev) {
                return false;
            }
            if (state.hasAppliedClass()) {
                leaveCurrentClass(player, state);
                changed = true;
            }
            if (Hosts.progression().applyClass(player, state, target)) {
                REFUSED_APPLIES.remove(player.getUUID());
                state.selectionEpoch++;
                CombatMemory.onTransition(player.getUUID());
                ClassHelper.invalidate(player.getUUID());
                KitDispatcher.reindexPlayer(player);
                changed = true;
            } else {
                REFUSED_APPLIES.put(player.getUUID(), new RefusedApply(target.id(), defRev));
            }
        } else {
            REFUSED_APPLIES.remove(player.getUUID());
            changed = Hosts.progression().ensureClass(player, state, target, false);
        }

        // First confirmation decides the one-time starter entitlement; unresolved grants retry safely.
        if (selection.isChosen() || !state.pendingBagClass.isEmpty() || !state.owedClass.isEmpty() || state.hasPendingRemaining()) {
            changed |= StarterBagService.maybeGrant(player, state, selection.isChosen() ? selection.definition() : null);
        }

        if (changed) {
            state.bumpRevision();
            Hosts.progression().syncAfterClassChange(player, state);
            KitDispatcher.reindexPlayer(player);
        }
        return changed;
    }

    private static void leaveCurrentClass(ServerPlayer player, ClassState state) {
        state.selectionEpoch++;
        CombatMemory.onTransition(player.getUUID());
        Hosts.progression().undoClass(player, state);
        PerkAttributes.clear(player);
        ClassHelper.invalidate(player.getUUID());
        KitDispatcher.removePlayer(player.getUUID());
    }

    public static void onRespec(ServerPlayer player) {
        REFUSED_APPLIES.remove(player.getUUID());
        Hosts.progression().onRespec(player);
        KitDispatcher.reindexPlayer(player);
    }

    public static void onDimensionChange(ServerPlayer player) {
        ClassState state = RCCapabilities.get(player);
        if (state != null) {
            state.selectionEpoch++;
            state.bumpRevision();
        }
        CombatMemory.onDimensionChange(player.getUUID());
        ClassHelper.invalidate(player.getUUID());
        PerkAttributes.refresh(player);
        KitDispatcher.reindexPlayer(player);
        RCNetwork.syncState(player);
    }

    public static void forget(UUID player) {
        REPORTED_UNKNOWN.remove(player);
        REFUSED_APPLIES.remove(player);
    }

    public static void clearAll() {
        REPORTED_UNKNOWN.clear();
        REFUSED_APPLIES.clear();
    }
}
