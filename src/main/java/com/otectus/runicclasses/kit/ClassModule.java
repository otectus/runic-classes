package com.otectus.runicclasses.kit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import javax.annotation.Nullable;

/**
 * One class's Perks or Powers. Host-independent: never imports Runic Skills or Origins.
 */
public interface ClassModule {

    default void outgoing(Hit hit) {}

    default void petOutgoing(Hit hit) {}

    default void incoming(Hit hit) {}

    default void outgoingFinal(FinalHit hit) {}

    /**
     * Negation pass on {@code LivingDamageEvent}, evaluated BEFORE damage-threshold reactions,
     * aggressor recording, healing, or attacker credit (HIGH-04).
     */
    default void incomingNegate(FinalHit hit) {}

    default void incomingFinal(FinalHit hit) {}

    default boolean avoid(ServerPlayer member, LivingAttackEvent event) { return false; }

    default void kill(ServerPlayer member, LivingEntity victim, DamageSource source) {}

    default boolean survive(ServerPlayer member, LivingDeathEvent event) { return false; }

    default boolean allySurvive(ServerPlayer member, Player dying, LivingDeathEvent event) { return false; }

    default void allyDamaged(ServerPlayer member, LivingEntity ally, FinalHit hit) {}

    default void allyHit(ServerPlayer member, LivingEntity ally, Hit hit) {}

    default void tick(ServerPlayer member, long now) {}

    default void blocked(ServerPlayer member, ShieldBlockEvent event) {}

    default void crit(ServerPlayer member, CriticalHitEvent event) {}

    default void looting(ServerPlayer member, LivingEntity victim, LootingLevelEvent event) {}

    default boolean effectApplicable(ServerPlayer member, MobEffectInstance effect) { return true; }

    default void selfEffectAdded(ServerPlayer member, MobEffectEvent.Added event) {}

    default void effectInflicted(ServerPlayer member, LivingEntity target, MobEffectEvent.Added event) {}

    default void allyEffectAdded(ServerPlayer member, LivingEntity ally, MobEffectEvent.Added event) {}

    default void heal(ServerPlayer member, LivingHealEvent event) {}

    default void crafted(ServerPlayer member, ItemStack crafted) {}

    default void usedItem(ServerPlayer member, ItemStack used) {}

    default void fall(ServerPlayer member, LivingFallEvent event) {}

    default void breakSpeed(ServerPlayer member, PlayerEvent.BreakSpeed event) {}

    default void interact(ServerPlayer member, PlayerInteractEvent.EntityInteract event) {}

    default void projectileSpawned(ServerPlayer member, Projectile projectile) {}

    default void projectileImpact(ServerPlayer member, ProjectileImpactEvent event) {}

    default void containerOpened(ServerPlayer member, AbstractContainerMenu menu) {}

    default void containerClosed(ServerPlayer member, AbstractContainerMenu menu) {}

    default void spellCast(ServerPlayer member, SpellCast cast) {}

    default int spellLevelBonus(ServerPlayer member) { return 0; }

    default void spellHealed(ServerPlayer member, LivingEntity target, float amount) {}

    /** Fractional XP discount on raising {@code skillName} (lowercase Aptitude name, or null for any). */
    default double levelUpDiscount(Player member, @Nullable String skillName) { return 0.0; }
}
