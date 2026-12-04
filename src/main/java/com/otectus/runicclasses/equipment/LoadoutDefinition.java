package com.otectus.runicclasses.equipment;

import com.otectus.runicskills.integration.lock.LockAction;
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
 * (schema version {@value #SCHEMA_VERSION}). Immutable: item ids stay {@link ResourceLocation}s and are
 * looked up in the registry only when a loadout is resolved, so an optional mod's absent item is never
 * turned into a vanilla item while parsing.
 *
 * @param classId     the class this loadout belongs to (a bag keeps its class whoever opens it)
 * @param constraints declarative per-class rules ({@link Constraint#LIGHT_ARMOR} for the Monk)
 */
public record LoadoutDefinition(ResourceLocation classId, Set<Constraint> constraints, List<Slot> slots,
                                List<Bundle> bundles) {

    public static final int SCHEMA_VERSION = 1;

    public enum Role {
        MELEE, RANGED, SHIELD, ARMOR, TOOL, UTILITY, SPELL_FOCUS, INTENTIONALLY_EMPTY;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The Runic Skills actions a slot of this role must check at least. */
        public List<LockAction> minimumActions() {
            return switch (this) {
                case MELEE -> List.of(LockAction.ATTACK);
                case RANGED, UTILITY -> List.of(LockAction.USE);
                case SPELL_FOCUS -> List.of(LockAction.USE, LockAction.EQUIP);
                case SHIELD -> List.of(LockAction.USE, LockAction.EQUIP);
                case ARMOR -> List.of(LockAction.EQUIP);
                case TOOL -> List.of(LockAction.MINE);
                case INTENTIONALLY_EMPTY -> List.of();
            };
        }
    }

    public enum Constraint {
        /** Every armour piece must be lighter than iron in its slot, so Flowing Step and Perfect Form hold. */
        LIGHT_ARMOR;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * One authored option. Either an item (with optional functional SNBT, kept as text and parsed again
     * into a fresh tag for each stack) or the explicit bare-hands outcome.
     */
    public record ArsSpell(String name, List<ResourceLocation> recipe) {}

    public record IronsSpell(ResourceLocation id, int level) {}

    public record Candidate(@Nullable ResourceLocation item, @Nullable String snbt, @Nullable CompoundTag nbt,
                            @Nullable ArsSpell arsSpell, List<IronsSpell> ironsSpells, boolean empty) {

        public static Candidate bareHands() {
            return new Candidate(null, null, null, null, List.of(), true);
        }

        /** A fresh copy of the functional tag, never the parsed instance. */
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

    /**
     * @param equipmentSlot the armour slot an {@link Role#ARMOR} item must occupy
     * @param color         {@code 0xRRGGBB} for dyeable pieces, or {@code null}
     */
    public record Slot(String id, Role role, int count, boolean required, List<LockAction> actions,
                       @Nullable EquipmentSlot equipmentSlot, @Nullable Integer color, List<Candidate> candidates) {

        public boolean intentionallyEmpty() {
            return role == Role.INTENTIONALLY_EMPTY;
        }
    }

    /** Slots resolved together: one unresolved required slot suppresses every stack of the bundle. */
    public record Bundle(String id, List<Slot> slots) {}

    public boolean has(Constraint constraint) {
        return constraints.contains(constraint);
    }

    public boolean hasShieldSlot() {
        for (Slot slot : allSlots()) if (slot.role() == Role.SHIELD) return true;
        return false;
    }

    /** Ordinary slots, then every bundle's slots, in authored order. */
    public List<Slot> allSlots() {
        List<Slot> out = new ArrayList<>(slots);
        for (Bundle bundle : bundles) out.addAll(bundle.slots());
        return out;
    }
}
