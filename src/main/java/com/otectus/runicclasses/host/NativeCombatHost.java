package com.otectus.runicclasses.host;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Standalone Forge combat context with scoped try/finally secondary-damage recursion suppression.
 */
public final class NativeCombatHost implements CombatHost {

    private static final int MAX_DEPTH = 4;
    private static volatile TagKey<DamageType> runicskillsMagicTag;

    private static TagKey<DamageType> magicTag() {
        TagKey<DamageType> tag = runicskillsMagicTag;
        if (tag == null) {
            tag = TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("runicskills", "affected_by_magic_resistance"));
            runicskillsMagicTag = tag;
        }
        return tag;
    }

    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    @Override
    public boolean allowsStandardOutgoingModifiers() {
        return DEPTH.get() == 0;
    }

    @Override
    public boolean mayEmitSecondary() {
        return DEPTH.get() == 0;
    }

    @Override
    public SecondaryScope pushSecondary(UUID owner) {
        int current = DEPTH.get();
        if (current >= MAX_DEPTH) {
            return new Scope(false, true);
        }
        DEPTH.set(current + 1);
        return new Scope(true, false);
    }

    @Override
    public boolean isMagicDamage(DamageSource source) {
        return source.is(magicTag())
                || source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypeTags.WITCH_RESISTANT_TO);
    }

    @Override
    public float forcedCritModifier(ServerPlayer member, float currentModifier) {
        return Math.max(1.5f, currentModifier);
    }

    @Override
    @Nullable
    public Attribute resolveSkillAttribute(String key) {
        return null;
    }

    private static final class Scope implements SecondaryScope {
        private final boolean pushed;
        private final boolean suppressed;
        private boolean closed;

        Scope(boolean pushed, boolean suppressed) {
            this.pushed = pushed;
            this.suppressed = suppressed;
        }

        @Override
        public boolean isSuppressed() {
            return suppressed;
        }

        @Override
        public void close() {
            if (!closed && pushed) {
                closed = true;
                DEPTH.set(Math.max(0, DEPTH.get() - 1));
            }
        }
    }
}
