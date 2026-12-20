package com.otectus.runicclasses.item.starter;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ToolAction;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Dedicated starter melee weapon. Uses explicit MAINHAND attack damage/speed modifiers relative to
 * a vanilla calibration player (attack 1.0, speed 4.0) with vanilla base UUIDs, 1 durability per hit,
 * enchantability 5, no harvest/strip/till tool actions, and standard vanilla anvil repair.
 */
public class StarterMeleeItem extends TieredItem {

    private final StarterSpec spec;
    private final Multimap<Attribute, AttributeModifier> mainhandModifiers;

    public StarterMeleeItem(StarterSpec spec) {
        super(new StarterTier(spec.weaponUses(), spec.weaponRepair()),
                new Properties().stacksTo(1).rarity(Rarity.COMMON));
        this.spec = spec;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", spec.deltaDamage(), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(
                BASE_ATTACK_SPEED_UUID, "Weapon modifier", spec.deltaSpeed(), AttributeModifier.Operation.ADDITION));
        this.mainhandModifiers = builder.build();
    }

    public StarterSpec spec() {
        return spec;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? mainhandModifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        StarterTooltips.append(spec.slug(), spec.weaponPath(), tooltip);
    }
}
