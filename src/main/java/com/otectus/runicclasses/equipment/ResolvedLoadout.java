package com.otectus.runicclasses.equipment;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * What one resolution chose, slot by slot, with the reason every skipped candidate was skipped.
 * Holds private prototype stacks: {@link #stacks()} hands out fresh copies, so no consumer ever sees a
 * stack another consumer (or this object) still holds.
 *
 * @param revision the loadout snapshot revision this was resolved against
 */
public record ResolvedLoadout(ResourceLocation classId, int revision, List<SlotResult> slots) {

    public enum Status {
        /** A candidate was chosen; its stack is emitted. */
        SELECTED,
        /** The Monk's explicit bare-hands outcome: nothing emitted, the slot is satisfied. */
        BARE_HANDS,
        /** An intentionally_empty slot: nothing by design. */
        EMPTY_BY_DESIGN,
        /** Every candidate was skipped. */
        UNRESOLVED,
        /** Chosen, but another required slot of its bundle was unresolved, so nothing is emitted. */
        SUPPRESSED,
        /** No player to judge eligibility for: nothing player-dependent is emitted. */
        NO_PLAYER
    }

    /** One inspected candidate and why it was taken or skipped. */
    public record Trace(String candidate, boolean accepted, String reason) {}

    public record SlotResult(@Nullable String bundle, LoadoutDefinition.Slot slot, Status status,
                             @Nullable ItemStack prototype, List<Trace> traces) {

        public String label() {
            return bundle == null ? slot.id() : bundle + "/" + slot.id();
        }

        public boolean emits() {
            return status == Status.SELECTED && prototype != null && !prototype.isEmpty();
        }

        /** Fresh copies of the chosen stack, split at the item's real maximum stack size. */
        public List<ItemStack> stacks() {
            List<ItemStack> out = new ArrayList<>();
            if (!emits()) return out;
            int remaining = slot.count();
            int max = Math.max(1, prototype.getMaxStackSize());
            while (remaining > 0) {
                ItemStack copy = prototype.copy();
                int n = Math.min(max, remaining);
                copy.setCount(n);
                out.add(copy);
                remaining -= n;
            }
            return out;
        }

        /** A copy of the chosen stack (count one), for display. */
        public ItemStack displayStack() {
            return prototype == null ? ItemStack.EMPTY : prototype.copy();
        }
    }

    /** Every stack to hand out, all fresh copies. */
    public List<ItemStack> stacks() {
        List<ItemStack> out = new ArrayList<>();
        for (SlotResult slot : slots) out.addAll(slot.stacks());
        return out;
    }

    /** Required slots that produced nothing although their class wanted something there. */
    public List<SlotResult> unresolvedRequired() {
        List<SlotResult> out = new ArrayList<>();
        for (SlotResult slot : slots) {
            if (slot.slot().required() && (slot.status() == Status.UNRESOLVED || slot.status() == Status.SUPPRESSED)) out.add(slot);
        }
        return out;
    }
}
