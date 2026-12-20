package com.otectus.runicclasses.item.starter;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ranger starter bow ({@code runicclasses:hazel_bow}). Uses the standard Forge BowItem lifecycle,
 * scaling arrow baseDamage by 0.80 in {@link #customArrow(AbstractArrow)} while preserving the
 * concrete arrow entity and critical state, with enchantability 5 and vanilla string repair.
 */
public class StarterBowItem extends BowItem {

    private final StarterSpec spec;
    private volatile Ingredient cachedRepair;

    public StarterBowItem(StarterSpec spec) {
        super(new Properties().stacksTo(1).rarity(Rarity.COMMON).durability(spec.weaponUses()));
        this.spec = spec;
    }

    public StarterSpec spec() {
        return spec;
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow) {
        arrow.setBaseDamage(arrow.getBaseDamage() * StarterSpec.BOW_ARROW_DAMAGE_SCALE);
        return arrow;
    }

    @Override
    public int getEnchantmentValue() {
        return StarterSpec.ENCHANTABILITY;
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        Ingredient ingredient = repairIngredient();
        return !ingredient.isEmpty() && ingredient.test(repair);
    }

    private Ingredient repairIngredient() {
        Ingredient existing = cachedRepair;
        if (existing != null && !existing.isEmpty()) return existing;
        Item item = ForgeRegistries.ITEMS.getValue(spec.weaponRepair());
        if (item == null || item == Items.AIR) return Ingredient.EMPTY;
        Ingredient built = Ingredient.of(item);
        cachedRepair = built;
        return built;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        StarterTooltips.append(spec.slug(), spec.weaponPath(), tooltip);
    }
}
