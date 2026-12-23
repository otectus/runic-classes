package com.otectus.runicclasses.kit;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.integration.instruments.InstrumentIntegration;
import com.otectus.runicclasses.perk.handlers.BardPerks;
import com.otectus.runicclasses.perk.handlers.DruidPerks;
import com.otectus.runicclasses.power.handlers.ClericPowers;
import com.otectus.runicclasses.registry.RCEffects;
import com.otectus.runicclasses.service.ClassHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central Forge event router for class modules.
 *
 * <p>Host-independent; tracks online members by {@code (classPath, dimension) -> Set<UUID>} updated
 * immediately on transitions (MED-01); enforces HIGH-04 final-damage ordering (negation first, zero
 * bail before aggressor/healing/attacker credit); records verified potion throws (HIGH-08) and
 * attributes thrown healing potions to Cleric Beacon on positive heal (MED-04).
 */
public final class KitDispatcher {

    private static final Map<String, List<ClassModule>> MODULES = new HashMap<>();
    private static final Map<String, Map<ResourceKey<Level>, Set<UUID>>> MEMBER_INDEX = new ConcurrentHashMap<>();
    private static final Map<UUID, IndexedEntry> PLAYER_INDEX = new ConcurrentHashMap<>();
    private static final Map<LivingHurtEvent, Float> UNSCALED = new WeakHashMap<>();

    private record IndexedEntry(String classPath, ResourceKey<Level> dimension) {}

    private KitDispatcher() {}

    public static void register(String classPath, ClassModule module) {
        MODULES.computeIfAbsent(classPath, k -> new ArrayList<>()).add(module);
    }

    static List<ClassModule> modules(@Nullable Player player) {
        if (player == null || player instanceof FakePlayer) return List.of();
        String applied = ClassHelper.appliedClass(player);
        if (applied.isEmpty()) return List.of();
        List<ClassModule> list = MODULES.get(applied);
        return list == null ? List.of() : list;
    }

    @Nullable
    private static ServerPlayer member(@Nullable Entity entity) {
        return entity instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && !ClassHelper.appliedClass(player).isEmpty() ? player : null;
    }

