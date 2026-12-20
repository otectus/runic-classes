package com.otectus.runicclasses.kit;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * One hit at {@code LivingDamageEvent} — AFTER armour, resistance, and absorption have already been
 * deducted in vanilla {@code LivingEntity.actuallyHurt} (HIGH-04).
 *
 * <p>{@link #healthAfter()} therefore computes {@code max(0, healthBefore - amount)} directly without
 * subtracting absorption a second time.
 */
public final class FinalHit {

    @Nullable public final LivingEntity attacker;
    public final LivingEntity victim;
    public final DamageSource source;
    public final long now;
    public final float healthBefore;
    public final float maxHealth;
    public final boolean melee;
    public final boolean projectile;
    public final boolean magic;
    float amount;

    FinalHit(@Nullable LivingEntity attacker, LivingEntity victim, DamageSource source, float amount, long now) {
        this.attacker = attacker;
        this.victim = victim;
        this.source = source;
        this.amount = Math.max(0.0f, amount);
        this.now = now;
        this.healthBefore = victim.getHealth();
        this.maxHealth = Math.max(1.0f, victim.getMaxHealth());
        this.melee = attacker != null && Combat.isMelee(source, attacker);
        this.projectile = attacker != null && Combat.isProjectile(source, attacker);
        this.magic = Combat.isMagic(source);
    }

    public float amount() {
        return amount;
    }

    /** Negates or lowers the hit. Never raises it. */
    public void setAmount(float lower) {
        if (Float.isFinite(lower) && lower < amount) amount = Math.max(0.0f, lower);
    }

    /** Projected remaining health after this final damage is applied (HIGH-04: no double absorption subtraction). */
    public float healthAfter() {
        return Math.max(0.0f, healthBefore - amount);
    }

    /** The final hit as a share of the victim's maximum health. */
    public float fraction() {
        return amount / maxHealth;
    }

    /** True when a positive, nonlethal hit takes the victim from strictly above {@code share} to at or below it. */
    public boolean crossesBelow(double share) {
        if (amount <= 0.0f) return false;
        double line = share * maxHealth;
        float after = healthAfter();
        return healthBefore > line && after <= line && after > 0.0f;
    }

    /** True when a positive, nonlethal hit leaves the victim at or below {@code share} of max health. */
    public boolean leavesAtOrBelow(double share) {
        if (amount <= 0.0f) return false;
        float after = healthAfter();
        return after > 0.0f && after <= share * maxHealth;
    }
}
