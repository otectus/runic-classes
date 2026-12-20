package com.otectus.runicclasses.power.handlers;

import com.otectus.runicclasses.kit.ClassModule;
import com.otectus.runicclasses.kit.Combat;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.Deferred;
import com.otectus.runicclasses.kit.FinalHit;
import com.otectus.runicclasses.kit.Powers;
import com.otectus.runicclasses.kit.UseReceipt;
import com.otectus.runicclasses.registry.RCEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;

/**
 * Cleric Powers. Mark: Radiant Burst; Seal: Ward of Light; Crown: Beacon.
 * Beacon requires positively attributed healing on another ally (MED-04) and avoids downgrading
 * stronger Regeneration effects during refresh (MED-05).
 */
public final class ClericPowers implements ClassModule {

    static final String RADIANT_BURST = "cls_cleric_radiant_burst";
    static final String WARD_OF_LIGHT = "cls_cleric_ward_of_light";
    static final String BEACON = "cls_cleric_beacon";

    @Override
    public void kill(ServerPlayer member, LivingEntity victim, DamageSource source) {
        if (!Combat.isUndead(victim) || !Powers.trigger(member, RADIANT_BURST, member.level().getGameTime(), member)) return;
        member.heal((float) Powers.value(RADIANT_BURST, "self_heal", 2.0));
        float allyHeal = (float) Powers.value(RADIANT_BURST, "ally_heal", 1.0);
        for (LivingEntity ally : Combat.alliesNear(member, member.position(), Powers.value(RADIANT_BURST, "radius_blocks", 4.0), false)) {
            ally.heal(allyHeal);
        }
    }

    @Override
    public void allyDamaged(ServerPlayer member, LivingEntity ally, FinalHit hit) {
        if (member.distanceTo(ally) > Powers.value(WARD_OF_LIGHT, "radius_blocks", 8.0)) return;
        if (hit.fraction() < Powers.value(WARD_OF_LIGHT, "hit_fraction", 0.20) || hit.healthAfter() <= 0.0f) return;
        if (!Powers.trigger(member, WARD_OF_LIGHT, hit.now, ally)) return;
        int duration = Powers.ticks(WARD_OF_LIGHT, "duration_ticks", 100);
        Deferred.forAlly(member, ally, (owner, liveAlly) ->
                liveAlly.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, 0)));
    }

    @Override
    public void spellHealed(ServerPlayer member, LivingEntity target, float amount) {
        if (amount > 0.0f && target != member && target.getHealth() < target.getMaxHealth() && Combat.isAlly(member, target)) {
            light(member);
        }
    }

    @Override
    public void projectileImpact(ServerPlayer member, ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrownPotion potion)) return;
        boolean healing = PotionUtils.getMobEffects(potion.getItem()).stream().anyMatch(e -> e.getEffect() == MobEffects.HEAL);
        if (!healing) return;
        // Record splash location; Beacon lights ONLY if a LivingHealEvent positively heals another ally (MED-04).
        Vec3 impact = event.getRayTraceResult().getLocation();
        UseReceipt.recordHealingSplash(member, impact, member.level().getGameTime());
    }

    /** Called from {@link com.otectus.runicclasses.kit.KitDispatcher#onHeal} after a positive attributed splash heal. */
    public static void onVerifiedAllyPotionHeal(ServerPlayer cleric, LivingEntity healedAlly) {
        if (healedAlly != cleric && Combat.isAlly(cleric, healedAlly)) {
            light(cleric);
        }
    }

    private static void light(ServerPlayer member) {
        long now = member.level().getGameTime();
        if (!Powers.trigger(member, BEACON, now, member)) return;
        CombatMemory.of(member).open("beacon", now + Powers.ticks(BEACON, "duration_ticks", 160));
        refresh(member);
    }

    @Override
    public void tick(ServerPlayer member, long now) {
        if (Powers.ready(member, BEACON) && CombatMemory.of(member).isOpen("beacon", now)) refresh(member);
    }

    private static void refresh(ServerPlayer member) {
        for (LivingEntity ally : Combat.alliesNear(member, member.position(), Powers.value(BEACON, "radius_blocks", 8.0), true)) {
            ally.addEffect(new MobEffectInstance(RCEffects.BEACON.get(), 30, 0, true, false, true));
            MobEffectInstance existing = ally.getEffect(MobEffects.REGENERATION);
            if (existing == null || (existing.getAmplifier() == 0 && existing.getDuration() <= 60)) {
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, true, true));
            }
        }
    }
}
