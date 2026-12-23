package com.otectus.runicclasses.perk.handlers;

import com.otectus.runicclasses.kit.BardPerformance;
import com.otectus.runicclasses.kit.ClassModule;
import com.otectus.runicclasses.kit.Combat;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.EffectDurations;
import com.otectus.runicclasses.kit.Hit;
import com.otectus.runicclasses.kit.Perks;
import com.otectus.runicclasses.registry.RCEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.ToIntFunction;

/** Bard (Intelligence / Fortune) — Cadence. Host-independent. */
public final class BardPerks implements ClassModule {

    static final String QUICK_STUDY = "cls_bard_quick_study";
    static final String SILVER_TONGUE = "cls_bard_silver_tongue";
    static final String BATTLE_HYMN = "cls_bard_battle_hymn";
    static final String HEXBREAKING_HYMN = "cls_bard_hexbreaking_hymn";
    static final String CRESCENDO = "cls_bard_crescendo";

    private static final Set<MobEffectInstance> CHARMED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final TradeDiscountTracker TRADE_DISCOUNTS = new TradeDiscountTracker();

    @Override
    public double levelUpDiscount(Player member, @Nullable String skillName) {
        return Perks.on(member, QUICK_STUDY) ? Perks.pct(QUICK_STUDY, 0) : 0.0;
    }

    @Override
    public void containerOpened(ServerPlayer member, AbstractContainerMenu menu) {
        if (!(menu instanceof MerchantMenu)) return;
        if (!Perks.on(member, SILVER_TONGUE)) {
            TRADE_DISCOUNTS.applyForContainerOpen(member.getUUID(), menu, List.of(), offer -> 0);
            return;
        }
        double share = Perks.pct(SILVER_TONGUE, 0);
        boolean runecraftCoreLoaded = ModList.get() != null && ModList.get().isLoaded("runecraftcore");
        List<MerchantOffer> offers = new ArrayList<>();
        for (AbstractVillager villager : member.level().getEntitiesOfClass(AbstractVillager.class,
                member.getBoundingBox().inflate(8.0),
                v -> v.getTradingPlayer() == member && !(v instanceof WanderingTrader))) {
            offers.addAll(villager.getOffers());
        }
        TRADE_DISCOUNTS.applyForContainerOpen(member.getUUID(), menu, offers, offer -> {
            ResourceLocation baseItemId = ForgeRegistries.ITEMS.getKey(offer.getBaseCostA().getItem());
            if (shouldSkipOfferForCoinHaggler(runecraftCoreLoaded, baseItemId == null ? null : baseItemId.getNamespace())) {
                return 0;
            }
            return computeDiscount(offer.getBaseCostA().getCount(), share);
        });
    }

    @Override
    public void containerClosed(ServerPlayer member, AbstractContainerMenu menu) {
        releaseDiscounts(member.getUUID(), menu);
    }

    /** Rolls back any still-applied Silver Tongue deltas for a closed trade container. */
    public static void releaseDiscounts(@Nullable UUID playerId, @Nullable AbstractContainerMenu menu) {
        if (playerId == null) return;
        if (menu == null || menu instanceof MerchantMenu) {
            TRADE_DISCOUNTS.rollbackForContainer(playerId, menu);
        }
    }

    /** Releases any active Silver Tongue trade-discount session on player logout. */
    public static void forget(@Nullable UUID playerId) {
        if (playerId != null) TRADE_DISCOUNTS.forget(playerId);
    }

    /** Clears all transient Bard trade-discount state on server stop. */
    public static void clear() {
        TRADE_DISCOUNTS.clear();
        CHARMED.clear();
    }

    static int computeDiscount(int baseCount, double share) {
        if (baseCount < 2 || share <= 0.0) return 0;
        int raw = Math.max(1, (int) Math.round(baseCount * share));
        return Math.min(raw, baseCount - 1);
    }

    static boolean shouldSkipOfferForCoinHaggler(boolean runecraftCoreLoaded, @Nullable String baseCostNamespace) {
        return runecraftCoreLoaded && "numismaticoverhaul".equals(baseCostNamespace);
    }

    /**
     * Tracks per-player/per-container and per-offer Silver Tongue {@code specialPriceDiff} deltas
     * (SE-016, matching Runic Skills' {@code hagglerDeltas} rollback safety).
     *
     * <p>Prevents discount double-stacking if {@code containerOpened} fires twice for the same
     * container or if a villager skips {@code resetSpecialPrices()} on close, while never
     * overcharging when vanilla {@code resetSpecialPrices()} already zeroed {@code specialPriceDiff}.
     */
    static final class TradeDiscountTracker {

        private record AppliedDelta(UUID playerId, int delta, int appliedDiff) {}

        private static final class PlayerSession {
            final WeakReference<Object> containerRef;
            final IdentityHashMap<MerchantOffer, AppliedDelta> deltas;

            PlayerSession(Object container, IdentityHashMap<MerchantOffer, AppliedDelta> deltas) {
                this.containerRef = new WeakReference<>(container);
                this.deltas = deltas;
            }

            boolean matchesContainer(@Nullable Object container) {
                return container != null && containerRef.get() == container;
            }

            boolean containerExpired() {
                return containerRef.get() == null;
            }
        }

        private final Map<UUID, PlayerSession> sessions = new HashMap<>();
        private final WeakHashMap<MerchantOffer, AppliedDelta> activeByOffer = new WeakHashMap<>();

