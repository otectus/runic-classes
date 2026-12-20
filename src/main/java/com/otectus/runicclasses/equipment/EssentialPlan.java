package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.state.ClassState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Atomic preflight plan for a player's essential starter equipment (weapon + 4 armor pieces + Ranger arrows).
 * All required essentials must resolve and pass eligibility checks together before any item is inserted.
 */
public record EssentialPlan(
        ResourceLocation classId,
        int loadoutRevision,
        List<SlotItem> items,
        int expectedMask,
        boolean complete,
        List<String> blockers
) {

    public record SlotItem(
            String slotId,
            int bit,
            @Nullable EquipmentSlot equipSlot,
            boolean primaryWeapon,
            ItemStack template,
            int count
    ) {
        public ItemStack copyStack() {
            ItemStack copy = template.copy();
            copy.setCount(count);
            return copy;
        }
    }

    public static EssentialPlan build(ResourceLocation classId, ServerPlayer player) {
        LoadoutManager.Snapshot snapshot = LoadoutManager.snapshot();
        LoadoutDefinition normalized = snapshot.get(classId);
        if (normalized == null) {
            return new EssentialPlan(classId, snapshot.revision(), List.of(), 0, false,
                    List.of("no starter loadout loaded for " + classId));
        }
        LoadoutDefinition essentialsDef = StarterPolicy.essentialsOnly(normalized);
        ResolvedLoadout resolved = LoadoutResolver.resolve(
                essentialsDef, player, LoadoutResolver.Settings.fromConfig(), snapshot.revision());

        List<SlotItem> items = new ArrayList<>();
        List<String> blockers = new ArrayList<>();
        int expectedMask = 0;

        for (ResolvedLoadout.SlotResult r : resolved.slots()) {
            LoadoutDefinition.Slot slot = r.slot();
            if (slot.intentionallyEmpty() || r.status() == ResolvedLoadout.Status.BARE_HANDS) continue;
            int bit = bitForSlot(slot);
            if (r.status() != ResolvedLoadout.Status.SELECTED || r.prototype() == null || r.prototype().isEmpty()) {
                if (slot.required()) {
                    String detail = r.traces().isEmpty() ? r.status().name() : r.traces().get(r.traces().size() - 1).reason();
                    blockers.add(slot.id() + ": " + detail);
                }
                continue;
            }
            expectedMask |= bit;
            boolean primary = "primary".equals(slot.id())
                    || slot.role() == LoadoutDefinition.Role.MELEE
                    || slot.role() == LoadoutDefinition.Role.RANGED;
            items.add(new SlotItem(slot.id(), bit, slot.equipmentSlot(), primary, r.prototype().copy(), Math.max(1, slot.count())));
        }

        boolean complete = blockers.isEmpty() && !items.isEmpty();
        return new EssentialPlan(classId, snapshot.revision(), List.copyOf(items), expectedMask, complete, List.copyOf(blockers));
    }

    public static int bitForSlot(LoadoutDefinition.Slot slot) {
        if ("primary".equals(slot.id()) || slot.role() == LoadoutDefinition.Role.MELEE || slot.role() == LoadoutDefinition.Role.RANGED) {
            return ClassState.BIT_WEAPON;
        }
        if ("ammunition".equals(slot.id())) return ClassState.BIT_AMMO;
        if (slot.equipmentSlot() != null) {
            return switch (slot.equipmentSlot()) {
                case HEAD -> ClassState.BIT_HEAD;
                case CHEST -> ClassState.BIT_CHEST;
                case LEGS -> ClassState.BIT_LEGS;
                case FEET -> ClassState.BIT_FEET;
                default -> 0;
            };
        }
        return switch (slot.id()) {
            case "head" -> ClassState.BIT_HEAD;
            case "chest" -> ClassState.BIT_CHEST;
            case "legs" -> ClassState.BIT_LEGS;
            case "feet" -> ClassState.BIT_FEET;
            default -> 0;
        };
    }

    public static int bitForSlotName(String slotId) {
        return switch (slotId) {
            case "weapon", "primary" -> ClassState.BIT_WEAPON;
            case "head", "helmet" -> ClassState.BIT_HEAD;
            case "chest", "chestplate" -> ClassState.BIT_CHEST;
            case "legs", "leggings" -> ClassState.BIT_LEGS;
            case "feet", "boots" -> ClassState.BIT_FEET;
            case "ammo", "ammunition" -> ClassState.BIT_AMMO;
            default -> 0;
        };
    }
}