    /** Updates one player's entry in the per-level UUID index immediately on login, swap, or dimension change. */
    public static void reindexPlayer(ServerPlayer player) {
        if (player == null || player instanceof FakePlayer) return;
        UUID uuid = player.getUUID();
        removePlayer(uuid);
        String applied = ClassHelper.appliedClass(player);
        if (applied.isEmpty() || player.isRemoved()) return;
        ResourceKey<Level> dim = player.level().dimension();
        MEMBER_INDEX
                .computeIfAbsent(applied, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(dim, k -> ConcurrentHashMap.newKeySet())
                .add(uuid);
        PLAYER_INDEX.put(uuid, new IndexedEntry(applied, dim));
    }

    public static void removePlayer(UUID uuid) {
        IndexedEntry prev = PLAYER_INDEX.remove(uuid);
        if (prev == null) return;
        Map<ResourceKey<Level>, Set<UUID>> byDim = MEMBER_INDEX.get(prev.classPath());
        if (byDim != null) {
            Set<UUID> set = byDim.get(prev.dimension());
            if (set != null) set.remove(uuid);
        }
    }

    /** Online members of {@code classPath} in {@code level}, resolved live from the server player list. */
    public static List<ServerPlayer> onlineMembers(String classPath, Level level) {
        Map<ResourceKey<Level>, Set<UUID>> byDim = MEMBER_INDEX.get(classPath);
        if (byDim == null) return List.of();
        Set<UUID> ids = byDim.get(level.dimension());
        if (ids == null || ids.isEmpty()) return List.of();
        MinecraftServer server = level.getServer();
        if (server == null) return List.of();
        List<ServerPlayer> out = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null && !sp.isRemoved() && sp.level().dimension().equals(level.dimension())
                    && classPath.equals(ClassHelper.appliedClass(sp))) {
                out.add(sp);
            }
        }
        return out;
    }

    private static void repairIndex(MinecraftServer server) {
        MEMBER_INDEX.clear();
        PLAYER_INDEX.clear();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            reindexPlayer(player);
        }
    }

    public static int onlineMemberCount() {
        return PLAYER_INDEX.size();
    }

    // -- hits ------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurtFirst(LivingHurtEvent event) {
        if (!event.getEntity().level().isClientSide()) UNSCALED.put(event, event.getAmount());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        DamageSource source = event.getSource();
        long now = target.level().getGameTime();
        float amount = event.getAmount();
        Float recorded = UNSCALED.remove(event);
        float unscaled = recorded != null ? recorded : amount;
        Entity sourceEntity = source.getEntity();
        boolean primary = Hosts.combat().allowsStandardOutgoingModifiers();

        ServerPlayer attacker = member(sourceEntity);
        if (attacker != null && primary && attacker != target) {
            CombatMemory memory = CombatMemory.of(attacker);
            Hit hit = new Hit(attacker, attacker, target, source, amount, now);
            for (ClassModule module : modules(attacker)) module.outgoing(hit);
            amount = hit.applyOutgoing(amount, unscaled);
            memory.lastAttackTick = now;
            memory.lastCombatTick = now;
        } else if (sourceEntity instanceof TamableAnimal pet && pet.isTame() && pet.getOwner() instanceof ServerPlayer owner
                && member(owner) != null && primary) {
            Hit hit = new Hit(owner, pet, target, source, amount, now);
            for (ClassModule module : modules(owner)) module.petOutgoing(hit);
            amount = hit.applyOutgoing(amount, unscaled);
        }

        // Beacon (Cleric Crown): anyone carrying the light deals more, member or not.
        if (primary && sourceEntity instanceof LivingEntity living && living != target
                && living.hasEffect(RCEffects.BEACON.get())) {
            amount += (float) (unscaled * Powers.value("cls_cleric_beacon", "damage_bonus", 0.15));
        }

        // Crescendo (Bard): hits by allies near a Bard in the same dimension count toward the party heal.
        if (primary && sourceEntity instanceof LivingEntity ally && ally != target) {
            for (ServerPlayer bard : onlineMembers("bard", ally.level())) {
                if (Combat.isAlly(bard, ally)) {
                    Hit hit = new Hit(bard, ally, target, source, amount, now);
                    for (ClassModule module : modules(bard)) module.allyHit(bard, ally, hit);
                }
            }
        }

        ServerPlayer victim = member(target);
        if (victim != null) {
            CombatMemory memory = CombatMemory.of(victim);
            LivingEntity attackerEntity = sourceEntity instanceof LivingEntity l ? l : null;
            Hit hit = new Hit(victim, attackerEntity, victim, source, amount, now);
            for (ClassModule module : modules(victim)) module.incoming(hit);
            // Native-mode Magic Resist equivalent when Runic Skills is absent (1B).
            if (!Hosts.progression().isRunicSkills() && hit.magic) {
                if (Perks.on(victim, "cls_sorcerer_arcane_skin")) hit.reduce(Perks.pct("cls_sorcerer_arcane_skin", 0));
                if (Perks.on(victim, "cls_wizard_counter_ward")) hit.reduce(Perks.pct("cls_wizard_counter_ward", 0));
            }
            amount = hit.applyIncoming(amount);
            memory.lastHurtTick = now;
            memory.lastCombatTick = now;
        }
        if (amount != event.getAmount()) event.setAmount(amount);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || event.getAmount() <= 0.0f) return;
        DamageSource source = event.getSource();
        long now = target.level().getGameTime();
        LivingEntity attacker = source.getEntity() instanceof LivingEntity l ? l : null;

        FinalHit hit = new FinalHit(attacker, target, source, event.getAmount(), now);
        ServerPlayer victim = member(target);

        // Phase 1: Evaluate negation FIRST (HIGH-04). If negated to 0, bail before aggressor/healing/credit!
        if (victim != null) {
            for (ClassModule module : modules(victim)) {
                module.incomingNegate(hit);
                if (hit.amount() <= 0.0f) break;
            }
        }
        if (hit.amount() <= 0.0f) {
            event.setAmount(0.0f);
            return;
        }

        // Phase 2: Record aggressor with victim identity, owner, and dimension (HIGH-05).
        boolean validVictim = target instanceof Player || (target instanceof TamableAnimal pet && pet.isTame());
        if (validVictim && attacker != null && !(attacker instanceof Player)) {
            CombatMemory.markAggressor(attacker, target, now);
        }

        // Phase 3: Victim final-damage reactions (thresholds, shields, retaliation).
        if (victim != null) {
            for (ClassModule module : modules(victim)) module.incomingFinal(hit);
        }
        if (hit.amount() <= 0.0f) {
            event.setAmount(0.0f);
            return;
        }

        // Phase 4: Allied support reactions in the same dimension (Anthem, Ward of Light).
        if (validVictim || AllyPolicy.isMcaAllyCandidate(target)) {
            for (ServerPlayer bard : onlineMembers("bard", target.level())) {
                if (Combat.isAlly(bard, target)) {
                    for (ClassModule module : modules(bard)) module.allyDamaged(bard, target, hit);
                }
            }
            for (ServerPlayer cleric : onlineMembers("cleric", target.level())) {
                if (Combat.isAlly(cleric, target)) {
                    for (ClassModule module : modules(cleric)) module.allyDamaged(cleric, target, hit);
                }
            }
        }

        // Phase 5: Attacker final-damage reactions (primary hits only).
        ServerPlayer striker = member(attacker);
        if (striker != null && striker != target && Hosts.combat().allowsStandardOutgoingModifiers()) {
            for (ClassModule module : modules(striker)) module.outgoingFinal(hit);
        }
        if (hit.amount() != event.getAmount()) event.setAmount(hit.amount());
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        ServerPlayer victim = member(event.getEntity());
        if (victim == null || event.getEntity().level().isClientSide()) return;
        for (ClassModule module : modules(victim)) {
            if (module.avoid(victim, event)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dying = event.getEntity();
        if (dying.level().isClientSide()) return;
        if (dying instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            for (ClassModule module : modules(player)) {
                if (module.survive(player, event)) {
                    event.setCanceled(true);
                    return;
                }
            }
            for (ServerPlayer paladin : onlineMembers("paladin", player.level())) {
                if (paladin == player || !Combat.isAlly(paladin, player)) continue;
                for (ClassModule module : modules(paladin)) {
                    if (module.allySurvive(paladin, player, event)) {
                        event.setCanceled(true);
                        return;
                    }
                }
            }
            return;
        }
        ServerPlayer killer = member(event.getSource().getEntity());
        if (killer != null) {
            for (ClassModule module : modules(killer)) module.kill(killer, dying, event.getSource());
        }
    }

    // -- discrete combat events ------------------------------------------------------------------

    @SubscribeEvent
    public static void onBlock(ShieldBlockEvent event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null || member.level().isClientSide()) return;
        for (ClassModule module : modules(member)) module.blocked(member, event);
    }

    @SubscribeEvent
    public static void onCrit(CriticalHitEvent event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null || event.getResult() == Event.Result.DENY) return;
        for (ClassModule module : modules(member)) module.crit(member, event);
    }

    @SubscribeEvent
    public static void onLooting(LootingLevelEvent event) {
        if (event.getDamageSource() == null) return;
        ServerPlayer member = member(event.getDamageSource().getEntity());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.looting(member, event.getEntity(), event);
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        BarbarianKnockback.apply(event);
    }

    // -- effects & healing -----------------------------------------------------------------------

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null || event.getEffectInstance() == null) return;
        for (ClassModule module : modules(member)) {
            if (!module.effectApplicable(member, event.getEffectInstance())) {
                event.setResult(Event.Result.DENY);
                return;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onEffectAdded(MobEffectEvent.Added event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || event.getEffectInstance() == null) return;
        ServerPlayer self = member(target);
        if (self != null) for (ClassModule module : modules(self)) module.selfEffectAdded(self, event);

        Entity source = event.getEffectSource();
        ServerPlayer inflictor = source instanceof Projectile projectile ? member(projectile.getOwner()) : member(source);
        if (inflictor != null && inflictor != target) {
            for (ClassModule module : modules(inflictor)) module.effectInflicted(inflictor, target, event);
        }
        for (ServerPlayer bard : onlineMembers("bard", target.level())) {
            if (Combat.isAlly(bard, target)) {
                for (ClassModule module : modules(bard)) module.allyEffectAdded(bard, target, event);
            }
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || event.getAmount() <= 0.0f) return;
        ServerPlayer member = member(entity);
        if (member != null) {
            for (ClassModule module : modules(member)) module.heal(member, event);
        }
        // Positive attributed thrown healing potion -> Cleric Beacon (MED-04).
        if (event.getAmount() > 0.0f && entity.getHealth() < entity.getMaxHealth()) {
            long now = entity.level().getGameTime();
            UUID clericId = UseReceipt.findClericSplashCredit(entity, now);
            if (clericId != null && entity.level().getServer() != null) {
                ServerPlayer cleric = entity.level().getServer().getPlayerList().getPlayer(clericId);
                if (cleric != null && "cleric".equals(ClassHelper.appliedClass(cleric)) && Combat.isAlly(cleric, entity)) {
                    ClericPowers.onVerifiedAllyPotionHeal(cleric, entity);
                }
            }
        }
    }

    // -- items, movement, interaction ------------------------------------------------------------

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.level().isClientSide() && member(player) != null) {
            PerkAttributes.refresh(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.isCanceled() || event.getSide().isClient()) return;
        ServerPlayer member = member(event.getEntity());
        if (member != null) {
            UseReceipt.recordPotionThrowStart(member, event.getHand(), event.getItemStack());
        }
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.crafted(member, event.getCrafting());
    }

    @SubscribeEvent
    public static void onUsed(LivingEntityUseItemEvent.Finish event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.usedItem(member, event.getItem());
    }

    @SubscribeEvent
    public static void onUseStarted(LivingEntityUseItemEvent.Start event) {
        ServerPlayer member = member(event.getEntity());
        if (member != null) InstrumentIntegration.itemUseStarted(member, event.getItem());
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.fall(member, event);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.breakSpeed(member, event);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.interact(member, event);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof Projectile projectile)) return;
        ServerPlayer member = member(projectile.getOwner());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.projectileSpawned(member, projectile);
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide()) return;
        ServerPlayer member = member(projectile.getOwner());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.projectileImpact(member, event);
    }

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        ServerPlayer member = member(event.getEntity());
        if (member == null) return;
        for (ClassModule module : modules(member)) module.containerOpened(member, event.getContainer());
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        ServerPlayer member = member(player);
        if (member != null) {
            for (ClassModule module : modules(member)) module.containerClosed(member, event.getContainer());
        }
        // Always release tracked Silver Tongue discounts even if the player changed class mid-trade.
        BardPerks.releaseDiscounts(player.getUUID(), event.getContainer());
    }

    // -- ticks -----------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player instanceof FakePlayer) return;
        ServerPlayer active = member(player);
        if (active == null) return;

        // Advance Druid's budgeted grove scan (<= 81 blocks/tick across 5 ticks) only when active (MED-03).
        CombatMemory memory = CombatMemory.of(active);
        if (memory.groveScanActive) {
            DruidPerks.advanceGroveScan(active, memory);
        }

        // Staggered 10-tick pass for active class members only (MED-01).
        if ((active.tickCount + active.getId()) % 10 != 0) return;
        long now = active.level().getGameTime();
        PerkAttributes.refresh(active);
        InstrumentIntegration.periodicTick(active, now);
        net.minecraft.world.phys.Vec3 pos = active.position();
        if (pos.distanceToSqr(memory.lastPos) > 0.0025) {
            memory.lastPos = pos;
            memory.lastMoveTick = now;
        }
        for (ClassModule module : modules(active)) module.tick(active, now);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        Deferred.drain(server);
        if (server != null && server.getTickCount() % 100 == 0) {
            repairIndex(server);
            Hosts.progression().refreshPowerGatesIfChanged();
        }
    }

    // -- bridge entry points ---------------------------------------------------------------------

    public static void spellCast(ServerPlayer player, SpellCast cast) {
        for (ClassModule module : modules(player)) module.spellCast(player, cast);
    }

    public static int spellLevelBonus(ServerPlayer player) {
        int bonus = 0;
        for (ClassModule module : modules(player)) bonus += Math.max(0, module.spellLevelBonus(player));
        return bonus;
    }

    public static void spellHealed(ServerPlayer caster, LivingEntity target, float amount) {
        for (ClassModule module : modules(caster)) module.spellHealed(caster, target, amount);
    }

    /** Host-independent discount query used by both Runic Skills and native progression. */
    public static double levelUpDiscount(Player player, @Nullable String skillName) {
        double discount = 0.0;
        for (ClassModule module : modules(player)) discount += Math.max(0.0, module.levelUpDiscount(player, skillName));
        return discount;
    }

    public static void clear() {
        MEMBER_INDEX.clear();
        PLAYER_INDEX.clear();
        UNSCALED.clear();
        RunicClasses.LOGGER.debug("Class effect state cleared.");
    }
}
