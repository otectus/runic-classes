package com.otectus.runicclasses.equipment;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.data.ClassKit;
import com.otectus.runicskills.integration.lock.LockAction;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Strict JSON to {@link LoadoutDefinition}. Every rejection names the file and the field path
 * ({@code starter_loadouts/fighter.json: slots[1].candidates[0].item: ...}); nothing is coerced or
 * guessed. Item ids are kept as ids (see {@link LoadoutDefinition}).
 */
public final class LoadoutParser {

    public static final int MAX_COUNT = 256;
    public static final int MAX_SNBT_LENGTH = 1024;
    public static final int MAX_SNBT_DEPTH = 8;
    private static final Set<String> SLOT_KEYS = Set.of("id", "role", "count", "required", "actions", "equipment_slot", "color", "candidates");
    private static final Set<String> CANDIDATE_KEYS = Set.of("item", "nbt", "empty", "ars_spell", "irons_spells");

    private LoadoutParser() {}

    /** A rejection with its field path. */
    public static final class LoadoutException extends JsonParseException {
        public LoadoutException(String path, String message) {
            super(path + ": " + message);
        }
    }

    /** The fourteen class ids a loadout may belong to. */
    public static Set<ResourceLocation> knownClasses() {
        Set<ResourceLocation> out = new LinkedHashSet<>();
        for (String path : ClassKit.CLASSES) out.add(ClassIds.id(path));
        out.add(ClassIds.CLASSLESS);
        return out;
    }

