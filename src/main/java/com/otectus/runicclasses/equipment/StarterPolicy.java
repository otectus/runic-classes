package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.host.GateAction;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import com.otectus.runicclasses.item.starter.StarterSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Policy normalizer separating raw datapack loadouts from the active delivery view (§4 Preflight).
 *
 * <p>In {@link RCServerConfig.DeliveryMode#NATIVE} mode:
 * <ul>
 *   <li>Replaces primary weapon, all four armor slots (including formerly empty slots on Barbarian
 *       and Classless), and Ranger's old ranged/ammunition bundle with the class's unique native
 *       five-piece starter set (plus 16 ordinary arrows for Ranger).</li>
 *   <li>Preserves pack-authored functional extras (such as Runecraft Core's flint pickaxe/hoe,
 *       spell focuses, healing potions, and musical instruments), normalizing instruments as optional.</li>
 *   <li>Suppresses legacy shields by default, or includes Fighter/Paladin's optional verified shield
 *       when {@code starterEquipment.includeLegacyShield} is true and the weapon is one-handed.</li>
 * </ul>
 *
 * <p>In {@link RCServerConfig.DeliveryMode#LEGACY} mode, resolves the preserved schema-1 armory
 * definition from {@link LegacyStarterCatalog} (or the raw definition when a pack explicitly overrode
 * it with non-native candidates), still delivering essentials directly rather than through bags.
 */
public final class StarterPolicy {

    private static final ResourceLocation ARROW_ID = new ResourceLocation("minecraft", "arrow");

    private StarterPolicy() {}

    public static RCServerConfig.DeliveryMode deliveryMode() {
        return RCServerConfig.get(RCServerConfig.DELIVERY_MODE, RCServerConfig.DeliveryMode.NATIVE);
    }

    public static boolean includeLegacyShield() {
        return RCServerConfig.get(RCServerConfig.INCLUDE_LEGACY_SHIELD, false);
    }

    public static LoadoutDefinition normalize(LoadoutDefinition raw) {
        return normalize(raw, deliveryMode(), includeLegacyShield());
    }

    public static LoadoutDefinition normalize(LoadoutDefinition raw, RCServerConfig.DeliveryMode mode, boolean withLegacyShield) {
        StarterSpec spec = StarterCatalog.byClass(raw.classId());
        if (spec == null) return raw;
        if (mode == RCServerConfig.DeliveryMode.LEGACY) {
            return normalizeLegacy(raw);
        }
        return normalizeNative(raw, spec, withLegacyShield);
    }

    private static LoadoutDefinition normalizeNative(LoadoutDefinition raw, StarterSpec spec, boolean withLegacyShield) {
        List<LoadoutDefinition.Slot> outSlots = new ArrayList<>();
        List<LoadoutDefinition.Bundle> outBundles = new ArrayList<>();

        // 1. Essential primary weapon (+ Ranger ranged bundle with 16 arrows)
        if (spec.bow()) {
            outSlots.add(emptySlot("offhand"));
            LoadoutDefinition.Slot bowSlot = new LoadoutDefinition.Slot(
                    "primary", LoadoutDefinition.Role.RANGED, 1, true,
                    List.of(GateAction.USE, GateAction.ATTACK, GateAction.TAKE),
                    null, null, List.of(plainCandidate(spec.weaponId())));
            LoadoutDefinition.Slot ammoSlot = new LoadoutDefinition.Slot(
                    "ammunition", LoadoutDefinition.Role.UTILITY, StarterSpec.RANGER_ARROW_COUNT, true,
                    List.of(GateAction.USE, GateAction.TAKE),
                    null, null, List.of(plainCandidate(ARROW_ID)));
            outBundles.add(new LoadoutDefinition.Bundle("ranged", List.of(bowSlot, ammoSlot)));
        } else {
            outSlots.add(new LoadoutDefinition.Slot(
                    "primary", LoadoutDefinition.Role.MELEE, 1, true,
                    List.of(GateAction.ATTACK, GateAction.USE, GateAction.TAKE),
                    null, null, List.of(plainCandidate(spec.weaponId()))));
            if (withLegacyShield && !spec.twoHanded()) {
                ResourceLocation shieldId = LegacyStarterCatalog.optionalShieldFor(raw.classId());
                if (shieldId != null) {
                    outSlots.add(new LoadoutDefinition.Slot(
                            "shield", LoadoutDefinition.Role.SHIELD, 1, false,
                            List.of(GateAction.USE, GateAction.EQUIP, GateAction.TAKE),
                            null, null, List.of(plainCandidate(shieldId))));
                } else {
                    outSlots.add(emptySlot("offhand"));
                }
            } else {
                outSlots.add(emptySlot("offhand"));
            }
        }

        // 2. Essential four-piece native armor set (H/C/L/B)
        outSlots.add(armorSlot("head", EquipmentSlot.HEAD, spec.helmetId()));
        outSlots.add(armorSlot("chest", EquipmentSlot.CHEST, spec.chestplateId()));
        outSlots.add(armorSlot("legs", EquipmentSlot.LEGS, spec.leggingsId()));
        outSlots.add(armorSlot("feet", EquipmentSlot.FEET, spec.bootsId()));

        // 3. Preserve pack-authored optional extras (tools, focuses, potions, instruments, custom utilities)
        for (LoadoutDefinition.Slot slot : raw.slots()) {
            if (isReplacedCoreSlot(slot)) continue;
            if (slot.role() == LoadoutDefinition.Role.SHIELD) continue;
            if (slot.role() == LoadoutDefinition.Role.INTENTIONALLY_EMPTY && "offhand".equals(slot.id())) continue;
            // Ensure Bard instrument stays optional so missing instrument mods never fail essentials.
            if ("instrument".equals(slot.id()) && slot.required()) {
                outSlots.add(new LoadoutDefinition.Slot(
                        slot.id(), slot.role(), slot.count(), false, slot.actions(),
                        slot.equipmentSlot(), slot.color(), slot.candidates()));
            } else {
                outSlots.add(slot);
            }
        }
        // Preserve non-ranged custom bundles while stripping any old Ranger ranged bundle
        for (LoadoutDefinition.Bundle bundle : raw.bundles()) {
            if ("ranged".equals(bundle.id())) continue;
            List<LoadoutDefinition.Slot> filtered = new ArrayList<>();
            for (LoadoutDefinition.Slot slot : bundle.slots()) {
                if (!isReplacedCoreSlot(slot) && slot.role() != LoadoutDefinition.Role.SHIELD) {
                    filtered.add(slot);
                }
            }
            if (!filtered.isEmpty()) outBundles.add(new LoadoutDefinition.Bundle(bundle.id(), List.copyOf(filtered)));
        }

        return new LoadoutDefinition(raw.classId(), raw.constraints(), List.copyOf(outSlots), List.copyOf(outBundles));
    }

    private static LoadoutDefinition normalizeLegacy(LoadoutDefinition raw) {
        // If raw already uses non-native candidates (e.g., pack override), keep it; otherwise swap in the preserved legacy armory catalog.
        boolean rawUsesNative = false;
        for (LoadoutDefinition.Slot slot : raw.allSlots()) {
            for (LoadoutDefinition.Candidate cand : slot.candidates()) {
                if (StarterCatalog.isStarterGear(cand.item())) {
                    rawUsesNative = true;
                    break;
                }
            }
            if (rawUsesNative) break;
        }
        if (!rawUsesNative) return raw;

        LoadoutDefinition legacy = LegacyStarterCatalog.loadoutFor(raw.classId());
        if (legacy == null) return raw;

        // Keep any custom pack functional extras (e.g., Runecraft Core's flint tools) overlaid on top of legacy essentials.
        Map<String, LoadoutDefinition.Slot> rawExtras = new LinkedHashMap<>();
        for (LoadoutDefinition.Slot slot : raw.slots()) {
            if (!isReplacedCoreSlot(slot) && slot.role() != LoadoutDefinition.Role.SHIELD
                    && slot.role() != LoadoutDefinition.Role.INTENTIONALLY_EMPTY) {
                rawExtras.put(slot.id(), slot);
            }
        }
        List<LoadoutDefinition.Slot> merged = new ArrayList<>();
        for (LoadoutDefinition.Slot slot : legacy.slots()) {
            if (rawExtras.containsKey(slot.id())) {
                merged.add(rawExtras.remove(slot.id()));
            } else {
                merged.add(slot);
            }
        }
        merged.addAll(rawExtras.values());
        return new LoadoutDefinition(raw.classId(), legacy.constraints(), List.copyOf(merged), legacy.bundles());
    }

    /** True for slots owned by the direct essential delivery route (weapon, 4 armor pieces, Ranger arrows). */
    public static boolean isEssentialSlot(LoadoutDefinition.Slot slot, @Nullable String bundleId) {
        if (slot.intentionallyEmpty()) return false;
        if ("primary".equals(slot.id()) || slot.role() == LoadoutDefinition.Role.MELEE || slot.role() == LoadoutDefinition.Role.RANGED) {
            return true;
        }
        if (slot.role() == LoadoutDefinition.Role.ARMOR) return true;
        if ("ammunition".equals(slot.id()) && "ranged".equals(bundleId)) return true;
        return false;
    }

    private static boolean isReplacedCoreSlot(LoadoutDefinition.Slot slot) {
        if ("primary".equals(slot.id()) || slot.role() == LoadoutDefinition.Role.MELEE || slot.role() == LoadoutDefinition.Role.RANGED) {
            return true;
        }
        if (slot.role() == LoadoutDefinition.Role.ARMOR) return true;
        if (slot.role() == LoadoutDefinition.Role.INTENTIONALLY_EMPTY
                && Set.of("head", "chest", "legs", "feet").contains(slot.id())) {
            return true;
        }
        return "ammunition".equals(slot.id());
    }

    /** Returns a LoadoutDefinition containing ONLY essential slots (direct StarterGrantService route). */
    public static LoadoutDefinition essentialsOnly(LoadoutDefinition normalized) {
        List<LoadoutDefinition.Slot> slots = new ArrayList<>();
        for (LoadoutDefinition.Slot s : normalized.slots()) {
            if (isEssentialSlot(s, null)) slots.add(s);
        }
        List<LoadoutDefinition.Bundle> bundles = new ArrayList<>();
        for (LoadoutDefinition.Bundle b : normalized.bundles()) {
            List<LoadoutDefinition.Slot> bSlots = new ArrayList<>();
            for (LoadoutDefinition.Slot s : b.slots()) {
                if (isEssentialSlot(s, b.id())) bSlots.add(s);
            }
            if (!bSlots.isEmpty()) bundles.add(new LoadoutDefinition.Bundle(b.id(), List.copyOf(bSlots)));
        }
        return new LoadoutDefinition(normalized.classId(), normalized.constraints(), List.copyOf(slots), List.copyOf(bundles));
    }

    /** Returns a LoadoutDefinition containing ONLY optional/extra slots (ClassEquipmentLootEntry bag route). */
    public static LoadoutDefinition extrasOnly(LoadoutDefinition normalized) {
        List<LoadoutDefinition.Slot> slots = new ArrayList<>();
        for (LoadoutDefinition.Slot s : normalized.slots()) {
            if (!s.intentionallyEmpty() && !isEssentialSlot(s, null)) slots.add(s);
        }
        List<LoadoutDefinition.Bundle> bundles = new ArrayList<>();
        for (LoadoutDefinition.Bundle b : normalized.bundles()) {
            List<LoadoutDefinition.Slot> bSlots = new ArrayList<>();
            for (LoadoutDefinition.Slot s : b.slots()) {
                if (!s.intentionallyEmpty() && !isEssentialSlot(s, b.id())) bSlots.add(s);
            }
            if (!bSlots.isEmpty()) bundles.add(new LoadoutDefinition.Bundle(b.id(), List.copyOf(bSlots)));
        }
        return new LoadoutDefinition(normalized.classId(), normalized.constraints(), List.copyOf(slots), List.copyOf(bundles));
    }

    public static LoadoutManager.Snapshot normalizeSnapshot(LoadoutManager.Snapshot raw) {
        if (raw.byClass().isEmpty()) return raw;
        RCServerConfig.DeliveryMode mode = deliveryMode();
        boolean withShield = includeLegacyShield();
        Map<ResourceLocation, LoadoutDefinition> out = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, LoadoutDefinition> entry : raw.byClass().entrySet()) {
            out.put(entry.getKey(), normalize(entry.getValue(), mode, withShield));
        }
        return new LoadoutManager.Snapshot(
                java.util.Collections.unmodifiableMap(out), raw.sources(), raw.revision(), raw.problems(), raw.lastReloadRejected());
    }

    private static LoadoutDefinition.Candidate plainCandidate(ResourceLocation item) {
        return new LoadoutDefinition.Candidate(item, null, null, null, List.of(), false);
    }

    private static LoadoutDefinition.Slot emptySlot(String id) {
        return new LoadoutDefinition.Slot(id, LoadoutDefinition.Role.INTENTIONALLY_EMPTY, 1, false, List.of(), null, null, List.of());
    }

    private static LoadoutDefinition.Slot armorSlot(String id, EquipmentSlot eqSlot, ResourceLocation item) {
        return new LoadoutDefinition.Slot(
                id, LoadoutDefinition.Role.ARMOR, 1, true,
                List.of(GateAction.EQUIP, GateAction.USE, GateAction.TAKE),
                eqSlot, null, List.of(plainCandidate(item)));
    }
}
