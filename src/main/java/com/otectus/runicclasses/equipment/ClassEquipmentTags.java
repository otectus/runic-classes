package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.data.ClassIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * The item tags that let class mechanics recognise deliberate equipment. Each holds explicit optional
 * entries generated from the equipment catalog; packs extend them. Read at use time, so a tag reload
 * takes effect without a cache.
 */
public final class ClassEquipmentTags {

    /** Weapons a Monk's techniques accept in place of an empty hand (the tonfa). */
    public static final TagKey<Item> MONK_WEAPONS = tag("monk_weapons");
    /** Hammers that count for Spring Trap alongside real digging tools. */
    public static final TagKey<Item> ARTIFICER_TOOLS = tag("artificer_tools");
    /** Weapons that Weapon Drill accepts beyond vanilla swords and axes. */
    public static final TagKey<Item> DRILL_WEAPONS = tag("drill_weapons");

    private ClassEquipmentTags() {}

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(ClassIds.MOD_ID, path));
    }
}
