package com.otectus.runicclasses.perk.handlers;

import com.otectus.runicclasses.kit.ClassModule;
import com.otectus.runicclasses.kit.Combat;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.Hit;
import com.otectus.runicclasses.kit.Perks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;

/**
 * Monk (Dexterity / Endurance) — Breath.
 * Stillness delivers measured vanilla Regeneration I equivalent healing (1 HP / 50 ticks) via
 * explicit server pulses while stationary and NEVER removes foreign Regeneration effects on movement (MED-05).
 */
public final class MonkPerks implements ClassModule {

    static final String OPEN_HAND = "cls_monk_open_hand";
    static final String CENTRED_BREATH = "cls_monk_centred_breath";
    static final String DEFLECT = "cls_monk_deflect";
    static final String STILLNESS = "cls_monk_stillness";

    /** Vanilla Regeneration I heals 1 HP every 50 ticks. */
    private static final long STILLNESS_PULSE_TICKS = 50L;

    @Override
    public void outgoing(Hit hit) {
        if (!hit.melee || !Perks.on(hit.member, OPEN_HAND)) return;
        if (Combat.unarmed(hit.member)) hit.addFlat(Perks.v(OPEN_HAND, 0));
        else if (Combat.monkWeaponReady(hit.member)) hit.addFlat(Perks.v(OPEN_HAND, 1));
    }

    @Override
    public void fall(ServerPlayer member, LivingFallEvent event) {
        if (Perks.on(member, CENTRED_BREATH)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * (float) Math.max(0.0, 1.0 - Perks.pct(CENTRED_BREATH, 0)));
        }
    }

    @Override
    public boolean avoid(ServerPlayer member, LivingAttackEvent event) {
        return event.getSource().is(DamageTypeTags.IS_PROJECTILE) && Combat.monkTechniqueReady(member)
                && Perks.on(member, DEFLECT) && member.getRandom().nextDouble() < Perks.pct(DEFLECT, 0);
    }

    @Override
    public void tick(ServerPlayer member, long now) {
        CombatMemory memory = CombatMemory.of(member);
        if (!Perks.on(member, STILLNESS)) {
            memory.stillnessActive = false;
            return;
        }
        int delayTicks = Perks.ticks(STILLNESS, 0);
        if (now - memory.lastMoveTick >= delayTicks) {
            if (!memory.stillnessActive) {
                memory.stillnessActive = true;
                memory.stillnessNextPulseTick = now + STILLNESS_PULSE_TICKS;
            }
            // Do not stack with an already-active stronger or foreign Regeneration effect.
            MobEffectInstance existing = member.getEffect(MobEffects.REGENERATION);
            if (existing == null && now >= memory.stillnessNextPulseTick) {
                memory.stillnessNextPulseTick = now + STILLNESS_PULSE_TICKS;
                if (member.isAlive() && member.getHealth() < member.getMaxHealth()) {
                    member.heal(1.0f);
                }
            }
        } else if (memory.stillnessActive) {
            // Never strip any foreign or ambient Regeneration effect on movement (MED-05).
            memory.stillnessActive = false;
        }
    }
}
