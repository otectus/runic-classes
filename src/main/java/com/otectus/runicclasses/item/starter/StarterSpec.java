package com.otectus.runicclasses.item.starter;

import com.otectus.runicclasses.data.ClassIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;

import java.util.List;

/**
 * Immutable starter equipment and emblem specification for one class choice (or Classless).
 * Populated in {@link StarterCatalog} from {@code tools/starter_catalog.py}.
 */
public record StarterSpec(
        String slug,
        String emblemPath,
        String weaponPath,
        boolean bow,
        double damage,
        double speed,
        int weaponUses,
        ResourceLocation weaponRepair,
        String bcParent,
        boolean twoHanded,
        String armorSetId,
        String helmetPath,
        String chestplatePath,
        String leggingsPath,
        String bootsPath,
        int headDefense,
        int chestDefense,
        int legsDefense,
        int feetDefense,
        int headDurability,
        int chestDurability,
        int legsDurability,
        int feetDurability,
        ResourceLocation armorRepair
) {

    public static final int ENCHANTABILITY = 5;
    public static final float TOUGHNESS = 0.0F;
    public static final float KNOCKBACK_RESISTANCE = 0.0F;
    public static final double BOW_ARROW_DAMAGE_SCALE = 0.80D;
    public static final int RANGER_ARROW_COUNT = 16;

    public ResourceLocation classId() {
        return new ResourceLocation(ClassIds.MOD_ID, slug);
    }

    public ResourceLocation emblemId() {
        return new ResourceLocation(ClassIds.MOD_ID, emblemPath);
    }

    public ResourceLocation weaponId() {
        return new ResourceLocation(ClassIds.MOD_ID, weaponPath);
    }

    public ResourceLocation helmetId() {
        return new ResourceLocation(ClassIds.MOD_ID, helmetPath);
    }

    public ResourceLocation chestplateId() {
        return new ResourceLocation(ClassIds.MOD_ID, chestplatePath);
    }

    public ResourceLocation leggingsId() {
        return new ResourceLocation(ClassIds.MOD_ID, leggingsPath);
    }

    public ResourceLocation bootsId() {
        return new ResourceLocation(ClassIds.MOD_ID, bootsPath);
    }

    public String armorPath(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmetPath;
            case CHESTPLATE -> chestplatePath;
            case LEGGINGS -> leggingsPath;
            case BOOTS -> bootsPath;
        };
    }

    public ResourceLocation armorId(ArmorItem.Type type) {
        return new ResourceLocation(ClassIds.MOD_ID, armorPath(type));
    }

    public ResourceLocation armorId(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> helmetId();
            case CHEST -> chestplateId();
            case LEGS -> leggingsId();
            case FEET -> bootsId();
            default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
        };
    }

    public int defenseFor(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> headDefense;
            case CHESTPLATE -> chestDefense;
            case LEGGINGS -> legsDefense;
            case BOOTS -> feetDefense;
        };
    }

    public int durabilityFor(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> headDurability;
            case CHESTPLATE -> chestDurability;
            case LEGGINGS -> legsDurability;
            case BOOTS -> feetDurability;
        };
    }

    public int totalDefense() {
        return headDefense + chestDefense + legsDefense + feetDefense;
    }

    public double deltaDamage() {
        return damage - 1.0D;
    }

    public double deltaSpeed() {
        return speed - 4.0D;
    }

    public String materialName() {
        return ClassIds.MOD_ID + ":" + armorSetId;
    }

    public List<ResourceLocation> armorIds() {
        return List.of(helmetId(), chestplateId(), leggingsId(), bootsId());
    }

    public List<ResourceLocation> allGearIds() {
        return List.of(weaponId(), helmetId(), chestplateId(), leggingsId(), bootsId());
    }
}
