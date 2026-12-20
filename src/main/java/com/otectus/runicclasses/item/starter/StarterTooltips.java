package com.otectus.runicclasses.item.starter;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Standardized localized tooltip composer for all 70 unique starter weapons and armor pieces (§4).
 * Line 1: shared class lore. Line 2: piece/role detail. Line 3: starter gear badge.
 */
public final class StarterTooltips {

    private StarterTooltips() {}

    public static void append(String classSlug, String itemPath, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.runicclasses." + classSlug + ".lore")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.runicclasses." + itemPath + ".detail")
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.runicclasses.starter.no_salvage")
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