    /**
     * @param fileId the file's id without folder or extension ({@code runicclasses:fighter}), which must
     *               equal the {@code class} field
     */
    public static LoadoutDefinition parse(ResourceLocation fileId, JsonElement element) {
        String file = "starter_loadouts/" + fileId.getPath() + ".json";
        if (element == null || !element.isJsonObject()) throw new LoadoutException(file, "root must be a JSON object");
        JsonObject root = element.getAsJsonObject();
        for (String key : root.keySet()) {
            if (!Set.of("schema_version", "class", "constraints", "slots", "bundles").contains(key)) {
                throw new LoadoutException(file + ": " + key, "unknown field");
            }
        }
        int version = integer(root, "schema_version", file);
        if (version != LoadoutDefinition.SCHEMA_VERSION) {
            throw new LoadoutException(file + ": schema_version", "unsupported version " + version + " (this build reads " + LoadoutDefinition.SCHEMA_VERSION + ")");
        }
        ResourceLocation classId = location(string(root, "class", file), file + ": class");
        if (!classId.equals(fileId)) throw new LoadoutException(file + ": class", classId + " does not match the file name " + fileId);
        if (!knownClasses().contains(classId)) throw new LoadoutException(file + ": class", classId + " is not one of the fourteen classes");

        Set<LoadoutDefinition.Constraint> constraints = EnumSet.noneOf(LoadoutDefinition.Constraint.class);
        if (root.has("constraints")) {
            JsonArray array = array(root, "constraints", file);
            for (int i = 0; i < array.size(); i++) {
                String path = file + ": constraints[" + i + "]";
                String raw = primitiveString(array.get(i), path);
                try {
                    constraints.add(LoadoutDefinition.Constraint.valueOf(raw.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    throw new LoadoutException(path, "unknown constraint " + raw);
                }
            }
        }

        Set<String> slotIds = new HashSet<>();
        List<LoadoutDefinition.Slot> slots = new ArrayList<>();
        JsonArray slotArray = array(root, "slots", file);
        for (int i = 0; i < slotArray.size(); i++) {
            slots.add(slot(classId, slotArray.get(i), file + ": slots[" + i + "]", slotIds));
        }
        List<LoadoutDefinition.Bundle> bundles = new ArrayList<>();
        Set<String> bundleIds = new HashSet<>();
        if (root.has("bundles")) {
            JsonArray bundleArray = array(root, "bundles", file);
            for (int i = 0; i < bundleArray.size(); i++) {
                String path = file + ": bundles[" + i + "]";
                JsonObject b = object(bundleArray.get(i), path);
                for (String key : b.keySet()) if (!Set.of("id", "slots").contains(key)) throw new LoadoutException(path + "." + key, "unknown field");
                String id = identifier(string(b, "id", path), path + ".id");
                if (!bundleIds.add(id)) throw new LoadoutException(path + ".id", "bundle " + id + " is listed twice");
                JsonArray inner = array(b, "slots", path);
                if (inner.isEmpty()) throw new LoadoutException(path + ".slots", "a bundle needs at least one slot");
                List<LoadoutDefinition.Slot> bundleSlots = new ArrayList<>();
                for (int j = 0; j < inner.size(); j++) {
                    LoadoutDefinition.Slot s = slot(classId, inner.get(j), path + ".slots[" + j + "]", slotIds);
                    if (s.intentionallyEmpty()) throw new LoadoutException(path + ".slots[" + j + "]", "a bundle cannot hold an intentionally_empty slot");
                    bundleSlots.add(s);
                }
                bundles.add(new LoadoutDefinition.Bundle(id, List.copyOf(bundleSlots)));
            }
        }
        int shields = 0;
        Set<EquipmentSlot> armor = EnumSet.noneOf(EquipmentSlot.class);
        List<LoadoutDefinition.Slot> every = new ArrayList<>(slots);
        for (LoadoutDefinition.Bundle b : bundles) every.addAll(b.slots());
        for (LoadoutDefinition.Slot s : every) {
            if (s.role() == LoadoutDefinition.Role.SHIELD) shields++;
            if (s.role() == LoadoutDefinition.Role.ARMOR && !armor.add(s.equipmentSlot())) {
                throw new LoadoutException(file + ": " + s.id(), "a second slot for " + s.equipmentSlot().getName() + " armour");
            }
        }
        if (shields > 1) throw new LoadoutException(file, "at most one shield slot");
        return new LoadoutDefinition(classId, Set.copyOf(constraints), List.copyOf(slots), List.copyOf(bundles));
    }

    private static LoadoutDefinition.Slot slot(ResourceLocation classId, JsonElement element, String path, Set<String> seen) {
        JsonObject o = object(element, path);
        for (String key : o.keySet()) if (!SLOT_KEYS.contains(key)) throw new LoadoutException(path + "." + key, "unknown field");
        String id = identifier(string(o, "id", path), path + ".id");
        if (!seen.add(id)) throw new LoadoutException(path + ".id", "slot " + id + " is listed twice (slot ids are unique across slots and bundles)");
        String roleName = string(o, "role", path);
        LoadoutDefinition.Role role;
        try {
            role = LoadoutDefinition.Role.valueOf(roleName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new LoadoutException(path + ".role", "unknown role " + roleName);
        }
        if (role == LoadoutDefinition.Role.INTENTIONALLY_EMPTY) {
            if (o.size() != 2) throw new LoadoutException(path, "an intentionally_empty slot has only id and role");
            return new LoadoutDefinition.Slot(id, role, 0, false, List.of(), null, null, List.of());
        }
        int count = integer(o, "count", path);
        if (count < 1 || count > MAX_COUNT) throw new LoadoutException(path + ".count", "must be 1.." + MAX_COUNT + ", got " + count);
        if (count != 1 && role != LoadoutDefinition.Role.UTILITY) {
            throw new LoadoutException(path + ".count", "equipment grants one item per slot; only utility slots stack");
        }
        if (!o.has("required") || !o.get("required").isJsonPrimitive() || !o.get("required").getAsJsonPrimitive().isBoolean()) {
            throw new LoadoutException(path + ".required", "must be true or false");
        }
        boolean required = o.get("required").getAsBoolean();

        List<LockAction> actions = new ArrayList<>();
        JsonArray actionArray = array(o, "actions", path);
        for (int i = 0; i < actionArray.size(); i++) {
            String raw = primitiveString(actionArray.get(i), path + ".actions[" + i + "]");
            LockAction action;
            try {
                action = LockAction.valueOf(raw.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new LoadoutException(path + ".actions[" + i + "]", "unknown Runic Skills action " + raw);
            }
            if (!action.appliesToStack()) throw new LoadoutException(path + ".actions[" + i + "]", raw + " is not an item action");
            if (!actions.contains(action)) actions.add(action);
        }
        for (LockAction needed : role.minimumActions()) {
            if (!actions.contains(needed)) throw new LoadoutException(path + ".actions", "a " + role.key() + " slot must check " + needed);
        }

        EquipmentSlot equipmentSlot = null;
        if (o.has("equipment_slot")) {
            String raw = string(o, "equipment_slot", path);
            equipmentSlot = switch (raw) {
                case "head" -> EquipmentSlot.HEAD;
                case "chest" -> EquipmentSlot.CHEST;
                case "legs" -> EquipmentSlot.LEGS;
                case "feet" -> EquipmentSlot.FEET;
                default -> throw new LoadoutException(path + ".equipment_slot", "must be head, chest, legs or feet, got " + raw);
            };
        }
        if (role == LoadoutDefinition.Role.ARMOR && equipmentSlot == null) throw new LoadoutException(path + ".equipment_slot", "an armor slot names its equipment slot");
        if (role != LoadoutDefinition.Role.ARMOR && equipmentSlot != null) throw new LoadoutException(path + ".equipment_slot", "only armor slots have one");

        Integer color = null;
        if (o.has("color")) {
            String raw = string(o, "color", path);
            if (!raw.matches("#[0-9A-Fa-f]{6}")) throw new LoadoutException(path + ".color", "must be #RRGGBB, got " + raw);
            color = Integer.parseInt(raw.substring(1), 16);
        }

        JsonArray candidateArray = array(o, "candidates", path);
        if (candidateArray.isEmpty()) throw new LoadoutException(path + ".candidates", "a slot needs at least one candidate");
        List<LoadoutDefinition.Candidate> candidates = new ArrayList<>();
        for (int i = 0; i < candidateArray.size(); i++) {
            String cpath = path + ".candidates[" + i + "]";
            JsonObject c = object(candidateArray.get(i), cpath);
            for (String key : c.keySet()) if (!CANDIDATE_KEYS.contains(key)) throw new LoadoutException(cpath + "." + key, "unknown field");
            if (c.has("empty")) {
                if (c.size() != 1 || !c.get("empty").isJsonPrimitive() || !c.get("empty").getAsJsonPrimitive().isBoolean()
                        || !c.get("empty").getAsBoolean()) {
                    throw new LoadoutException(cpath, "the bare-hands candidate is exactly {\"empty\": true}");
                }
                boolean monkPrimary = ClassIds.id("monk").equals(classId) && "primary".equals(id) && role == LoadoutDefinition.Role.MELEE;
                if (!monkPrimary) throw new LoadoutException(cpath, "the bare-hands candidate is permitted only for the Monk's primary slot");
                if (i != candidateArray.size() - 1) throw new LoadoutException(cpath, "the bare-hands candidate must be the last");
                candidates.add(LoadoutDefinition.Candidate.bareHands());
                continue;
            }
            ResourceLocation item = location(string(c, "item", cpath), cpath + ".item");
            if ("minecraft".equals(item.getNamespace()) && "air".equals(item.getPath())) {
                throw new LoadoutException(cpath + ".item", "air is not a candidate; use an intentionally_empty slot");
            }
            String snbt = null;
            CompoundTag nbt = null;
            if (c.has("nbt")) {
                snbt = string(c, "nbt", cpath);
                nbt = snbt(snbt, cpath + ".nbt");
            }
            LoadoutDefinition.ArsSpell arsSpell = c.has("ars_spell") ? arsSpell(c.get("ars_spell"), cpath + ".ars_spell") : null;
            List<LoadoutDefinition.IronsSpell> ironsSpells = c.has("irons_spells")
                    ? ironsSpells(c.get("irons_spells"), cpath + ".irons_spells") : List.of();
            if (arsSpell != null && !ironsSpells.isEmpty()) {
                throw new LoadoutException(cpath, "a candidate cannot carry both Ars and Iron's presets");
            }
            if ((arsSpell != null || !ironsSpells.isEmpty()) && snbt != null) {
                throw new LoadoutException(cpath, "a magic preset uses its mod's serializer and cannot also provide nbt");
            }
            if (arsSpell != null && !"ars_nouveau".equals(item.getNamespace())) {
                throw new LoadoutException(cpath + ".ars_spell", "requires an ars_nouveau item");
            }
            if (!ironsSpells.isEmpty() && !"irons_spellbooks".equals(item.getNamespace())) {
                throw new LoadoutException(cpath + ".irons_spells", "requires an irons_spellbooks item");
            }
            if ((arsSpell != null || !ironsSpells.isEmpty()) && role != LoadoutDefinition.Role.SPELL_FOCUS) {
                throw new LoadoutException(cpath, "magic presets belong in a spell_focus slot");
            }
            candidates.add(new LoadoutDefinition.Candidate(item, snbt, nbt, arsSpell, ironsSpells, false));
        }
        if (role == LoadoutDefinition.Role.SPELL_FOCUS
                && candidates.stream().anyMatch(c -> c.arsSpell() == null && c.ironsSpells().isEmpty())) {
            throw new LoadoutException(path + ".candidates", "every spell_focus candidate needs an Ars or Iron's preset");
        }
        return new LoadoutDefinition.Slot(id, role, count, required, List.copyOf(actions), equipmentSlot, color, List.copyOf(candidates));
    }

    private static LoadoutDefinition.ArsSpell arsSpell(JsonElement element, String path) {
        JsonObject o = object(element, path);
        for (String key : o.keySet()) if (!Set.of("name", "recipe").contains(key)) throw new LoadoutException(path + "." + key, "unknown field");
        String name = string(o, "name", path);
        if (name.isBlank() || name.length() > 64) throw new LoadoutException(path + ".name", "must be 1..64 characters");
        JsonArray recipe = array(o, "recipe", path);
        if (recipe.size() < 2 || recipe.size() > 10) throw new LoadoutException(path + ".recipe", "must contain 2..10 glyph ids");
        List<ResourceLocation> parts = new ArrayList<>();
        for (int i = 0; i < recipe.size(); i++) {
            ResourceLocation id = location(primitiveString(recipe.get(i), path + ".recipe[" + i + "]"), path + ".recipe[" + i + "]");
            if (!"ars_nouveau".equals(id.getNamespace()) || !id.getPath().startsWith("glyph_")) {
                throw new LoadoutException(path + ".recipe[" + i + "]", "must be an ars_nouveau:glyph_* id");
            }
            parts.add(id);
        }
        return new LoadoutDefinition.ArsSpell(name, List.copyOf(parts));
    }

    private static List<LoadoutDefinition.IronsSpell> ironsSpells(JsonElement element, String path) {
        if (!element.isJsonArray()) throw new LoadoutException(path, "must be an array");
        JsonArray array = element.getAsJsonArray();
        if (array.isEmpty() || array.size() > 6) throw new LoadoutException(path, "must contain 1..6 spells");
        List<LoadoutDefinition.IronsSpell> out = new ArrayList<>();
        Set<ResourceLocation> seen = new HashSet<>();
        for (int i = 0; i < array.size(); i++) {
            String entryPath = path + "[" + i + "]";
            JsonObject o = object(array.get(i), entryPath);
            for (String key : o.keySet()) if (!Set.of("id", "level").contains(key)) throw new LoadoutException(entryPath + "." + key, "unknown field");
            ResourceLocation id = location(string(o, "id", entryPath), entryPath + ".id");
            if (!"irons_spellbooks".equals(id.getNamespace())) throw new LoadoutException(entryPath + ".id", "must be an irons_spellbooks spell id");
            if (!seen.add(id)) throw new LoadoutException(entryPath + ".id", id + " is listed twice");
            int level = integer(o, "level", entryPath);
            if (level < 1 || level > 10) throw new LoadoutException(entryPath + ".level", "must be 1..10");
            out.add(new LoadoutDefinition.IronsSpell(id, level));
        }
        return List.copyOf(out);
    }

    /** Bounded SNBT: length, nesting depth and well-formedness. It only ever becomes the stack's tag. */
    static CompoundTag snbt(String raw, String path) {
        if (raw.length() > MAX_SNBT_LENGTH) throw new LoadoutException(path, "longer than " + MAX_SNBT_LENGTH + " characters");
        CompoundTag tag;
        try {
            tag = TagParser.parseTag(raw);
        } catch (CommandSyntaxException e) {
            throw new LoadoutException(path, "malformed SNBT: " + e.getMessage());
        }
        if (depth(tag, 0) > MAX_SNBT_DEPTH) throw new LoadoutException(path, "nested deeper than " + MAX_SNBT_DEPTH);
        return tag;
    }

    private static int depth(Tag tag, int level) {
        if (level > MAX_SNBT_DEPTH) return level;
        int max = level;
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) max = Math.max(max, depth(compound.get(key), level + 1));
        } else if (tag instanceof CollectionTag<?> list) {
            for (Object child : list) if (child instanceof Tag t) max = Math.max(max, depth(t, level + 1));
        }
        return max;
    }

    private static String identifier(String raw, String path) {
        if (!raw.matches("[a-z0-9_]{1,32}")) throw new LoadoutException(path, "ids are 1-32 of a-z, 0-9 and _, got " + raw);
        return raw;
    }

    private static ResourceLocation location(String raw, String path) {
        if (!raw.contains(":")) throw new LoadoutException(path, "a full namespace:path id is required, got " + raw);
        ResourceLocation parsed = ResourceLocation.tryParse(raw);
        if (parsed == null) throw new LoadoutException(path, "not a resource location: " + raw);
        return parsed;
    }

    private static JsonObject object(JsonElement e, String path) {
        if (e == null || !e.isJsonObject()) throw new LoadoutException(path, "must be an object");
        return e.getAsJsonObject();
    }

    private static JsonArray array(JsonObject o, String key, String path) {
        JsonElement e = o.get(key);
        if (e == null || !e.isJsonArray()) throw new LoadoutException(path + "." + key, "must be an array");
        return e.getAsJsonArray();
    }

    private static String string(JsonObject o, String key, String path) {
        return primitiveString(o.get(key), path + "." + key);
    }

    private static String primitiveString(JsonElement e, String path) {
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) throw new LoadoutException(path, "must be a string");
        return e.getAsString();
    }

    private static int integer(JsonObject o, String key, String path) {
        JsonElement e = o.get(key);
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) throw new LoadoutException(path + "." + key, "must be a whole number");
        double d = e.getAsDouble();
        if (d != Math.rint(d) || Math.abs(d) > Integer.MAX_VALUE) throw new LoadoutException(path + "." + key, "must be a whole number");
        return (int) d;
    }
}
