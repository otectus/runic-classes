package com.otectus.runicclasses.registry;

import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.loot.ClassEquipmentLootEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** The {@code runicclasses:class_equipment} loot pool entry type, registered before any data loads. */
public final class RCLootEntries {

    public static final DeferredRegister<LootPoolEntryType> ENTRY_TYPES =
            DeferredRegister.create(Registries.LOOT_POOL_ENTRY_TYPE, ClassIds.MOD_ID);

    public static final RegistryObject<LootPoolEntryType> CLASS_EQUIPMENT =
            ENTRY_TYPES.register("class_equipment", () -> new LootPoolEntryType(new ClassEquipmentLootEntry.Serializer()));

    private RCLootEntries() {}

    public static void register(IEventBus modBus) {
        ENTRY_TYPES.register(modBus);
    }
}
