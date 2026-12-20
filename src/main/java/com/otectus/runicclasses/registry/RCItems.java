package com.otectus.runicclasses.registry;

import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.item.ClassOrbItem;
import com.otectus.runicclasses.item.starter.StarterArmorItem;
import com.otectus.runicclasses.item.starter.StarterArmorMaterial;
import com.otectus.runicclasses.item.starter.StarterBowItem;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import com.otectus.runicclasses.item.starter.StarterMeleeItem;
import com.otectus.runicclasses.item.starter.StarterSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Unconditional item registrations for Runic Classes on both physical sides:
 * Class Orb (1) + bespoke class emblems (14) + unique starter weapons (14) + unique starter armor (56) = 85 items.
 * Only Class Orb is added to vanilla creative tabs; emblems and starter gear never enter creative tabs or loot.
 */
public final class RCItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ClassIds.MOD_ID);

    public static final RegistryObject<Item> CLASS_ORB = ITEMS.register("class_orb",
            () -> new ClassOrbItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final Map<String, RegistryObject<Item>> EMBLEMS;
    public static final Map<String, RegistryObject<Item>> WEAPONS;
    public static final Map<String, Map<ArmorItem.Type, RegistryObject<Item>>> ARMOR;
    public static final Map<String, StarterArmorMaterial> ARMOR_MATERIALS;
    public static final Map<ResourceLocation, RegistryObject<Item>> STARTER_GEAR;

    static {
        Set<String> seenPaths = new HashSet<>();
        seenPaths.add("class_orb");

        Map<String, RegistryObject<Item>> emblems = new LinkedHashMap<>();
        Map<String, RegistryObject<Item>> weapons = new LinkedHashMap<>();
        Map<String, Map<ArmorItem.Type, RegistryObject<Item>>> armor = new LinkedHashMap<>();
        Map<String, StarterArmorMaterial> materials = new LinkedHashMap<>();
        Map<ResourceLocation, RegistryObject<Item>> allGear = new LinkedHashMap<>();

        for (StarterSpec spec : StarterCatalog.ALL) {
            String emblemPath = spec.emblemPath();
            if (!seenPaths.add(emblemPath)) {
                throw new IllegalStateException("Duplicate item path: " + emblemPath);
            }
            RegistryObject<Item> emblemObj = ITEMS.register(emblemPath,
                    () -> new Item(new Item.Properties().stacksTo(1)));
            emblems.put(spec.slug(), emblemObj);

            String weaponPath = spec.weaponPath();
            if (!seenPaths.add(weaponPath)) {
                throw new IllegalStateException("Duplicate item path: " + weaponPath);
            }
            RegistryObject<Item> weaponObj = ITEMS.register(weaponPath,
                    () -> spec.bow() ? new StarterBowItem(spec) : new StarterMeleeItem(spec));
            weapons.put(spec.slug(), weaponObj);
            allGear.put(spec.weaponId(), weaponObj);

            StarterArmorMaterial material = new StarterArmorMaterial(spec);
            materials.put(spec.slug(), material);

            EnumMap<ArmorItem.Type, RegistryObject<Item>> pieces = new EnumMap<>(ArmorItem.Type.class);
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                String armorPath = spec.armorPath(type);
                if (!seenPaths.add(armorPath)) {
                    throw new IllegalStateException("Duplicate item path: " + armorPath);
                }
                RegistryObject<Item> armorObj = ITEMS.register(armorPath,
                        () -> new StarterArmorItem(spec, material, type));
                pieces.put(type, armorObj);
                allGear.put(spec.armorId(type), armorObj);
            }
            armor.put(spec.slug(), Collections.unmodifiableMap(pieces));
        }

        EMBLEMS = Collections.unmodifiableMap(emblems);
        WEAPONS = Collections.unmodifiableMap(weapons);
        ARMOR = Collections.unmodifiableMap(armor);
        ARMOR_MATERIALS = Collections.unmodifiableMap(materials);
        STARTER_GEAR = Collections.unmodifiableMap(allGear);
    }

    private RCItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(RCItems::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(CLASS_ORB);
        }
    }

    @Nullable
    public static RegistryObject<Item> emblem(@Nullable String slug) {
        return slug == null ? null : EMBLEMS.get(slug);
    }

    @Nullable
    public static RegistryObject<Item> weapon(@Nullable String slug) {
        return slug == null ? null : WEAPONS.get(slug);
    }

    @Nullable
    public static RegistryObject<Item> armor(@Nullable String slug, ArmorItem.Type type) {
        Map<ArmorItem.Type, RegistryObject<Item>> pieces = slug == null ? null : ARMOR.get(slug);
        return pieces == null ? null : pieces.get(type);
    }

    @Nullable
    public static StarterArmorMaterial armorMaterial(@Nullable String slug) {
        return slug == null ? null : ARMOR_MATERIALS.get(slug);
    }
}
