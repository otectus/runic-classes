package com.otectus.runicclasses.kit;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Team;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;

/**
 * Server-authoritative ally and opposition policy (HIGH-05, §5 MCA/Party).
 *
 * <p>Allies are strictly:
 * <ol>
 *   <li>Self ({@code other == member}).</li>
 *   <li>Tamed animals owned by the member, or owned by an allied player of the member.</li>
 *   <li>Another living non-spectator player who shares a non-null vanilla scoreboard team with
 *       the member ({@code member.getTeam() != null && member.isAlliedTo(other)}), OR who has
 *       explicit mutual party consent (without conflicting scoreboard teams).</li>
 * </ol>
 * Untagged strangers never qualify as allies without explicit party consent, and PvP flags are
 * never treated as faction consent.
 */
public final class AllyPolicy {

    private static final Map<UUID, Set<UUID>> EXPLICIT_PARTY = new ConcurrentHashMap<>();
    private static volatile BiPredicate<Player, Player> externalPartyProvider = (a, b) -> false;

    private AllyPolicy() {}

    public static void setExternalPartyProvider(BiPredicate<Player, Player> provider) {
        externalPartyProvider = provider == null ? (a, b) -> false : provider;
    }

    /** Establishes mutual party consent between two players (server-only). */
    public static void addPartyConsent(UUID a, UUID b) {
        if (a == null || b == null || a.equals(b)) return;
        EXPLICIT_PARTY.computeIfAbsent(a, k -> ConcurrentHashMap.newKeySet()).add(b);
        EXPLICIT_PARTY.computeIfAbsent(b, k -> ConcurrentHashMap.newKeySet()).add(a);
    }

    public static void removePartyConsent(UUID a, UUID b) {
        if (a == null || b == null) return;
        Set<UUID> sa = EXPLICIT_PARTY.get(a);
        if (sa != null) sa.remove(b);
        Set<UUID> sb = EXPLICIT_PARTY.get(b);
        if (sb != null) sb.remove(a);
    }

    public static void forget(UUID player) {
        Set<UUID> peers = EXPLICIT_PARTY.remove(player);
        if (peers != null) {
            for (UUID peer : peers) {
                Set<UUID> other = EXPLICIT_PARTY.get(peer);
                if (other != null) other.remove(player);
            }
        }
    }

    public static void clear() {
        EXPLICIT_PARTY.clear();
    }

    public static boolean areExplicitPartyAllies(Player a, Player b) {
        if (a == null || b == null) return false;
        Set<UUID> peers = EXPLICIT_PARTY.get(a.getUUID());
        if (peers != null && peers.contains(b.getUUID())) return true;
        try {
            return externalPartyProvider.test(a, b);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public static boolean isAlly(Player member, @Nullable Entity other) {
        if (member == null || other == null || !other.isAlive()) return false;
        if (other == member) return true;
        if (other instanceof Player otherPlayer) {
            if (otherPlayer.isSpectator()) return false;
            Team myTeam = member.getTeam();
            Team theirTeam = otherPlayer.getTeam();
            if (myTeam != null || theirTeam != null) {
                // Explicit team membership governs: same team is allied; differing or one-sided team is not.
                return myTeam != null && theirTeam != null && member.isAlliedTo(otherPlayer);
            }
            // Both players unteamed: require explicit mutual party consent.
            return areExplicitPartyAllies(member, otherPlayer);
        }
        if (other instanceof TamableAnimal pet && pet.isTame()) {
            UUID ownerId = pet.getOwnerUUID();
            if (ownerId == null) return false;
            if (member.getUUID().equals(ownerId)) return true;
            Entity owner = pet.getOwner();
            return owner instanceof Player ownerPlayer && isAlly(member, ownerPlayer);
        }
        return false;
    }

    /** True if {@code victimId} (or its pet owner {@code ownerId}) represents {@code member} or an ally. */
    public static boolean protectsVictim(Player member, UUID victimId, @Nullable UUID victimOwnerId) {
        if (member == null || victimId == null) return false;
        if (member.getUUID().equals(victimId)) return true;
        if (victimOwnerId != null && member.getUUID().equals(victimOwnerId)) return true;
        if (member.level() != null) {
            Player victimPlayer = member.level().getPlayerByUUID(victimId);
            if (victimPlayer != null) return isAlly(member, victimPlayer);
            if (victimOwnerId != null) {
                Player ownerPlayer = member.level().getPlayerByUUID(victimOwnerId);
                if (ownerPlayer != null) return isAlly(member, ownerPlayer);
            }
        }
        return false;
    }

    public static Set<UUID> partyPeers(UUID player) {
        Set<UUID> set = EXPLICIT_PARTY.get(player);
        return set == null ? Set.of() : Collections.unmodifiableSet(set);
    }
}