        synchronized void applyForContainerOpen(UUID playerId,
                                                Object container,
                                                Iterable<MerchantOffer> offers,
                                                ToIntFunction<MerchantOffer> discountCalculator) {
            if (playerId == null || container == null) return;
            PlayerSession existing = sessions.remove(playerId);
            boolean sameMenu = existing != null && existing.matchesContainer(container);
            if (existing != null) {
                rollbackSession(existing, sameMenu);
            }

            IdentityHashMap<MerchantOffer, AppliedDelta> applied = new IdentityHashMap<>();
            for (MerchantOffer offer : offers) {
                if (offer == null) continue;
                AppliedDelta stale = activeByOffer.remove(offer);
                if (stale != null) {
                    detachFromOwnerSession(stale.playerId(), offer, stale);
                    rollbackOfferIfStillApplied(offer, stale, false);
                }
                int discount = discountCalculator.applyAsInt(offer);
                if (discount <= 0) continue;
                int delta = -discount;
                offer.addToSpecialPriceDiff(delta);
                int postDiff = offer.getSpecialPriceDiff();
                AppliedDelta rec = new AppliedDelta(playerId, delta, postDiff);
                applied.put(offer, rec);
                activeByOffer.put(offer, rec);
            }

            if (!applied.isEmpty()) {
                sessions.put(playerId, new PlayerSession(container, applied));
            }
        }

        synchronized void rollbackForContainer(UUID playerId, @Nullable Object container) {
            if (playerId == null) return;
            PlayerSession session = sessions.get(playerId);
            if (session == null) return;
            if (container == null || session.matchesContainer(container) || session.containerExpired()) {
                sessions.remove(playerId);
                rollbackSession(session, false);
            }
        }

        synchronized void forget(UUID playerId) {
            if (playerId == null) return;
            PlayerSession session = sessions.remove(playerId);
            if (session != null) {
                rollbackSession(session, false);
            }
        }

        synchronized void clear() {
            sessions.clear();
            activeByOffer.clear();
        }

        synchronized int activeSessionCount() {
            return sessions.size();
        }

        synchronized int trackedOfferCount() {
            return activeByOffer.size();
        }

        private void rollbackSession(PlayerSession session, boolean sameOpenContainer) {
            for (Map.Entry<MerchantOffer, AppliedDelta> entry : session.deltas.entrySet()) {
                MerchantOffer offer = entry.getKey();
                AppliedDelta rec = entry.getValue();
                if (activeByOffer.get(offer) == rec) {
                    activeByOffer.remove(offer);
                }
                rollbackOfferIfStillApplied(offer, rec, sameOpenContainer);
            }
            session.deltas.clear();
        }

        private void detachFromOwnerSession(UUID ownerId, MerchantOffer offer, AppliedDelta expected) {
            PlayerSession ownerSession = sessions.get(ownerId);
            if (ownerSession == null) return;
            if (ownerSession.deltas.get(offer) == expected) {
                ownerSession.deltas.remove(offer);
                if (ownerSession.deltas.isEmpty()) {
                    sessions.remove(ownerId);
                }
            }
        }

        private static void rollbackOfferIfStillApplied(MerchantOffer offer,
                                                        AppliedDelta rec,
                                                        boolean sameOpenContainer) {
            int current = offer.getSpecialPriceDiff();
            if (shouldRollback(current, rec, sameOpenContainer)) {
                offer.addToSpecialPriceDiff(-rec.delta());
            }
        }

        private static boolean shouldRollback(int current, AppliedDelta rec, boolean sameOpenContainer) {
            if (sameOpenContainer) {
                // Same open container firing twice: undo unless something explicitly zeroed specialPriceDiff.
                return !(current == 0 && rec.appliedDiff() != 0);
            }
            // Close / reopen: vanilla resetSpecialPrices() zeroes specialPriceDiff, so never add +discount
            // when current == 0 or when current rose above our post-discount diff after a reset.
            return current != 0 && current <= rec.appliedDiff();
        }
    }

    @Override
    public void tick(ServerPlayer member, long now) {
        if (!Perks.on(member, BATTLE_HYMN)
                || (!Combat.inCombat(member, now) && !BardPerformance.active(member, now))) return;
        for (LivingEntity ally : Combat.alliesNear(member, member.position(), Perks.v(BATTLE_HYMN, 0), true)) {
            ally.addEffect(new MobEffectInstance(RCEffects.BATTLE_HYMN.get(), 40, 0, true, false, true));
        }
    }

    @Override
    public void allyEffectAdded(ServerPlayer member, LivingEntity ally, MobEffectEvent.Added event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance.getEffect().getCategory() != MobEffectCategory.HARMFUL || !Perks.on(member, HEXBREAKING_HYMN)) return;
        if (ally.distanceTo(member) > Perks.v(HEXBREAKING_HYMN, 0) || !CHARMED.add(instance)) return;
        EffectDurations.scale(instance, Math.max(0.1, 1.0 - Perks.pct(HEXBREAKING_HYMN, 1)));
    }

    @Override
    public void allyHit(ServerPlayer member, LivingEntity ally, Hit hit) {
        if (!Perks.on(member, CRESCENDO) || ally.distanceTo(member) > Perks.v(CRESCENDO, 0)) return;
        contributeCrescendo(member);
    }

    public static void performanceBeat(ServerPlayer member) {
        if (Perks.on(member, CRESCENDO)) contributeCrescendo(member);
    }

    private static void contributeCrescendo(ServerPlayer member) {
        CombatMemory memory = CombatMemory.of(member);
        if (memory.increment("crescendo") < 10) return;
        memory.reset("crescendo");
        float heal = (float) Perks.v(CRESCENDO, 1);
        for (LivingEntity friend : Combat.alliesNear(member, member.position(), Perks.v(CRESCENDO, 0), true)) friend.heal(heal);
    }
}
