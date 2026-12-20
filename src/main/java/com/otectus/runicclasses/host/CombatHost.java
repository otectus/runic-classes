package com.otectus.runicclasses.host;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attribute;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Abstraction for Runic Skills' combat context, magic damage tagging, forced crit scaling,
 * and skill attributes. Provides safe native equivalents when Runic Skills is absent.
 */
public interface CombatHost {

    interface SecondaryScope extends AutoCloseable {
        boolean isSuppressed();

        @Override
        void close();
    }

    boolean allowsStandardOutgoingModifiers();

    boolean mayEmitSecondary();

    SecondaryScope pushSecondary(UUID owner);

    boolean isMagicDamage(DamageSource source);

    /** Returns the final damage modifier to set on a forced Rogue Lucky Strike critical hit. */
    float forcedCritModifier(ServerPlayer member, float currentModifier);

    /**
     * Resolves a Runic Skills attribute by logical key ({@code magic_resist}, {@code enchanting_power},
     * {@code xp_bonus}, {@code repair_efficiency}, {@code crafting_luck}), or {@code null} in native mode.
     */
    @Nullable
    Attribute resolveSkillAttribute(String key);
}
