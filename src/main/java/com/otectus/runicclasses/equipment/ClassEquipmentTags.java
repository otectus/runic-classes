package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.data.ClassIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * The item tags that let class mechanics recognise deliberate equipment and starter gear.
 * Read at use time so tag reloads take effect immediately without caching.
 */
public final class ClassEquipmentTags {

    /** Weapons a Monk's techniques accept in place of an empty hand. */
    public static final TagKey<Item> MONK_WEAPONS = tag("monk_weapons");
    /** Hammers that count for Spring Trap alongside real digging tools. */
    public static final TagKey<Item> ARTIFICER_TOOLS = tag("artificer_tools");
    /** Weapons that Weapon Drill accepts beyond vanilla swords and axes. */
    public static final TagKey<Item> DRILL_WEAPONS = tag("drill_weapons");

    /** All 14 unique native starter weapons. */
    public static final TagKey<Item> STARTER_WEAPONS = tag("starter_weapons");
    /** All 56 unique native starter armor pieces. */
    public static final TagKey<Item> STARTER_ARMOR = tag("starter_armor");
    /** All 70 unique native starter gear items (weapons + armor). */
    public static final TagKey<Item> STARTER_GEAR = tag("starter_gear");

    private ClassEquipmentTags() {}

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(ClassIds.MOD_ID, path));
    }
}
