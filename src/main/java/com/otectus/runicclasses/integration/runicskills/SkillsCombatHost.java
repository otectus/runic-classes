package com.otectus.runicclasses.integration.runicskills;

import com.otectus.runicclasses.host.CombatHost;
import com.otectus.runicskills.common.combat.DamageContext;
import com.otectus.runicskills.handler.HandlerCommonConfig;
import com.otectus.runicskills.integration.ApothicAttributesIntegration;
import com.otectus.runicskills.registry.RegistryAttributes;
import com.otectus.runicskills.registry.RegistryTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Runic Skills combat host adapter. Loaded reflectively only when {@code runicskills} is installed.
 */
public final class SkillsCombatHost implements CombatHost {

    @Override
    public boolean allowsStandardOutgoingModifiers() {
        return DamageContext.allowsStandardOutgoingModifiers();
    }

    @Override
    public boolean mayEmitSecondary() {
        return DamageContext.mayEmitSecondary();
    }

    @Override
    public SecondaryScope pushSecondary(UUID owner) {
        DamageContext.Scope delegate = DamageContext.push(owner, DamageContext.Origin.OTHER_RUNIC_SECONDARY);
        return new SecondaryScope() {
            @Override
            public boolean isSuppressed() {
                return delegate.isSuppressed();
            }

            @Override
            public void close() {
                delegate.close();
            }
        };
    }

    @Override
    public boolean isMagicDamage(DamageSource source) {
        return source.is(RegistryTags.DamageTypes.AFFECTED_BY_MAGIC_RESISTANCE)
                || source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC);
    }

    @Override
    public float forcedCritModifier(ServerPlayer member, float currentModifier) {
        float modifier = Math.max(1.5f, currentModifier);
        boolean apothic = ApothicAttributesIntegration.isModLoaded()
                && HandlerCommonConfig.HANDLER.instance().apothicDelegateCritDamage;
        if (!apothic) {
            modifier += (float) member.getAttributeValue(RegistryAttributes.CRITICAL_DAMAGE.get());
        }
        return modifier;
    }

    @Override
    @Nullable
    public Attribute resolveSkillAttribute(String key) {
        return switch (key) {
            case "magic_resist" -> RegistryAttributes.MAGIC_RESIST.get();
            case "enchanting_power" -> RegistryAttributes.ENCHANTING_POWER.get();
            case "xp_bonus" -> RegistryAttributes.XP_BONUS.get();
            case "repair_efficiency" -> RegistryAttributes.REPAIR_EFFICIENCY.get();
            case "crafting_luck" -> RegistryAttributes.CRAFTING_LUCK.get();
            default -> null;
        };
    }
}
