package com.otectus.runicclasses.item.starter;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Early-game starter melee tier: level 0, mining speed 1, attack damage bonus 0 (all damage comes
 * from explicit MAINHAND modifiers so there is no hidden second tier bonus), enchantability 5.
 * Repair ingredient is resolved lazily from the Forge item registry.
 */
public final class StarterTier implements Tier {

    private final int uses;
    private final ResourceLocation repairItemId;
    private volatile Ingredient cachedRepair;

    public StarterTier(int uses, ResourceLocation repairItemId) {
        this.uses = uses;
        this.repairItemId = repairItemId;
    }

    @Override
    public int getUses() {
        return uses;
    }

    @Override
    public float getSpeed() {
        return 1.0F;
    }

    @Override
    public float getAttackDamageBonus() {
        return 0.0F;
    }

    @Override
    public int getLevel() {
        return 0;
    }

    @Override
    public int getEnchantmentValue() {
        return StarterSpec.ENCHANTABILITY;
    }

    @Override
    public Ingredient getRepairIngredient() {
        Ingredient existing = cachedRepair;
        if (existing != null && !existing.isEmpty()) return existing;
        Item item = ForgeRegistries.ITEMS.getValue(repairItemId);
        if (item == null || item == Items.AIR) return Ingredient.EMPTY;
        Ingredient built = Ingredient.of(item);
        cachedRepair = built;
        return built;
    }

    public ResourceLocation repairItemId() {
        return repairItemId;
    }
}
