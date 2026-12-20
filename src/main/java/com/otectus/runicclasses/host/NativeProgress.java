package com.otectus.runicclasses.host;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Standalone Forge progression state stored inside {@code ClassState} when Runic Skills is absent.
 *
 * <p>Stores earned progress above the floor as {@code earnedSteps} in {@code [0, 28]}:
 * displayed earned rank is {@code 1} when {@code earnedSteps == 0} and {@code 8 + earnedSteps}
 * (9..36) thereafter. Effective rank for a real class is {@code 8 + earnedSteps}; Classless holds
 * progress inactive. Promotions cost 2 vanilla XP levels with an integer hundredths-of-a-level
 * discount bank for Bard's Quick Study (5%) and Wizard's Prodigy (10%).
 */
public final class NativeProgress {

    public static final int FLOOR_RANK = 8;
    public static final int MAX_STEPS = 28; // 8 + 28 = 36
    public static final int MAX_RANK = FLOOR_RANK + MAX_STEPS;
    public static final int MARK_RANK = 13;
    public static final int SEAL_RANK = 21;
    public static final int CROWN_RANK = 29;
    public static final int BASE_PROMOTION_HUNDREDTHS = 200; // 2 vanilla XP levels

    /** Earned increments above the level-8 floor, 0..28. */
    public int earnedSteps;
    /** Accumulated integer hundredths of a level saved by Bard/Wizard discount perks, 0..199. */
    public int discountBankHundredths;
    /** Perk paths explicitly toggled off by the player. */
    public final Set<String> disabledPerks = new LinkedHashSet<>();
    /** Power paths currently equipped by the player (up to one Mark, Seal, Crown for current class). */
    public final Set<String> equippedPowers = new LinkedHashSet<>();

    public int displayedEarnedRank() {
        return earnedSteps <= 0 ? 1 : Math.min(MAX_RANK, FLOOR_RANK + earnedSteps);
    }

    public int effectiveRank(boolean hasRealClass) {
        if (!hasRealClass) return 0;
        return Math.min(MAX_RANK, FLOOR_RANK + Math.max(0, Math.min(MAX_STEPS, earnedSteps)));
    }

    public boolean canPromote() {
        return earnedSteps < MAX_STEPS;
    }

    /** Whole vanilla XP levels required for the next promotion given the current fractional discount. */
    public int nextPromotionCostLevels(double discountFraction) {
        int earnedCredit = discountFraction > 0.0 ? (int) Math.round(BASE_PROMOTION_HUNDREDTHS * Math.min(0.5, discountFraction)) : 0;
        int projectedBank = discountBankHundredths + earnedCredit;
        int wholeSaved = Math.min(1, projectedBank / 100);
        return Math.max(1, 2 - wholeSaved);
    }

    /** Applies the discount credit and deducts whole saved levels after XP payment succeeds. */
    public void recordPromotion(double discountFraction) {
        int earnedCredit = discountFraction > 0.0 ? (int) Math.round(BASE_PROMOTION_HUNDREDTHS * Math.min(0.5, discountFraction)) : 0;
        discountBankHundredths = Math.max(0, Math.min(399, discountBankHundredths + earnedCredit));
        int wholeSaved = Math.min(1, discountBankHundredths / 100);
        discountBankHundredths -= wholeSaved * 100;
        earnedSteps = Math.min(MAX_STEPS, Math.max(0, earnedSteps) + 1);
    }

    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("earnedSteps", Math.max(0, Math.min(MAX_STEPS, earnedSteps)));
        tag.putInt("discountBankHundredths", Math.max(0, Math.min(199, discountBankHundredths)));
        ListTag disabled = new ListTag();
        for (String p : disabledPerks) disabled.add(StringTag.valueOf(p));
        tag.put("disabledPerks", disabled);
        ListTag equipped = new ListTag();
        for (String p : equippedPowers) equipped.add(StringTag.valueOf(p));
        tag.put("equippedPowers", equipped);
        return tag;
    }

    public void deserializeNBT(CompoundTag tag) {
        earnedSteps = Math.max(0, Math.min(MAX_STEPS, tag.getInt("earnedSteps")));
        discountBankHundredths = Math.max(0, Math.min(199, tag.getInt("discountBankHundredths")));
        disabledPerks.clear();
        ListTag disabled = tag.getList("disabledPerks", Tag.TAG_STRING);
        for (int i = 0; i < disabled.size() && i < 128; i++) {
            String s = disabled.getString(i);
            if (!s.isEmpty() && s.length() <= 128) disabledPerks.add(s);
        }
        equippedPowers.clear();
        ListTag equipped = tag.getList("equippedPowers", Tag.TAG_STRING);
        for (int i = 0; i < equipped.size() && i < 64; i++) {
            String s = equipped.getString(i);
            if (!s.isEmpty() && s.length() <= 128) equippedPowers.add(s);
        }
    }
}
