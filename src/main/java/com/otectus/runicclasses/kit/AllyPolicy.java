package com.otectus.runicclasses.kit;

import com.otectus.runicclasses.RunicClasses;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Team;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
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
 *   <li>When MCA Reborn is installed, a living non-hostile {@code VillagerEntityMCA} (never an
 *       outlaw, actively hostile mob, or {@code ZombieVillagerEntityMCA}) who is the member's
 *       (or an allied player's) spouse/engaged/promised partner, immediate/blood family in
 *       {@code FamilyTree}, actively following or job-assigned to the member/allied player,
 *       a friendly village guard/archer/hired mercenary in good standing, or an MCA friend.</li>
 * </ol>
 * Untagged strangers never qualify as allies without explicit party consent, and PvP flags are
 * never treated as faction consent.
 */
public final class AllyPolicy {

    static final String[] MCA_PACKAGE_ROOTS = {
            "forge.net.conczin.mca.",
            "forge.net.mca.",
            "net.conczin.mca.",
            "net.mca."
    };

    private static final Map<UUID, Set<UUID>> EXPLICIT_PARTY = new ConcurrentHashMap<>();
    private static volatile BiPredicate<Player, Player> externalPartyProvider = (a, b) -> false;
    private static volatile McaBridge runtimeMcaBridge;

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

    private static boolean isPlayerAlly(Player member, Player otherPlayer) {
        if (member == null || otherPlayer == null || !otherPlayer.isAlive()) return false;
        if (otherPlayer == member) return true;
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

    /** True if {@code entity} is a living MCA villager candidate eligible for reflective ally checks. */
    public static boolean isMcaAllyCandidate(@Nullable Entity entity) {
        if (entity == null || !entity.isAlive() || entity instanceof Enemy || entity instanceof ZombieVillager) {
            return false;
        }
        return runtimeMca().isLivingVillager(entity);
    }

    public static boolean isAlly(Player member, @Nullable Entity other) {
        if (member == null || other == null || !other.isAlive()) return false;
        if (other == member) return true;
        if (other instanceof Player otherPlayer) {
            return isPlayerAlly(member, otherPlayer);
        }
        if (other instanceof TamableAnimal pet && pet.isTame()) {
            UUID ownerId = pet.getOwnerUUID();
            if (ownerId == null) return false;
            if (member.getUUID().equals(ownerId)) return true;
            Entity owner = pet.getOwner();
            return owner instanceof Player ownerPlayer && isPlayerAlly(member, ownerPlayer);
        }
        if (other instanceof Enemy || other instanceof ZombieVillager) {
            return false;
        }
        return runtimeMca().isAlly(member, other);
    }

    /** True if {@code victimId} (or its pet owner {@code ownerId}) represents {@code member} or an ally. */
    public static boolean protectsVictim(Player member, UUID victimId, @Nullable UUID victimOwnerId) {
        if (member == null || victimId == null) return false;
        if (member.getUUID().equals(victimId)) return true;
        if (victimOwnerId != null && member.getUUID().equals(victimOwnerId)) return true;
        if (member.level() != null) {
            Player victimPlayer = member.level().getPlayerByUUID(victimId);
            if (victimPlayer != null) return isPlayerAlly(member, victimPlayer);
            if (victimOwnerId != null) {
                Player ownerPlayer = member.level().getPlayerByUUID(victimOwnerId);
                if (ownerPlayer != null) return isPlayerAlly(member, ownerPlayer);
            }
            if (member.level() instanceof ServerLevel serverLevel) {
                Entity victimEntity = serverLevel.getEntity(victimId);
                if (victimEntity != null && isMcaAllyCandidate(victimEntity)) {
                    return isAlly(member, victimEntity);
                }
            }
        }
        return false;
    }

    public static Set<UUID> partyPeers(UUID player) {
        Set<UUID> set = EXPLICIT_PARTY.get(player);
        return set == null ? Set.of() : Collections.unmodifiableSet(set);
    }

    private static McaBridge runtimeMca() {
        McaBridge cached = runtimeMcaBridge;
        if (cached != null) return cached;
        ModList modList = ModList.get();
        if (modList == null) return McaBridge.INACTIVE;
        if (!modList.isLoaded("mca")) {
            runtimeMcaBridge = McaBridge.INACTIVE;
            return McaBridge.INACTIVE;
        }
        cached = McaBridge.probe(AllyPolicy.class.getClassLoader());
        runtimeMcaBridge = cached;
        return cached;
    }

    /**
     * Zero-static-linkage reflective bridge to MCA Reborn (probing {@code forge.net.conczin.mca},
     * {@code forge.net.mca}, {@code net.conczin.mca}, and {@code net.mca}).
     *
     * <p>Excludes hostile villagers (outlaws/active hostiles) and {@code ZombieVillagerEntityMCA}
     * before evaluating spouse, family, follower, allied-guard/mercenary, or MCA friend standing.
     */
    static final class McaBridge {

        private static final int DEFAULT_FRIEND_HEARTS = 40;
        private static final Set<String> LOGGED_ERRORS = Collections.synchronizedSet(new HashSet<>());

        static final McaBridge INACTIVE = new McaBridge(false, null,
                null, null,
                null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null);

        private final boolean operational;
        @Nullable private final String resolvedRoot;

        @Nullable final Class<?> villagerClass;
        @Nullable final Class<?> zombieClass;

        @Nullable final MethodHandle mhIsHostile;
        @Nullable final MethodHandle mhIsGuard;
        @Nullable final MethodHandle mhGetProfessionId;
        @Nullable final MethodHandle mhGetVillagerBrain;
        @Nullable final MethodHandle mhGetResidency;
        @Nullable final MethodHandle mhGetRelationships;

        @Nullable final MethodHandle mhRelOf;
        @Nullable final MethodHandle mhRelIsMarriedTo;
        @Nullable final MethodHandle mhRelIsEngagedWith;
        @Nullable final MethodHandle mhRelIsPromisedTo;
        @Nullable final MethodHandle mhRelGetPartnerUUID;
        @Nullable final MethodHandle mhRelIsMarried;
        @Nullable final MethodHandle mhRelIsEngaged;
        @Nullable final MethodHandle mhRelIsPromised;
        @Nullable final MethodHandle mhRelGetFamilyEntry;

        @Nullable final MethodHandle mhFamilyTreeGet;
        @Nullable final MethodHandle mhFamilyTreeGetOrEmpty;
        @Nullable final MethodHandle mhNodeIsDeceased;
        @Nullable final MethodHandle mhNodePartner;
        @Nullable final MethodHandle mhNodeRelState;
        @Nullable final MethodHandle mhNodeIsParent;
        @Nullable final MethodHandle mhNodeChildren;
        @Nullable final MethodHandle mhNodeIsRelative;

        @Nullable final MethodHandle mhBrainGetMemories;
        @Nullable final MethodHandle mhBrainGetJobAssigner;
        @Nullable final MethodHandle mhMemoriesGetHearts;
        @Nullable final MethodHandle mhResidencyGetHomeVillage;
        @Nullable final MethodHandle mhVillageGetReputation;
        @Nullable final MethodHandle mhGuardIsEnemy;
        @Nullable final Field playerFollowingField;
        @Nullable final MethodHandle mhConfigGetInstance;
        @Nullable final MethodHandle mhConfigHeartsFriend;

        private volatile Object resolvedPlayerFollowing;
        private volatile boolean playerFollowingChecked;

        private McaBridge(boolean operational, @Nullable String resolvedRoot,
                          @Nullable Class<?> villagerClass, @Nullable Class<?> zombieClass,
                          @Nullable MethodHandle mhIsHostile, @Nullable MethodHandle mhIsGuard,
                          @Nullable MethodHandle mhGetProfessionId, @Nullable MethodHandle mhGetVillagerBrain,
                          @Nullable MethodHandle mhGetResidency, @Nullable MethodHandle mhGetRelationships,
                          @Nullable MethodHandle mhRelOf, @Nullable MethodHandle mhRelIsMarriedTo,
                          @Nullable MethodHandle mhRelIsEngagedWith, @Nullable MethodHandle mhRelIsPromisedTo,
                          @Nullable MethodHandle mhRelGetPartnerUUID, @Nullable MethodHandle mhRelIsMarried,
                          @Nullable MethodHandle mhRelIsEngaged, @Nullable MethodHandle mhRelIsPromised,
                          @Nullable MethodHandle mhRelGetFamilyEntry,
                          @Nullable MethodHandle mhFamilyTreeGet, @Nullable MethodHandle mhFamilyTreeGetOrEmpty,
                          @Nullable MethodHandle mhNodeIsDeceased, @Nullable MethodHandle mhNodePartner,
                          @Nullable MethodHandle mhNodeRelState, @Nullable MethodHandle mhNodeIsParent,
                          @Nullable MethodHandle mhNodeChildren, @Nullable MethodHandle mhNodeIsRelative,
                          @Nullable MethodHandle mhBrainGetMemories, @Nullable MethodHandle mhBrainGetJobAssigner,
                          @Nullable MethodHandle mhMemoriesGetHearts, @Nullable MethodHandle mhResidencyGetHomeVillage,
                          @Nullable MethodHandle mhVillageGetReputation, @Nullable MethodHandle mhGuardIsEnemy,
                          @Nullable Field playerFollowingField, @Nullable MethodHandle mhConfigGetInstance,
                          @Nullable MethodHandle mhConfigHeartsFriend) {
            this.operational = operational;
            this.resolvedRoot = resolvedRoot;
            this.villagerClass = villagerClass;
            this.zombieClass = zombieClass;
            this.mhIsHostile = mhIsHostile;
            this.mhIsGuard = mhIsGuard;
            this.mhGetProfessionId = mhGetProfessionId;
            this.mhGetVillagerBrain = mhGetVillagerBrain;
            this.mhGetResidency = mhGetResidency;
            this.mhGetRelationships = mhGetRelationships;
            this.mhRelOf = mhRelOf;
            this.mhRelIsMarriedTo = mhRelIsMarriedTo;
            this.mhRelIsEngagedWith = mhRelIsEngagedWith;
            this.mhRelIsPromisedTo = mhRelIsPromisedTo;
            this.mhRelGetPartnerUUID = mhRelGetPartnerUUID;
            this.mhRelIsMarried = mhRelIsMarried;
            this.mhRelIsEngaged = mhRelIsEngaged;
            this.mhRelIsPromised = mhRelIsPromised;
            this.mhRelGetFamilyEntry = mhRelGetFamilyEntry;
            this.mhFamilyTreeGet = mhFamilyTreeGet;
            this.mhFamilyTreeGetOrEmpty = mhFamilyTreeGetOrEmpty;
            this.mhNodeIsDeceased = mhNodeIsDeceased;
            this.mhNodePartner = mhNodePartner;
            this.mhNodeRelState = mhNodeRelState;
            this.mhNodeIsParent = mhNodeIsParent;
            this.mhNodeChildren = mhNodeChildren;
            this.mhNodeIsRelative = mhNodeIsRelative;
            this.mhBrainGetMemories = mhBrainGetMemories;
            this.mhBrainGetJobAssigner = mhBrainGetJobAssigner;
            this.mhMemoriesGetHearts = mhMemoriesGetHearts;
            this.mhResidencyGetHomeVillage = mhResidencyGetHomeVillage;
            this.mhVillageGetReputation = mhVillageGetReputation;
            this.mhGuardIsEnemy = mhGuardIsEnemy;
            this.playerFollowingField = playerFollowingField;
            this.mhConfigGetInstance = mhConfigGetInstance;
            this.mhConfigHeartsFriend = mhConfigHeartsFriend;
        }

        static McaBridge probe(ClassLoader loader) {
            if (loader == null) return INACTIVE;
            String root = null;
            Class<?> villagerCls = null;
            for (String candidate : MCA_PACKAGE_ROOTS) {
                villagerCls = tryLoad(loader, candidate + "entity.VillagerEntityMCA");
                if (villagerCls != null) {
                    root = candidate;
                    break;
                }
            }
            if (root == null || villagerCls == null) {
                return INACTIVE;
            }

            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Class<?> zombieCls = tryLoad(loader, root + "entity.ZombieVillagerEntityMCA");
            Class<?> relCls = tryLoad(loader, root + "entity.ai.relationship.EntityRelationship");
            Class<?> familyTreeCls = tryLoad(loader, root + "server.world.data.FamilyTree");
            Class<?> familyNodeCls = tryLoad(loader, root + "server.world.data.FamilyTreeNode");
            Class<?> brainCls = tryLoad(loader, root + "entity.ai.brain.VillagerBrain");
            Class<?> memoriesCls = tryLoad(loader, root + "entity.ai.Memories");
            Class<?> residencyCls = tryLoad(loader, root + "entity.ai.Residency");
            Class<?> villageCls = tryLoad(loader, root + "server.world.data.Village");
            Class<?> guardSensorCls = tryLoad(loader, root + "entity.ai.brain.sensor.GuardEnemiesSensor");
            Class<?> memoryModuleCls = tryLoad(loader, root + "entity.ai.MemoryModuleTypeMCA");
            Class<?> configCls = tryLoad(loader, root + "Config");

            MethodHandle mhIsHostile = tryUnreflect(lookup, villagerCls, "isHostile", boolean.class);
            MethodHandle mhIsGuard = tryUnreflect(lookup, villagerCls, "isGuard", boolean.class);
            MethodHandle mhGetProfessionId = tryUnreflect(lookup, villagerCls, "getProfessionId", ResourceLocation.class);
            MethodHandle mhGetVillagerBrain = tryUnreflect(lookup, villagerCls, "getVillagerBrain", null);
            MethodHandle mhGetResidency = tryUnreflect(lookup, villagerCls, "getResidency", null);
            MethodHandle mhGetRelationships = tryUnreflect(lookup, villagerCls, "getRelationships", null);

            MethodHandle mhRelOf = tryUnreflect(lookup, relCls, "of", Optional.class, Entity.class);
            MethodHandle mhRelIsMarriedTo = tryUnreflect(lookup, relCls, "isMarriedTo", boolean.class, UUID.class);
            MethodHandle mhRelIsEngagedWith = tryUnreflect(lookup, relCls, "isEngagedWith", boolean.class, UUID.class);
            MethodHandle mhRelIsPromisedTo = tryUnreflect(lookup, relCls, "isPromisedTo", boolean.class, UUID.class);
            MethodHandle mhRelGetPartnerUUID = tryUnreflect(lookup, relCls, "getPartnerUUID", Optional.class);
            MethodHandle mhRelIsMarried = tryUnreflect(lookup, relCls, "isMarried", boolean.class);
            MethodHandle mhRelIsEngaged = tryUnreflect(lookup, relCls, "isEngaged", boolean.class);
            MethodHandle mhRelIsPromised = tryUnreflect(lookup, relCls, "isPromised", boolean.class);
            MethodHandle mhRelGetFamilyEntry = tryUnreflect(lookup, relCls, "getFamilyEntry", null);

            MethodHandle mhFamilyTreeGet = tryUnreflect(lookup, familyTreeCls, "get", familyTreeCls, ServerLevel.class);
            MethodHandle mhFamilyTreeGetOrEmpty = tryUnreflect(lookup, familyTreeCls, "getOrEmpty", Optional.class, UUID.class);
            MethodHandle mhNodeIsDeceased = tryUnreflect(lookup, familyNodeCls, "isDeceased", boolean.class);
            MethodHandle mhNodePartner = tryUnreflect(lookup, familyNodeCls, "partner", UUID.class);
            MethodHandle mhNodeRelState = tryUnreflect(lookup, familyNodeCls, "getRelationshipState", null);
            MethodHandle mhNodeIsParent = tryUnreflect(lookup, familyNodeCls, "isParent", boolean.class, UUID.class);
            MethodHandle mhNodeChildren = tryUnreflect(lookup, familyNodeCls, "children", Set.class);
            MethodHandle mhNodeIsRelative = tryUnreflect(lookup, familyNodeCls, "isRelative", boolean.class, UUID.class);

            MethodHandle mhBrainGetMemories = tryUnreflect(lookup, brainCls, "getMemories", Map.class);
            MethodHandle mhBrainGetJobAssigner = tryUnreflect(lookup, brainCls, "getJobAssigner", Optional.class);
            MethodHandle mhMemoriesGetHearts = tryUnreflect(lookup, memoriesCls, "getHearts", int.class);
            MethodHandle mhResidencyGetHomeVillage = tryUnreflect(lookup, residencyCls, "getHomeVillage", Optional.class);
            MethodHandle mhVillageGetReputation = tryUnreflect(lookup, villageCls, "getReputation", int.class, Player.class);
            MethodHandle mhGuardIsEnemy = tryUnreflect(lookup, guardSensorCls, "isGuardEnemy",
                    boolean.class, LivingEntity.class, LivingEntity.class);
            Field playerFollowingField = tryField(memoryModuleCls, "PLAYER_FOLLOWING");

            MethodHandle mhConfigGetInstance = tryUnreflect(lookup, configCls, "getInstance", configCls);
            MethodHandle mhConfigHeartsFriend = tryFieldGetter(lookup, configCls, "heartsToBeConsideredAsFriend", int.class);

            boolean operational = mhRelOf != null || mhGetRelationships != null
                    || mhFamilyTreeGet != null || mhIsGuard != null;
            return new McaBridge(operational, root,
                    villagerCls, zombieCls,
                    mhIsHostile, mhIsGuard, mhGetProfessionId, mhGetVillagerBrain, mhGetResidency, mhGetRelationships,
                    mhRelOf, mhRelIsMarriedTo, mhRelIsEngagedWith, mhRelIsPromisedTo,
                    mhRelGetPartnerUUID, mhRelIsMarried, mhRelIsEngaged, mhRelIsPromised, mhRelGetFamilyEntry,
                    mhFamilyTreeGet, mhFamilyTreeGetOrEmpty,
                    mhNodeIsDeceased, mhNodePartner, mhNodeRelState, mhNodeIsParent, mhNodeChildren, mhNodeIsRelative,
                    mhBrainGetMemories, mhBrainGetJobAssigner, mhMemoriesGetHearts,
                    mhResidencyGetHomeVillage, mhVillageGetReputation, mhGuardIsEnemy,
                    playerFollowingField, mhConfigGetInstance, mhConfigHeartsFriend);
        }

        boolean operational() {
            return operational;
        }

        @Nullable
        String resolvedRoot() {
            return resolvedRoot;
        }

        boolean isLivingVillager(@Nullable Object entity) {
            if (!operational || entity == null) return false;
            if (entity instanceof Enemy || entity instanceof ZombieVillager) return false;
            if (zombieClass != null && zombieClass.isInstance(entity)) return false;
            return villagerClass != null && villagerClass.isInstance(entity);
        }

        boolean isAlly(Player member, Entity other) {
            if (!isLivingVillager(other)) return false;
            if (other.level() != null && other.level().isClientSide()) return false;
            ServerLevel serverLevel = other.level() instanceof ServerLevel sl ? sl : null;
            LivingEntity target = other instanceof Mob mob ? mob.getTarget() : null;
            return evaluateCandidate(
                    member.getUUID(),
                    member,
                    serverLevel,
                    other.getUUID(),
                    other,
                    target,
                    (actorId, candidatePlayerId) -> {
                        if (actorId.equals(candidatePlayerId)) return true;
                        if (member.level() == null) return false;
                        Player candidatePlayer = member.level().getPlayerByUUID(candidatePlayerId);
                        return candidatePlayer != null && isPlayerAlly(member, candidatePlayer);
                    });
        }

        boolean evaluateCandidate(UUID memberId,
                                  @Nullable Player member,
                                  @Nullable ServerLevel serverLevel,
                                  UUID otherId,
                                  Object other,
                                  @Nullable LivingEntity otherTarget,
                                  BiPredicate<UUID, UUID> isSameOrAlliedPlayer) {
            if (memberId == null || otherId == null || !isLivingVillager(other)) return false;

            // 1. Strict hostility exclusions (outlaws, active combat hostiles, guard enemies, negative hearts).
            if (invokeBoolean(mhIsHostile, other, "isHostile")) return false;
            ResourceLocation professionId = invokeProfessionId(other);
            if (professionId != null && "outlaw".equals(professionId.getPath())) return false;
            if (otherTarget != null) {
                if (member != null && otherTarget == member) return false;
                if (memberId.equals(otherTarget.getUUID())) return false;
                if (member != null && otherTarget instanceof Player targetPlayer && isPlayerAlly(member, targetPlayer)) {
                    return false;
                }
            }
            if (member != null && other instanceof LivingEntity livingOther && isGuardEnemy(member, livingOther)) {
                return false;
            }

            OptionalInt hearts = getHeartsReadOnly(other, memberId);
            if (hearts.isPresent() && hearts.getAsInt() < 0) return false;

            // 2. Spouse / engaged / promised partner and family (children, parents, blood relatives).
            if (isSpouseOrFamily(memberId, serverLevel, otherId, other, isSameOrAlliedPlayer)) {
                return true;
            }

            // 3. Actively following or chore-assigned by the member or an allied player.
            if (isFollowingOrAssignedTo(memberId, member, other, isSameOrAlliedPlayer)) {
                return true;
            }

            // 4. Allied MCA guard, archer, or hired mercenary in good standing.
            boolean guardOrMercenary = invokeBoolean(mhIsGuard, other, "isGuard")
                    || isGuardOrMercenaryProfession(professionId);
            if (guardOrMercenary) {
                OptionalInt villageRep = getHomeVillageReputation(other, member);
                return !villageRep.isPresent() || villageRep.getAsInt() >= 0;
            }

            // 5. Befriended MCA villager (hearts >= MCA's friend threshold, non-negative village rep).
            if (hearts.isPresent() && hearts.getAsInt() >= friendHeartsThreshold()) {
                OptionalInt villageRep = getHomeVillageReputation(other, member);
                return !villageRep.isPresent() || villageRep.getAsInt() >= 0;
            }
            return false;
        }

        private boolean isSpouseOrFamily(UUID memberId,
                                         @Nullable ServerLevel serverLevel,
                                         UUID otherId,
                                         Object other,
                                         BiPredicate<UUID, UUID> isSameOrAlliedPlayer) {
            // Prefer non-creating read-only FamilyTree lookup on ServerLevel to avoid creating nodes for strangers.
            if (serverLevel != null && mhFamilyTreeGet != null && mhFamilyTreeGetOrEmpty != null) {
                try {
                    Object tree = mhFamilyTreeGet.invoke(serverLevel);
                    if (tree != null) {
                        Optional<?> otherNodeOpt = (Optional<?>) mhFamilyTreeGetOrEmpty.invoke(tree, otherId);
                        if (otherNodeOpt != null && otherNodeOpt.isPresent()) {
                            Object otherNode = otherNodeOpt.get();
                            if (invokeBoolean(mhNodeIsDeceased, otherNode, "FamilyTreeNode.isDeceased")) {
                                return false;
                            }
                            if (matchesFamilyNode(otherNode, memberId, isSameOrAlliedPlayer)) {
                                return true;
                            }
                        }
                        Optional<?> memberNodeOpt = (Optional<?>) mhFamilyTreeGetOrEmpty.invoke(tree, memberId);
                        if (memberNodeOpt != null && memberNodeOpt.isPresent()) {
                            Object memberNode = memberNodeOpt.get();
                            if (!invokeBoolean(mhNodeIsDeceased, memberNode, "FamilyTreeNode.isDeceased")
                                    && isDirectParentOrChild(memberNode, otherId)) {
                                return true;
                            }
                        }
                        return false;
                    }
                } catch (Throwable t) {
                    logOnce("FamilyTree", t);
                }
            }

            Object rel = resolveRelationship(other);
            if (rel == null) return false;

            if (invokeBoolean(mhRelIsMarriedTo, rel, memberId, "EntityRelationship.isMarriedTo")
                    || invokeBoolean(mhRelIsEngagedWith, rel, memberId, "EntityRelationship.isEngagedWith")
                    || invokeBoolean(mhRelIsPromisedTo, rel, memberId, "EntityRelationship.isPromisedTo")) {
                return !isEntryDeceased(rel);
            }

            UUID partnerId = invokePartnerUUID(rel);
            if (partnerId != null && isActivePartner(rel) && isSameOrAlliedPlayer.test(memberId, partnerId)) {
                return !isEntryDeceased(rel);
            }

            Object entry = invokeFamilyEntry(rel);
            if (entry != null) {
                if (invokeBoolean(mhNodeIsDeceased, entry, "FamilyTreeNode.isDeceased")) {
                    return false;
                }
                return matchesFamilyNode(entry, memberId, isSameOrAlliedPlayer);
            }
            return false;
        }

        private boolean matchesFamilyNode(Object node, UUID memberId, BiPredicate<UUID, UUID> isSameOrAlliedPlayer) {
            UUID partner = invokeNodePartner(node);
            if (partner != null && isActivePartnerState(invokeNodeRelStateName(node))
                    && isSameOrAlliedPlayer.test(memberId, partner)) {
                return true;
            }
            if (isDirectParentOrChild(node, memberId)) {
                return true;
            }
            return invokeBoolean(mhNodeIsRelative, node, memberId, "FamilyTreeNode.isRelative");
        }

        private boolean isDirectParentOrChild(Object node, UUID otherId) {
            if (invokeBoolean(mhNodeIsParent, node, otherId, "FamilyTreeNode.isParent")) {
                return true;
            }
            if (mhNodeChildren != null) {
                try {
                    @SuppressWarnings("unchecked")
                    Set<UUID> children = (Set<UUID>) mhNodeChildren.invoke(node);
                    if (children != null && children.contains(otherId)) return true;
                } catch (Throwable t) {
                    logOnce("FamilyTreeNode.children", t);
                }
            }
            return false;
        }

        private boolean isFollowingOrAssignedTo(UUID memberId,
                                                @Nullable Player member,
                                                Object other,
                                                BiPredicate<UUID, UUID> isSameOrAlliedPlayer) {
            if (other instanceof LivingEntity living) {
                MemoryModuleType<?> followingType = resolvePlayerFollowingMemory();
                if (followingType != null) {
                    try {
                        Optional<?> followedOpt = living.getBrain().getMemory(followingType);
                        if (followedOpt != null && followedOpt.isPresent()
                                && followedOpt.get() instanceof Player followed) {
                            if (member != null && followed == member) return true;
                            if (isSameOrAlliedPlayer.test(memberId, followed.getUUID())) return true;
                        }
                    } catch (Throwable t) {
                        logOnce("PLAYER_FOLLOWING", t);
                    }
                }
            }
            Object brain = invokeVillagerBrain(other);
            if (brain != null && mhBrainGetJobAssigner != null) {
                try {
                    Optional<?> assignerOpt = (Optional<?>) mhBrainGetJobAssigner.invoke(brain);
                    if (assignerOpt != null && assignerOpt.isPresent()
                            && assignerOpt.get() instanceof Player assigner) {
                        if (member != null && assigner == member) return true;
                        if (isSameOrAlliedPlayer.test(memberId, assigner.getUUID())) return true;
                    }
                } catch (Throwable t) {
                    logOnce("VillagerBrain.getJobAssigner", t);
                }
            }
            return false;
        }

        @Nullable
        private Object resolveRelationship(Object other) {
            if (mhRelOf != null && other instanceof Entity entity) {
                try {
                    Optional<?> opt = (Optional<?>) mhRelOf.invoke(entity);
                    if (opt != null && opt.isPresent()) return opt.get();
                } catch (Throwable t) {
                    logOnce("EntityRelationship.of", t);
                }
            }
            if (mhGetRelationships != null) {
                try {
                    return mhGetRelationships.invoke(other);
                } catch (Throwable t) {
                    logOnce("VillagerEntityMCA.getRelationships", t);
                }
            }
            return null;
        }

        private boolean isEntryDeceased(Object rel) {
            Object entry = invokeFamilyEntry(rel);
            return entry != null && invokeBoolean(mhNodeIsDeceased, entry, "FamilyTreeNode.isDeceased");
        }

        @Nullable
        private Object invokeFamilyEntry(Object rel) {
            if (mhRelGetFamilyEntry == null) return null;
            try {
                return mhRelGetFamilyEntry.invoke(rel);
            } catch (Throwable t) {
                logOnce("EntityRelationship.getFamilyEntry", t);
                return null;
            }
        }

        @Nullable
        private UUID invokePartnerUUID(Object rel) {
            if (mhRelGetPartnerUUID == null) return null;
            try {
                Optional<?> opt = (Optional<?>) mhRelGetPartnerUUID.invoke(rel);
                if (opt != null && opt.isPresent() && opt.get() instanceof UUID id) {
                    return id;
                }
            } catch (Throwable t) {
                logOnce("EntityRelationship.getPartnerUUID", t);
            }
            return null;
        }

        private boolean isActivePartner(Object rel) {
            return invokeBoolean(mhRelIsMarried, rel, "EntityRelationship.isMarried")
                    || invokeBoolean(mhRelIsEngaged, rel, "EntityRelationship.isEngaged")
                    || invokeBoolean(mhRelIsPromised, rel, "EntityRelationship.isPromised");
        }

        @Nullable
        private UUID invokeNodePartner(Object node) {
            if (mhNodePartner == null) return null;
            try {
                return (UUID) mhNodePartner.invoke(node);
            } catch (Throwable t) {
                logOnce("FamilyTreeNode.partner", t);
                return null;
            }
        }

        @Nullable
        private String invokeNodeRelStateName(Object node) {
            if (mhNodeRelState == null) return null;
            try {
                Object state = mhNodeRelState.invoke(node);
                if (state instanceof Enum<?> e) return e.name();
                return state == null ? null : state.toString();
            } catch (Throwable t) {
                logOnce("FamilyTreeNode.getRelationshipState", t);
                return null;
            }
        }

        private static boolean isActivePartnerState(@Nullable String stateName) {
            return "MARRIED_TO_PLAYER".equals(stateName)
                    || "MARRIED_TO_VILLAGER".equals(stateName)
                    || "ENGAGED".equals(stateName)
                    || "PROMISED".equals(stateName);
        }

        private static boolean isGuardOrMercenaryProfession(@Nullable ResourceLocation professionId) {
            if (professionId == null) return false;
            String path = professionId.getPath();
            return "guard".equals(path) || "archer".equals(path) || "mercenary".equals(path);
        }

        @Nullable
        private ResourceLocation invokeProfessionId(Object villager) {
            if (mhGetProfessionId == null) return null;
            try {
                return (ResourceLocation) mhGetProfessionId.invoke(villager);
            } catch (Throwable t) {
                logOnce("VillagerEntityMCA.getProfessionId", t);
                return null;
            }
        }

        @Nullable
        private Object invokeVillagerBrain(Object villager) {
            if (mhGetVillagerBrain == null) return null;
            try {
                return mhGetVillagerBrain.invoke(villager);
            } catch (Throwable t) {
                logOnce("VillagerEntityMCA.getVillagerBrain", t);
                return null;
            }
        }

        private OptionalInt getHeartsReadOnly(Object villager, UUID playerId) {
            Object brain = invokeVillagerBrain(villager);
            if (brain == null || mhBrainGetMemories == null || mhMemoriesGetHearts == null) {
                return OptionalInt.empty();
            }
            try {
                @SuppressWarnings("unchecked")
                Map<UUID, Object> memories = (Map<UUID, Object>) mhBrainGetMemories.invoke(brain);
                if (memories == null) return OptionalInt.empty();
                Object mem = memories.get(playerId);
                if (mem == null) return OptionalInt.empty();
                return OptionalInt.of((int) mhMemoriesGetHearts.invoke(mem));
            } catch (Throwable t) {
                logOnce("VillagerBrain.getMemories", t);
                return OptionalInt.empty();
            }
        }

        private OptionalInt getHomeVillageReputation(Object villager, @Nullable Player member) {
            if (member == null || mhGetResidency == null
                    || mhResidencyGetHomeVillage == null || mhVillageGetReputation == null) {
                return OptionalInt.empty();
            }
            try {
                Object residency = mhGetResidency.invoke(villager);
                if (residency == null) return OptionalInt.empty();
                Optional<?> villageOpt = (Optional<?>) mhResidencyGetHomeVillage.invoke(residency);
                if (villageOpt == null || villageOpt.isEmpty()) return OptionalInt.empty();
                return OptionalInt.of((int) mhVillageGetReputation.invoke(villageOpt.get(), member));
            } catch (Throwable t) {
                logOnce("Village.getReputation", t);
                return OptionalInt.empty();
            }
        }

        private boolean isGuardEnemy(LivingEntity target, LivingEntity guard) {
            if (mhGuardIsEnemy == null) return false;
            try {
                return (boolean) mhGuardIsEnemy.invoke(target, guard);
            } catch (Throwable t) {
                logOnce("GuardEnemiesSensor.isGuardEnemy", t);
                return false;
            }
        }

        private int friendHeartsThreshold() {
            if (mhConfigGetInstance == null || mhConfigHeartsFriend == null) return DEFAULT_FRIEND_HEARTS;
            try {
                Object cfg = mhConfigGetInstance.invoke();
                if (cfg == null) return DEFAULT_FRIEND_HEARTS;
                return Math.max(1, (int) mhConfigHeartsFriend.invoke(cfg));
            } catch (Throwable t) {
                logOnce("Config.heartsToBeConsideredAsFriend", t);
                return DEFAULT_FRIEND_HEARTS;
            }
        }

        @Nullable
        private MemoryModuleType<?> resolvePlayerFollowingMemory() {
            if (playerFollowingChecked) {
                return resolvedPlayerFollowing instanceof MemoryModuleType<?> m ? m : null;
            }
            if (playerFollowingField == null) {
                playerFollowingChecked = true;
                return null;
            }
            try {
                Object ref = playerFollowingField.get(null);
                if (ref != null) {
                    Method getMethod = ref.getClass().getMethod("get");
                    Object val = getMethod.invoke(ref);
                    if (val instanceof MemoryModuleType<?> m) {
                        resolvedPlayerFollowing = m;
                        playerFollowingChecked = true;
                        return m;
                    }
                }
            } catch (Throwable t) {
                logOnce("MemoryModuleTypeMCA.PLAYER_FOLLOWING", t);
                playerFollowingChecked = true;
            }
            return null;
        }

        private static boolean invokeBoolean(@Nullable MethodHandle handle, Object receiver, String label) {
            if (handle == null) return false;
            try {
                return (boolean) handle.invoke(receiver);
            } catch (Throwable t) {
                logOnce(label, t);
                return false;
            }
        }

        private static boolean invokeBoolean(@Nullable MethodHandle handle, Object receiver, Object arg, String label) {
            if (handle == null) return false;
            try {
                return (boolean) handle.invoke(receiver, arg);
            } catch (Throwable t) {
                logOnce(label, t);
                return false;
            }
        }

        @Nullable
        private static Class<?> tryLoad(ClassLoader loader, String name) {
            try {
                return Class.forName(name, false, loader);
            } catch (ClassNotFoundException | LinkageError ignored) {
                return null;
            }
        }

        @Nullable
        private static MethodHandle tryUnreflect(MethodHandles.Lookup lookup, @Nullable Class<?> owner, String name,
                                                 @Nullable Class<?> expectedReturn, Class<?>... params) {
            if (owner == null) return null;
            try {
                for (Method m : owner.getMethods()) {
                    if (!m.getName().equals(name) || m.isBridge() || m.isSynthetic()) continue;
                    if (!Arrays.equals(m.getParameterTypes(), params)) continue;
                    if (expectedReturn != null && !expectedReturn.isAssignableFrom(m.getReturnType())) continue;
                    return lookup.unreflect(m);
                }
            } catch (IllegalAccessException | LinkageError ignored) {
                // Treat inaccessible/broken optional MCA member as unavailable.
            }
            return null;
        }

        @Nullable
        private static Field tryField(@Nullable Class<?> owner, String name) {
            if (owner == null) return null;
            try {
                return owner.getField(name);
            } catch (NoSuchFieldException | LinkageError ignored) {
                return null;
            }
        }

        @Nullable
        private static MethodHandle tryFieldGetter(MethodHandles.Lookup lookup, @Nullable Class<?> owner,
                                                   String name, Class<?> expectedType) {
            Field f = tryField(owner, name);
            if (f == null || f.getType() != expectedType) return null;
            try {
                return lookup.unreflectGetter(f);
            } catch (IllegalAccessException | LinkageError ignored) {
                return null;
            }
        }

        private static void logOnce(String member, Throwable t) {
            if (LOGGED_ERRORS.add(member)) {
                RunicClasses.LOGGER.warn("MCA Reborn reflective ally lookup '{}' failed: {}", member, t.toString());
            }
        }
    }
}
