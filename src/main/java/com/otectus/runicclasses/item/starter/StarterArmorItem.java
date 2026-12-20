package com.otectus.runicclasses.item.starter;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Unique starter armor piece backed by its class-specific {@link StarterArmorMaterial}.
 * Uses vanilla humanoid armor geometry with unique 64x32 layer textures and localized tooltips.
 */
public class StarterArmorItem extends ArmorItem {

    private final StarterSpec spec;
    private final String itemPath;

    public StarterArmorItem(StarterSpec spec, StarterArmorMaterial material, Type type) {
        super(material, type, new Properties().stacksTo(1).rarity(Rarity.COMMON));
        this.spec = spec;
        this.itemPath = spec.armorPath(type);
    }

    public StarterSpec spec() {
        return spec;
    }

    public String itemPath() {
        return itemPath;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        StarterTooltips.append(spec.slug(), itemPath, tooltip);
    }
}
