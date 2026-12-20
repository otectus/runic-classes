package com.otectus.runicclasses.equipment;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootDataId;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Runtime diagnostics for the starter equipment, kept apart from parsing: a malformed file is a data
 * error, while an absent optional namespace is normal and an item missing from an installed mod is a
 * warning. Also checks the delivery route of every class bag: that the winning loot table still reaches
 * its {@code runicclasses:class_equipment} entry, that Minecraft accepted it, and that the Treasure
 * Bags bag type points at it. Nothing here rewrites a datapack.
 */
public final class LoadoutValidator {

    /**
     * @param malformed   schema problems from the last loadout reload (and whether it was rejected)
     * @param unavailable candidates that cannot resolve on this server, by reason
     * @param absent      candidates skipped only because an optional mod is not installed
     * @param route       bag tables and bag types that do not reach their equipment
     */
    public record Report(List<String> malformed, List<String> unavailable, List<String> absent, List<String> route,
                         int loadouts, int revision) {

        public boolean clean() {
            return malformed.isEmpty() && unavailable.isEmpty() && route.isEmpty();
        }
    }

    private LoadoutValidator() {}

    public static Report validate(MinecraftServer server) {
        LoadoutManager.Snapshot snapshot = LoadoutManager.snapshot();
        List<String> malformed = new ArrayList<>(snapshot.problems());
        if (snapshot.lastReloadRejected()) malformed.add("ERROR the last reload was rejected; revision " + snapshot.revision() + " is live");
        List<String> unavailable = new ArrayList<>();
        List<String> absent = new ArrayList<>();
        for (LoadoutDefinition def : snapshot.byClass().values()) {
            for (LoadoutDefinition.Slot slot : def.allSlots()) {
                for (LoadoutDefinition.Candidate c : slot.candidates()) {
                    if (c.item() == null) continue;
                    String where = def.classId().getPath() + "/" + slot.id() + " " + c.item();
                    String missing = LoadoutResolver.availability(c.item());
                    if (missing != null) {
                        if (ModList.get().isLoaded(c.item().getNamespace())) unavailable.add(where + ": " + missing);
                        else absent.add(where + ": " + missing);
                        continue;
                    }
                    ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(c.item()));
                    String magicProblem = StarterMagicItems.initialize(stack, c);
                    if (magicProblem != null) {
                        unavailable.add(where + ": " + magicProblem);
                        continue;
                    }
                    String misfit = LoadoutResolver.fit(def, slot, stack);
                    if (misfit != null) unavailable.add(where + ": does not fit the " + slot.role().key() + " slot: " + misfit);
                }
            }
        }
        List<String> route = new ArrayList<>();
        for (ClassDefinition def : ClassDataManager.server().byId().values()) {
            String problem = routeProblem(server, def);
            if (problem != null) route.add(problem);
        }
        return new Report(List.copyOf(malformed), List.copyOf(unavailable), List.copyOf(absent), List.copyOf(route),
                snapshot.byClass().size(), snapshot.revision());
    }

    /** Why a class's bag no longer reaches its equipment, or {@code null}. */
    @Nullable
    public static String routeProblem(MinecraftServer server, ClassDefinition def) {
        ClassDefinition.StarterBag bag = def.starterBag();
        if (bag == null) return null;
        RouteInfo info = route(server, def);
        if (!info.accepted()) return def.id() + ": loot table " + bag.lootTable() + " was not accepted by Minecraft (missing or invalid)";
        if (!info.reachesEquipment()) {
            return def.id() + ": loot table " + bag.lootTable() + " from " + info.tableSource()
                    + " has no runicclasses:class_equipment entry for " + def.id() + "; its bag gives no class equipment";
        }
        if (info.bagTypeTable() != null && !info.bagTypeTable().equals(bag.lootTable().toString())) {
            return def.id() + ": Treasure Bags type " + bag.bagType() + " from " + info.bagTypeSource() + " opens "
                    + info.bagTypeTable() + ", not " + bag.lootTable();
        }
        if (info.table() != null) {
            int eqCount = SupplyPlan.countClassEquipmentEntries(info.table());
            if (eqCount > 1) {
                return def.id() + ": loot table " + bag.lootTable() + " from " + info.tableSource()
                        + " contains " + eqCount + " runicclasses:class_equipment entries (max 1)";
            }
            List<String> directGear = SupplyPlan.findDirectStarterGearItems(info.table());
            if (!directGear.isEmpty()) {
                return def.id() + ": loot table " + bag.lootTable() + " from " + info.tableSource()
                        + " directly injects native starter gear " + directGear;
            }
        }
        return null;
    }

    /**
     * @param tableSource   the pack whose loot table JSON won
     * @param bagTypeTable  the {@code lootTable} of the winning Treasure Bags type file, if there is one
     */
    public record RouteInfo(boolean accepted, boolean reachesEquipment, String tableSource, @Nullable JsonObject table,
                            @Nullable String bagTypeTable, String bagTypeSource) {}

    public static RouteInfo route(MinecraftServer server, ClassDefinition def) {
        ClassDefinition.StarterBag bag = def.starterBag();
        boolean accepted = server.getLootData().getElement(new LootDataId<>(LootDataType.TABLE, bag.lootTable())) != null;
        ResourceLocation tableFile = new ResourceLocation(bag.lootTable().getNamespace(), "loot_tables/" + bag.lootTable().getPath() + ".json");
        Optional<Resource> table = server.getResourceManager().getResource(tableFile);
        JsonObject json = table.map(LoadoutValidator::read).filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject).orElse(null);
        boolean reaches = json != null && mentionsEntry(json, def.id().toString());
        String bagTypeTable = null;
        String bagTypeSource = "-";
        if (bag.bagType() != null) {
            ResourceLocation typeFile = new ResourceLocation(bag.bagType().getNamespace(), "treasurebags_types/" + bag.bagType().getPath() + ".json");
            Optional<Resource> type = server.getResourceManager().getResource(typeFile);
            if (type.isPresent()) {
                bagTypeSource = type.get().sourcePackId();
                JsonElement typeJson = read(type.get());
                if (typeJson != null && typeJson.isJsonObject() && typeJson.getAsJsonObject().has("lootTable")) {
                    bagTypeTable = typeJson.getAsJsonObject().get("lootTable").getAsString();
                }
            }
        }
        return new RouteInfo(accepted, reaches, table.map(Resource::sourcePackId).orElse("none"), json, bagTypeTable, bagTypeSource);
    }

    private static boolean mentionsEntry(JsonElement element, String classId) {
        if (element.isJsonObject()) {
            JsonObject o = element.getAsJsonObject();
            if (o.has("type") && o.get("type").isJsonPrimitive() && "runicclasses:class_equipment".equals(o.get("type").getAsString())
                    && o.has("class") && classId.equals(o.get("class").getAsString())) {
                return true;
            }
            for (var e : o.entrySet()) if (mentionsEntry(e.getValue(), classId)) return true;
        } else if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) if (mentionsEntry(e, classId)) return true;
        }
        return false;
    }

    @Nullable
    private static JsonElement read(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return JsonParser.parseReader(reader);
        } catch (Exception e) {
            return null;
        }
    }
}
