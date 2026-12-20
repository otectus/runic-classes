package com.otectus.runicclasses.item.starter;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * One unique ArmorMaterial per starter outfit ({@code runicclasses:<set>}).
 * Vanilla HumanoidArmorLayer resolves {@code assets/runicclasses/textures/models/armor/<set>_layer_{1,2}.png}
 * directly from {@link #getName()} without touching client classes during registration.
 */
public final class StarterArmorMaterial implements ArmorMaterial {

    private final StarterSpec spec;
    private volatile Ingredient cachedRepair;

    public StarterArmorMaterial(StarterSpec spec) {
        this.spec = spec;
    }

    public StarterSpec spec() {
        return spec;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return spec.durabilityFor(type);
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return spec.defenseFor(type);
    }

    @Override
    public int getEnchantmentValue() {
        return StarterSpec.ENCHANTABILITY;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public Ingredient getRepairIngredient() {
        Ingredient existing = cachedRepair;
        if (existing != null && !existing.isEmpty()) return existing;
        Item item = ForgeRegistries.ITEMS.getValue(spec.armorRepair());
        if (item == null || item == Items.AIR) return Ingredient.EMPTY;
        Ingredient built = Ingredient.of(item);
        cachedRepair = built;
        return built;
    }

    @Override
    public String getName() {
        return spec.materialName();
    }

    @Override
    public float getToughness() {
        return StarterSpec.TOUGHNESS;
    }

    @Override
    public float getKnockbackResistance() {
        return StarterSpec.KNOCKBACK_RESISTANCE;
    }

    public ResourceLocation repairItemId() {
        return spec.armorRepair();
    }
}
