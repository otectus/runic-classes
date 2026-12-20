package com.otectus.runicclasses.equipment;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Structural preflight validation of a class's supply/provision loot table and optional Treasure Bags
 * route (§4 One equipment route). Never double-rolls a side-effecting loot table.
 *
 * <p>Rejects conflicting tables that contain duplicate {@code runicclasses:class_equipment} entries or
 * directly inject native starter gear items (preventing bag-based starter equipment duplication).
 */
public record SupplyPlan(
        ResourceLocation classId,
        @Nullable ResourceLocation lootTable,
        @Nullable ResourceLocation bagType,
        String tableSource,
        boolean valid,
        boolean duplicateEquipmentEntry,
        boolean directStarterGearConflict,
        @Nullable String problem
) {

    public static SupplyPlan validate(MinecraftServer server, ClassDefinition def) {
        ClassDefinition.StarterBag bag = def.starterBag();
        if (bag == null) {
            return new SupplyPlan(def.id(), null, null, "none", false, false, false,
                    def.id() + " names no starter_bag");
        }
        LoadoutValidator.RouteInfo info = LoadoutValidator.route(server, def);
        if (!info.accepted()) {
            return new SupplyPlan(def.id(), bag.lootTable(), bag.bagType(), info.tableSource(), false, false, false,
                    "loot table " + bag.lootTable() + " was not accepted by Minecraft (missing or invalid)");
        }
        JsonObject tableJson = info.table();
        if (tableJson != null) {
            int eqEntries = countClassEquipmentEntries(tableJson);
            if (eqEntries > 1) {
                return new SupplyPlan(def.id(), bag.lootTable(), bag.bagType(), info.tableSource(), false, true, false,
                        "loot table " + bag.lootTable() + " from " + info.tableSource()
                                + " contains " + eqEntries + " runicclasses:class_equipment entries (max 1)");
            }
            List<String> directGear = findDirectStarterGearItems(tableJson);
            if (!directGear.isEmpty()) {
                return new SupplyPlan(def.id(), bag.lootTable(), bag.bagType(), info.tableSource(), false, false, true,
                        "loot table " + bag.lootTable() + " from " + info.tableSource()
                                + " directly injects native starter gear " + directGear
                                + "; essentials must be delivered directly, not via supply tables");
            }
        }
        return new SupplyPlan(def.id(), bag.lootTable(), bag.bagType(), info.tableSource(), true, false, false, null);
    }

    public static int countClassEquipmentEntries(JsonElement element) {
        int count = 0;
        if (element.isJsonObject()) {
            JsonObject o = element.getAsJsonObject();
            if (o.has("type") && o.get("type").isJsonPrimitive()
                    && "runicclasses:class_equipment".equals(o.get("type").getAsString())) {
                count++;
            }
            for (var e : o.entrySet()) count += countClassEquipmentEntries(e.getValue());
        } else if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) count += countClassEquipmentEntries(e);
        }
        return count;
    }

    public static List<String> findDirectStarterGearItems(JsonElement element) {
        List<String> found = new ArrayList<>();
        scanStarterItems(element, found);
        return found;
    }

    private static void scanStarterItems(JsonElement element, List<String> found) {
        if (element.isJsonObject()) {
            JsonObject o = element.getAsJsonObject();
            if (o.has("type") && o.get("type").isJsonPrimitive()
                    && "minecraft:item".equals(o.get("type").getAsString())
                    && o.has("name") && o.get("name").isJsonPrimitive()) {
                ResourceLocation id = ResourceLocation.tryParse(o.get("name").getAsString());
                if (StarterCatalog.isStarterGear(id) || StarterCatalog.isEmblem(id)) {
                    found.add(id.toString());
                }
            }
            for (var e : o.entrySet()) scanStarterItems(e.getValue(), found);
        } else if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) scanStarterItems(e, found);
        }
    }
}
