package com.otectus.runicclasses.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.otectus.runicclasses.equipment.EquipmentNotices;
import com.otectus.runicclasses.equipment.LoadoutDefinition;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.LoadoutResolver;
import com.otectus.runicclasses.equipment.ResolvedLoadout;
import com.otectus.runicclasses.registry.RCLootEntries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootContextUser;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Set;
import java.util.function.Consumer;

/**
 * {@code runicclasses:class_equipment}: emits the equipment of one named class kit into the loot
 * being rolled. The class is fixed in the entry, so a Fighter bag stays a Fighter bag whoever opens
 * it; eligibility is the opener's, read from {@code this_entity} when that is a server player.
 *
 * <p>Both bag routes reach this entry through the same gift table: the direct grant rolls it in
 * {@code StarterBagService}, a Treasure Bags bag rolls it when opened. The entry only emits stacks
 * (fresh copies) to the loot consumer: no inventory change, no table rolled from inside it. Selection
 * is deterministic and ignores luck and the random source.
 */
public final class ClassEquipmentLootEntry extends LootPoolSingletonContainer {

    private static final Set<LootContextParam<?>> PARAMS = Set.of(LootContextParams.THIS_ENTITY);

    private final ResourceLocation classId;

    ClassEquipmentLootEntry(ResourceLocation classId, int weight, int quality, LootItemCondition[] conditions, LootItemFunction[] functions) {
        super(weight, quality, conditions, functions);
        this.classId = classId;
    }

    public ResourceLocation classId() {
        return classId;
    }

    @Override
    public LootPoolEntryType getType() {
        return RCLootEntries.CLASS_EQUIPMENT.get();
    }

    @Override
    public void validate(ValidationContext context) {
        super.validate(context);
        context.validateUser(new LootContextUser() {
            @Override
            public Set<LootContextParam<?>> getReferencedContextParams() {
                return PARAMS;
            }
        });
    }

    @Override
    protected void createItemStack(Consumer<ItemStack> output, LootContext context) {
        if (!com.otectus.runicclasses.config.RCServerConfig.get(
                com.otectus.runicclasses.config.RCServerConfig.STARTER_BAG_ENABLED, true)) {
            return;
        }
        Entity entity = context.getParamOrNull(LootContextParams.THIS_ENTITY);
        if (!(entity instanceof ServerPlayer player)) {
            EquipmentNotices.noPlayer(classId, entity == null ? "without this_entity" : "for a non-player entity");
            return;
        }
        LoadoutManager.Snapshot snapshot = LoadoutManager.snapshot();
        LoadoutDefinition def = snapshot.get(classId);
        if (def == null) {
            EquipmentNotices.noPlayer(classId, "with no starter loadout loaded for it");
            return;
        }
        // One equipment route (§4): bags and supply rolls emit ONLY eligible optional extras (tools, focuses,
        // potions, instruments, optional legacy shield). Essential 5-piece sets + Ranger arrows are delivered
        // exclusively via the direct server-authoritative StarterGrantService path in both NATIVE and LEGACY modes.
        LoadoutDefinition extras = com.otectus.runicclasses.equipment.StarterPolicy.extrasOnly(def);
        if (extras.allSlots().isEmpty()) return;
        ResolvedLoadout resolved = LoadoutResolver.resolve(extras, player, LoadoutResolver.Settings.fromConfig(), snapshot.revision());
        for (ItemStack stack : resolved.stacks()) output.accept(stack);
        EquipmentNotices.unresolved(player, resolved);
    }

    public static Builder<?> entry(ResourceLocation classId) {
        return simpleBuilder((weight, quality, conditions, functions) -> new ClassEquipmentLootEntry(classId, weight, quality, conditions, functions));
    }

    public static final class Serializer extends LootPoolSingletonContainer.Serializer<ClassEquipmentLootEntry> {

        @Override
        public void serializeCustom(JsonObject json, ClassEquipmentLootEntry entry, JsonSerializationContext context) {
            super.serializeCustom(json, entry, context);
            json.addProperty("class", entry.classId.toString());
        }

        @Override
        protected ClassEquipmentLootEntry deserialize(JsonObject json, JsonDeserializationContext context, int weight, int quality,
                                                      LootItemCondition[] conditions, LootItemFunction[] functions) {
            String raw = GsonHelper.getAsString(json, "class");
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id == null || !raw.contains(":")) throw new JsonParseException("class_equipment: class must be a full class id, got " + raw);
            return new ClassEquipmentLootEntry(id, weight, quality, conditions, functions);
        }
    }
}
