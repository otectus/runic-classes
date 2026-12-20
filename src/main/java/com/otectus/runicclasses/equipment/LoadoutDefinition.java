package com.otectus.runicclasses.equipment;

import com.otectus.runicclasses.host.GateAction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * One class's starter equipment, as parsed from {@code data/runicclasses/starter_loadouts/<class>.json}
 * (schema version {@value #SCHEMA_VERSION}). Uses host-independent {@link GateAction} so common code
 * never links Runic Skills while preserving all erased JVM signatures read by Runecraft Core.
 */
public record LoadoutDefinition(ResourceLocation classId, Set<Constraint> constraints, List<Slot> slots,
                                List<Bundle> bundles) {

    public static final int SCHEMA_VERSION = 1;

    public enum Role {
        MELEE, RANGED, SHIELD, ARMOR, TOOL, UTILITY, SPELL_FOCUS, INTENTIONALLY_EMPTY;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Minimum actions a slot of this role must verify. */
        public List<GateAction> minimumActions() {
            return switch (this) {
                case MELEE -> List.of(GateAction.ATTACK);
                case RANGED, UTILITY -> List.of(GateAction.USE);
                case SPELL_FOCUS -> List.of(GateAction.USE, GateAction.EQUIP);
                case SHIELD -> List.of(GateAction.USE, GateAction.EQUIP);
                case ARMOR -> List.of(GateAction.EQUIP);
                case TOOL -> List.of(GateAction.MINE);
                case INTENTIONALLY_EMPTY -> List.of();
            };
        }
    }

    public enum Constraint {
        LIGHT_ARMOR;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record ArsSpell(String name, List<ResourceLocation> recipe) {}

    public record IronsSpell(ResourceLocation id, int level) {}

    public record Candidate(@Nullable ResourceLocation item, @Nullable String snbt, @Nullable CompoundTag nbt,
                            @Nullable ArsSpell arsSpell, List<IronsSpell> ironsSpells, boolean empty) {

        public static Candidate bareHands() {
            return new Candidate(null, null, null, null, List.of(), true);
        }

        @Nullable
        public CompoundTag nbtCopy() {
            return nbt == null ? null : nbt.copy();
        }

        public String describe() {
            if (empty) return "bare hands";
            if (arsSpell != null) return item + " (Ars spell " + arsSpell.name() + ": " + arsSpell.recipe() + ")";
            if (!ironsSpells.isEmpty()) return item + " (Iron's spells " + ironsSpells + ")";
            return item + (snbt == null ? "" : " " + snbt);
        }
    }

    public record Slot(String id, Role role, int count, boolean required, List<GateAction> actions,
                       @Nullable EquipmentSlot equipmentSlot, @Nullable Integer color, List<Candidate> candidates) {

        public boolean intentionallyEmpty() {
            return role == Role.INTENTIONALLY_EMPTY;
        }
    }

    public record Bundle(String id, List<Slot> slots) {}

    public boolean has(Constraint constraint) {
        return constraints.contains(constraint);
    }

    public boolean hasShieldSlot() {
        for (Slot slot : allSlots()) if (slot.role() == Role.SHIELD) return true;
        return false;
    }

    public List<Slot> allSlots() {
        List<Slot> out = new ArrayList<>(slots);
        for (Bundle bundle : bundles) out.addAll(bundle.slots());
        return out;
    }
}
