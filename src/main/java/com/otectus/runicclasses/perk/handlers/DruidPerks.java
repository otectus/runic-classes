package com.otectus.runicclasses.perk.handlers;

import com.otectus.runicclasses.kit.ClassModule;
import com.otectus.runicclasses.kit.Combat;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.Deferred;
import com.otectus.runicclasses.kit.Hit;
import com.otectus.runicclasses.kit.PerkAttributes;
import com.otectus.runicclasses.kit.Perks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Druid (Magic / Endurance) — the Green Covenant.
 * Uses epoch-guarded deferred thorns (HIGH-06) and a chunk-safe, 81-position-per-tick budgeted
 * Lord of the Grove scan (MED-03).
 */
public final class DruidPerks implements ClassModule {

    static final String HERB_CRAFT = "cls_druid_herb_craft";
    static final String THORNS = "cls_druid_thorns";
    static final String ROOTED = "cls_druid_rooted";
    static final String RAIN_BLESSED = "cls_druid_rain_blessed";
    static final String LORD_OF_THE_GROVE = "cls_druid_lord_of_the_grove";

    public static final TagKey<Item> HERB_FOODS = TagKey.create(Registries.ITEM, new ResourceLocation("runicclasses", "herb_foods"));
    public static final TagKey<Block> GROVE_CROPS = TagKey.create(Registries.BLOCK, new ResourceLocation("runicclasses", "grove_crops"));

    private static final long ROOTED_SETTLE_TICKS = 80L;
    private static final int GROVE_BUDGET_PER_TICK = 81;
    private static final int GROVE_MAX_RADIUS = 4;

    @Override
    public void usedItem(ServerPlayer member, ItemStack used) {
        if (used.isEdible() && used.is(HERB_FOODS) && Perks.on(member, HERB_CRAFT)) {
            member.getFoodData().eat((int) Perks.v(HERB_CRAFT, 0), 0.0f);
        }
    }

    @Override
    public void incoming(Hit hit) {
        LivingEntity attacker = hit.attacker;
        if (attacker == null || !hit.melee || attacker == hit.member) return;
        ServerPlayer p = hit.member;
        if (Perks.on(p, THORNS) && p.getRandom().nextDouble() < Perks.pct(THORNS, 0)) {
            float damage = (float) Perks.v(THORNS, 1);
            Deferred.forTarget(p, attacker, (owner, liveTarget) ->
                    Combat.secondaryHurt(owner, liveTarget, owner.damageSources().thorns(owner), damage));
        }
    }

    @Override
    public void tick(ServerPlayer member, long now) {
        CombatMemory memory = CombatMemory.of(member);
        if (Perks.on(member, ROOTED) && now - memory.lastMoveTick >= ROOTED_SETTLE_TICKS && PerkAttributes.onNaturalGround(member)) {
            if (!memory.isOpen("rooted", now)) {
                int interval = Math.max(80, Perks.ticks(ROOTED, 1));
                memory.open("rooted", now + interval);
                member.heal((float) Perks.v(ROOTED, 0));
            }
        }
        if (Perks.on(member, RAIN_BLESSED) && member.isInWaterRainOrBubble()) {
            // Preserve stronger or longer Regeneration effects without downgrading them (MED-05).
            MobEffectInstance current = member.getEffect(MobEffects.REGENERATION);
            if (current == null || (current.getAmplifier() == 0 && current.getDuration() <= 40)) {
                member.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, true, false, true));
            }
        }
        if (Perks.on(member, LORD_OF_THE_GROVE) && !memory.groveScanActive && !memory.isOpen("grove", now)
                && member.level() instanceof ServerLevel) {
            int interval = Math.max(200, Perks.ticks(LORD_OF_THE_GROVE, 0));
            int radius = Math.max(0, Math.min(GROVE_MAX_RADIUS, (int) Math.round(Perks.v(LORD_OF_THE_GROVE, 1))));
            memory.open("grove", now + interval);
            BlockPos centre = member.blockPosition();
            memory.groveCenterX = centre.getX();
            memory.groveCenterY = centre.getY();
            memory.groveCenterZ = centre.getZ();
            memory.groveRadius = radius;
            memory.groveDimension = member.level().dimension();
            memory.groveScanIndex = 0;
            memory.groveScanActive = true;
            advanceGroveScan(member, memory);
        }
    }

    /** Advances Lord of the Grove by at most 81 positions per tick (5 ticks for radius 4), skipping unloaded chunks (MED-03). */
    public static void advanceGroveScan(ServerPlayer member, CombatMemory memory) {
        if (!memory.groveScanActive) return;
        if (!(member.level() instanceof ServerLevel level) || !level.dimension().equals(memory.groveDimension)
                || !Perks.on(member, LORD_OF_THE_GROVE)) {
            memory.groveScanActive = false;
            return;
        }
        int r = memory.groveRadius;
        int spanXZ = 2 * r + 1;
        int spanY = 5; // -2..+2
        int total = spanXZ * spanXZ * spanY;
        int end = Math.min(total, memory.groveScanIndex + GROVE_BUDGET_PER_TICK);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int idx = memory.groveScanIndex; idx < end; idx++) {
            int dy = (idx / (spanXZ * spanXZ)) - 2;
            int rem = idx % (spanXZ * spanXZ);
            int dx = (rem / spanXZ) - r;
            int dz = (rem % spanXZ) - r;
            cursor.set(memory.groveCenterX + dx, memory.groveCenterY + dy, memory.groveCenterZ + dz);
            if (!level.isLoaded(cursor)) continue;
            BlockState state = level.getBlockState(cursor);
            if (state.is(GROVE_CROPS) && state.isRandomlyTicking()) {
                state.randomTick(level, cursor.immutable(), level.getRandom());
            }
        }
        memory.groveScanIndex = end;
        if (end >= total) {
            memory.groveScanActive = false;
        }
    }
}
