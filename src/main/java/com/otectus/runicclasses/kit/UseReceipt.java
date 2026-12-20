package com.otectus.runicclasses.kit;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks verified, server-authoritative item-consumption and healing-attribution receipts (HIGH-08, MED-04).
 *
 * <p>Eliminates phantom potion refunds (creative, dispenser, canceled or unconsumed throws) and
 * phantom Beacon procs (empty thrown potion impacts that healed nobody).
 */
public final class UseReceipt {

    /** Pending verified paid potion throw awaiting its matching {@code ThrownPotion} entity spawn. */
    public record PotionThrow(InteractionHand hand, ItemStack originalSingle, int countBefore, long tick) {}

    /** Pending thrown healing potion impact awaiting positive attributed {@code LivingHealEvent} on an ally. */
    public record HealingSplash(UUID clericId, ResourceKey<Level> dimension, Vec3 impact, long tick) {}

    private static final Map<UUID, PotionThrow> POTION_THROWS = new ConcurrentHashMap<>();
    private static final Map<UUID, HealingSplash> HEALING_SPLASHES = new ConcurrentHashMap<>();

    private UseReceipt() {}

    /** Recorded on {@code RightClickItem} (non-canceled, survival) when throwing a potion. */
    public static void recordPotionThrowStart(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        if (player.getAbilities().instabuild || stack.isEmpty() || !(stack.getItem() instanceof ThrowablePotionItem)) return;
        POTION_THROWS.put(player.getUUID(), new PotionThrow(
                hand, stack.copyWithCount(1), stack.getCount(), player.level().getGameTime()));
    }

    /**
     * Consumes and returns the original single-item copy ONLY if this player genuinely initiated a
     * survival potion throw on this tick (or previous tick) and their hand stack actually decremented.
     */
    @Nullable
    public static ItemStack consumeVerifiedPotionThrow(ServerPlayer player) {
        if (player.getAbilities().instabuild) {
            POTION_THROWS.remove(player.getUUID());
            return null;
        }
        PotionThrow receipt = POTION_THROWS.remove(player.getUUID());
        if (receipt == null) return null;
        long now = player.level().getGameTime();
        if (now - receipt.tick() > 2L) return null;
        ItemStack nowHeld = player.getItemInHand(receipt.hand());
        boolean decremented = nowHeld.isEmpty()
                || !ItemStack.isSameItemSameTags(nowHeld, receipt.originalSingle())
                || nowHeld.getCount() < receipt.countBefore();
        return decremented ? receipt.originalSingle().copy() : null;
    }

    /** Records a thrown healing potion impact for Cleric Beacon attribution on the same tick. */
    public static void recordHealingSplash(ServerPlayer cleric, Vec3 impact, long now) {
        HEALING_SPLASHES.put(cleric.getUUID(), new HealingSplash(
                cleric.getUUID(), cleric.level().dimension(), impact, now));
        if (HEALING_SPLASHES.size() > 256) {
            HEALING_SPLASHES.values().removeIf(s -> now - s.tick() > 2L);
        }
    }

    /**
     * Finds and consumes a matching same-tick thrown healing potion impact near {@code healedEntity}
     * (excluding the Cleric healing themselves alone).
     */
    @Nullable
    public static UUID findClericSplashCredit(net.minecraft.world.entity.LivingEntity healedEntity, long now) {
        if (HEALING_SPLASHES.isEmpty()) return null;
        ResourceKey<Level> dim = healedEntity.level().dimension();
        for (Map.Entry<UUID, HealingSplash> entry : HEALING_SPLASHES.entrySet()) {
            HealingSplash splash = entry.getValue();
            if (now - splash.tick() > 1L) {
                HEALING_SPLASHES.remove(entry.getKey(), splash);
                continue;
            }
            if (!splash.dimension().equals(dim)) continue;
            if (healedEntity.getUUID().equals(splash.clericId())) continue;
            if (healedEntity.position().distanceToSqr(splash.impact()) <= 20.25) { // 4.5 blocks
                return splash.clericId();
            }
        }
        return null;
    }

    public static void forget(UUID player) {
        POTION_THROWS.remove(player);
        HEALING_SPLASHES.remove(player);
    }

    public static void clearAll() {
        POTION_THROWS.clear();
        HEALING_SPLASHES.clear();
    }
}
