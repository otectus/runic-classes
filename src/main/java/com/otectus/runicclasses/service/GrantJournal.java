package com.otectus.runicclasses.service;

import com.otectus.runicclasses.state.ClassState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-only overworld {@link SavedData} journal ({@code runicclasses_grants}) providing a
 * durable per-UUID ledger for starter equipment and supply grants (§4 Schema 3 & Failure boundaries).
 *
 * <p>Records sequence, grant ID, frozen class, gear/supplies statuses, delivered bitmask, recovery
 * flag, reason, and compact per-slot intent/receipt records. Recovery takes the conservative union
 * of {@link ClassState} and this journal, matching recorded grant tokens in the online player's own
 * inventory and quarantining unresolved ambiguous intents as {@link ClassState.GearStatus#REVIEW}.
 */
public final class GrantJournal extends SavedData {

    public static final String DATA_NAME = "runicclasses_grants";
    public static final String NBT_GRANT_TAG = "runicclasses:grant";

    public enum SlotState {
        INTENDED, COMMITTED, PENDING_HOLD, AMBIGUOUS;

        public static SlotState parse(String s) {
            try {
                return valueOf(s);
            } catch (IllegalArgumentException ignored) {
                return AMBIGUOUS;
            }
        }
    }

    public static final class SlotReceipt {
        public final String slotId;
        public final int bit;
        public final String itemId;
        public int intendedCount;
        public int committedCount;
        public SlotState state;

        public SlotReceipt(String slotId, int bit, String itemId, int intendedCount, int committedCount, SlotState state) {
            this.slotId = slotId;
            this.bit = bit;
            this.itemId = itemId;
            this.intendedCount = Math.max(0, intendedCount);
            this.committedCount = Math.max(0, committedCount);
            this.state = state;
        }

        public CompoundTag toNbt() {
            CompoundTag t = new CompoundTag();
            t.putString("slotId", slotId);
            t.putInt("bit", bit);
            t.putString("itemId", itemId);
            t.putInt("intended", intendedCount);
            t.putInt("committed", committedCount);
            t.putString("state", state.name());
            return t;
        }

        @Nullable
        public static SlotReceipt fromNbt(CompoundTag t) {
            String sid = ClassState.clampId(t.getString("slotId"));
            if (sid.isEmpty()) return null;
            return new SlotReceipt(
                    sid,
                    t.getInt("bit"),
                    ClassState.clampId(t.getString("itemId")),
                    t.getInt("intended"),
                    t.getInt("committed"),
                    SlotState.parse(t.getString("state"))
            );
        }
    }

    public static final class Entry {
        public final UUID playerId;
        public int sequence;
        @Nullable
        public UUID grantId;
        public String frozenClass = "";
        public ClassState.GearStatus gearStatus = ClassState.GearStatus.UNSEEN;
        public ClassState.SuppliesStatus suppliesStatus = ClassState.SuppliesStatus.UNSEEN;
        public int deliveredMask;
        public String reason = "";
        public boolean recoveryUsed;
        public boolean legacyBagConverted;
        public final Map<String, SlotReceipt> slots = new LinkedHashMap<>();

        public Entry(UUID playerId) {
            this.playerId = playerId;
        }

        public CompoundTag toNbt() {
            CompoundTag t = new CompoundTag();
            t.putUUID("uuid", playerId);
            t.putInt("sequence", sequence);
            if (grantId != null) t.putUUID("grantId", grantId);
            t.putString("frozenClass", frozenClass);
            t.putString("gearStatus", gearStatus.name());
            t.putString("suppliesStatus", suppliesStatus.name());
            t.putInt("deliveredMask", deliveredMask);
            t.putString("reason", reason);
            t.putBoolean("recoveryUsed", recoveryUsed);
            t.putBoolean("legacyBagConverted", legacyBagConverted);
            ListTag slotList = new ListTag();
            for (SlotReceipt r : slots.values()) slotList.add(r.toNbt());
            t.put("slots", slotList);
            return t;
        }

        @Nullable
        public static Entry fromNbt(CompoundTag t) {
            if (!t.hasUUID("uuid")) return null;
            Entry e = new Entry(t.getUUID("uuid"));
            e.sequence = Math.max(0, t.getInt("sequence"));
            if (t.hasUUID("grantId")) e.grantId = t.getUUID("grantId");
            e.frozenClass = ClassState.clampId(t.getString("frozenClass"));
            e.gearStatus = ClassState.GearStatus.fromOrdinalOrName(t, "gearStatus", ClassState.GearStatus.UNSEEN);
            e.suppliesStatus = ClassState.SuppliesStatus.fromOrdinalOrName(t, "suppliesStatus", ClassState.SuppliesStatus.UNSEEN);
            e.deliveredMask = t.getInt("deliveredMask");
            e.reason = ClassState.clampId(t.getString("reason"));
            e.recoveryUsed = t.getBoolean("recoveryUsed");
            e.legacyBagConverted = t.getBoolean("legacyBagConverted");
            ListTag slotList = t.getList("slots", Tag.TAG_COMPOUND);
            for (int i = 0; i < slotList.size() && i < 32; i++) {
                SlotReceipt r = SlotReceipt.fromNbt(slotList.getCompound(i));
                if (r != null) e.slots.put(r.slotId, r);
            }
            return e;
        }
    }

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();

    public GrantJournal() {}

    public static GrantJournal get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(GrantJournal::load, GrantJournal::new, DATA_NAME);
    }

    public static GrantJournal load(CompoundTag tag) {
        GrantJournal journal = new GrantJournal();
        ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Entry e = Entry.fromNbt(list.getCompound(i));
            if (e != null) journal.entries.put(e.playerId, e);
        }
        return journal;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("version", 1);
        ListTag list = new ListTag();
        for (Entry e : entries.values()) list.add(e.toNbt());
        tag.put("entries", list);
        return tag;
    }

    public Entry getOrCreate(UUID playerId) {
        return entries.computeIfAbsent(playerId, Entry::new);
    }

    @Nullable
    public Entry find(UUID playerId) {
        return entries.get(playerId);
    }

    public int size() {
        return entries.size();
    }

    /** Marks dirty and forces an overworld SavedData checkpoint before irreversible cross-save exposure. */
    public void checkpoint(MinecraftServer server) {
        setDirty();
        server.overworld().getDataStorage().save();
    }

    /**
     * Reconciles conservative union between persisted {@link ClassState} and this journal on login or
     * recovery. Settles any in-flight INTENDED slots proven present in the online player's inventory
     * via the {@code runicclasses:grant} tag, and marks unresolved ambiguous intents as {@code REVIEW}.
     */
    public boolean reconcilePlayer(ServerPlayer player, ClassState state) {
        Entry entry = entries.get(player.getUUID());
        if (entry == null) return false;
        boolean changed = false;

        // Conservative union of delivered masks
        int unionMask = state.deliveredMask | entry.deliveredMask;
        if (unionMask != state.deliveredMask) {
            state.deliveredMask = unionMask;
            changed = true;
        }
        if (unionMask != entry.deliveredMask) {
            entry.deliveredMask = unionMask;
            setDirty();
        }
        if (entry.sequence > state.grantSequence) {
            state.grantSequence = entry.sequence;
            changed = true;
        }
        if (entry.grantId != null && state.grantId == null) {
            state.grantId = entry.grantId;
            changed = true;
        }
        if (!entry.frozenClass.isEmpty() && state.owedClass.isEmpty() && state.starterBagClass.isEmpty()) {
            state.owedClass = entry.frozenClass;
            changed = true;
        }
        if (entry.legacyBagConverted && !state.legacyBagConverted) {
            state.legacyBagConverted = true;
            changed = true;
        }

        // Check for any INTENDED slot left open across an unclean shutdown
        boolean hasAmbiguous = false;
        for (SlotReceipt r : entry.slots.values()) {
            if (r.state == SlotState.INTENDED) {
                int found = countMatchingGrantItems(player, entry.grantId, r.slotId, entry.sequence);
                if (found >= r.intendedCount) {
                    r.committedCount = r.intendedCount;
                    r.state = SlotState.COMMITTED;
                    entry.deliveredMask |= r.bit;
                    state.deliveredMask |= r.bit;
                    setDirty();
                    changed = true;
                } else {
                    r.state = SlotState.AMBIGUOUS;
                    hasAmbiguous = true;
                    setDirty();
                }
            } else if (r.state == SlotState.AMBIGUOUS) {
                hasAmbiguous = true;
            }
        }

        if (hasAmbiguous) {
            entry.gearStatus = ClassState.GearStatus.REVIEW;
            entry.reason = "unresolved_intent_after_restart";
            state.gearStatus = ClassState.GearStatus.REVIEW;
            setDirty();
            return true;
        }

        // Promote more-settled status from journal -> state (never regress DONE/LEGACY/REVIEW back to UNSEEN)
        if (statusRank(entry.gearStatus) > statusRank(state.gearStatus)) {
            state.gearStatus = entry.gearStatus;
            changed = true;
        }
        if (suppliesRank(entry.suppliesStatus) > suppliesRank(state.suppliesStatus)) {
            state.suppliesStatus = entry.suppliesStatus;
            changed = true;
        }
        if (entry.gearStatus == ClassState.GearStatus.LEGACY || entry.suppliesStatus == ClassState.SuppliesStatus.LEGACY
                || entry.suppliesStatus == ClassState.SuppliesStatus.DONE) {
            if (!state.starterBagGranted) {
                state.starterBagGranted = true;
                if (state.starterBagClass.isEmpty() && !entry.frozenClass.isEmpty()) {
                    state.starterBagClass = entry.frozenClass;
                }
                changed = true;
            }
        }
        return changed;
    }

    private static int statusRank(ClassState.GearStatus s) {
        return switch (s) {
            case UNSEEN -> 0;
            case RESERVED -> 1;
            case PARTIAL -> 2;
            case SKIPPED -> 3;
            case DONE -> 4;
            case LEGACY -> 5;
            case REVIEW -> 6;
        };
    }

    private static int suppliesRank(ClassState.SuppliesStatus s) {
        return switch (s) {
            case UNSEEN -> 0;
            case RESERVED -> 1;
            case SKIPPED -> 2;
            case DONE -> 3;
            case LEGACY -> 4;
            case REVIEW -> 5;
        };
    }

    /** Counts items in the online player's own inventory/armor matching a recorded grant token. */
    public static int countMatchingGrantItems(ServerPlayer player, @Nullable UUID grantId, String slotId, int sequence) {
        if (grantId == null) return 0;
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (matchesGrantTag(st, grantId, slotId, sequence)) total += st.getCount();
        }
        for (EquipmentSlot eq : EquipmentSlot.values()) {
            if (eq.getType() != EquipmentSlot.Type.ARMOR) continue;
            ItemStack st = player.getItemBySlot(eq);
            // Armor slots are already included in getContainerSize() (indices 36..39), so don't double count.
        }
        return total;
    }

    public static boolean matchesGrantTag(ItemStack stack, UUID grantId, String slotId, int sequence) {
        if (stack.isEmpty()) return false;
        CompoundTag root = stack.getTag();
        if (root == null || !root.contains(NBT_GRANT_TAG, Tag.TAG_COMPOUND)) return false;
        CompoundTag g = root.getCompound(NBT_GRANT_TAG);
        return g.hasUUID("grantId")
                && grantId.equals(g.getUUID("grantId"))
                && slotId.equals(g.getString("slot"))
                && g.getInt("seq") == sequence;
    }

    public static void stampGrantTag(ItemStack stack, UUID grantId, String slotId, int sequence) {
        CompoundTag g = new CompoundTag();
        g.putUUID("grantId", grantId);
        g.putString("slot", slotId);
        g.putInt("seq", sequence);
        stack.getOrCreateTag().put(NBT_GRANT_TAG, g);
    }

    /** Simple confirmation token derived from player UUID and journal sequence for audited operator recovery. */
    public static String recoveryToken(UUID playerId, int sequence) {
        long h = playerId.getMostSignificantBits() ^ Long.rotateLeft(playerId.getLeastSignificantBits(), 13) ^ (sequence * 0x9E3779B97F4A7C15L);
        return String.format("%06x", (int) (h & 0xFFFFFF));
    }
}
