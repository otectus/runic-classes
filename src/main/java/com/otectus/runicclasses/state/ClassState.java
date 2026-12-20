package com.otectus.runicclasses.state;

import com.otectus.runicclasses.host.NativeProgress;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persisted per-player Runic Classes state (Schema 3).
 *
 * <p>Preserves all Schema 1 and Schema 2 fields for backward compatibility and external readers
 * (such as Runecraft Core's {@code JourneyCapture}). Schema 3 adds native selection and progression,
 * separated essential-gear and supplies lifecycle tracking, per-slot delivery bitmask, bounded
 * pending overflow remainders, pending starting perks, and persisted cooldown deadlines.
 */
public final class ClassState implements INBTSerializable<CompoundTag> {

    public static final int DATA_VERSION = 3;
    public static final int MAX_STUDIED_TYPES = 64;
    public static final int MAX_REMAINING_SLOTS = 16;
    public static final int MAX_COOLDOWN_ENTRIES = 128;
    public static final int MAX_ID_LENGTH = 128;

    public static final int BIT_WEAPON = 1 << 0;
    public static final int BIT_HEAD = 1 << 1;
    public static final int BIT_CHEST = 1 << 2;
    public static final int BIT_LEGS = 1 << 3;
    public static final int BIT_FEET = 1 << 4;
    public static final int BIT_AMMO = 1 << 5;
    public static final int MASK_CORE_FIVE = BIT_WEAPON | BIT_HEAD | BIT_CHEST | BIT_LEGS | BIT_FEET;
    public static final int MASK_RANGER_SIX = MASK_CORE_FIVE | BIT_AMMO;

    public enum GearStatus {
        UNSEEN, RESERVED, PARTIAL, DONE, SKIPPED, LEGACY, REVIEW;

        public static GearStatus fromOrdinalOrName(CompoundTag tag, String key, GearStatus fallback) {
            if (tag.contains(key, Tag.TAG_STRING)) {
                try {
                    return valueOf(tag.getString(key));
                } catch (IllegalArgumentException ignored) {
                    return fallback;
                }
            }
            return fallback;
        }
    }

    public enum SuppliesStatus {
        UNSEEN, RESERVED, DONE, SKIPPED, LEGACY, REVIEW;

        public static SuppliesStatus fromOrdinalOrName(CompoundTag tag, String key, SuppliesStatus fallback) {
            if (tag.contains(key, Tag.TAG_STRING)) {
                try {
                    return valueOf(tag.getString(key));
                } catch (IllegalArgumentException ignored) {
                    return fallback;
                }
            }
            return fallback;
        }
    }

    /** One unresolved starter slot remainder stored for bounded retry or owner claim. */
    public record PendingSlot(String slotId, int bit, CompoundTag stackTag, int count) {
        public CompoundTag toNbt() {
            CompoundTag t = new CompoundTag();
            t.putString("slotId", slotId);
            t.putInt("bit", bit);
            t.put("stack", stackTag.copy());
            t.putInt("count", Math.max(1, Math.min(256, count)));
            return t;
        }

        @Nullable
        public static PendingSlot fromNbt(CompoundTag t) {
            String sid = clampId(t.getString("slotId"));
            if (sid.isEmpty() || !t.contains("stack", Tag.TAG_COMPOUND)) return null;
            int bit = t.getInt("bit");
            int count = Math.max(1, Math.min(256, t.getInt("count")));
            CompoundTag stack = t.getCompound("stack").copy();
            return new PendingSlot(sid, bit, stack, count);
        }
    }

    // --- Schema 1/2 fields (kept public for compatibility) --------------------------------------

    /** Applied class id ({@code runicclasses:fighter}); empty when none (Classless or unchosen). */
    public String appliedClass = "";
    public String appliedPrimary = "";
    public String appliedSecondary = "";
    public int appliedStartLevel;
    public int appliedCapBonus;
    public int grantPrimary;
    public int grantSecondary;
    public final List<String> appliedPerks = new ArrayList<>();
    public final List<String> appliedPowers = new ArrayList<>();

    public String firstClass = "";
    /** Kept in sync with settled starter entitlement (read by external mods such as JourneyCapture). */
    public boolean starterBagGranted;
    public String starterBagClass = "";
    public String pendingBagClass = "";
    public boolean legacyAudited;
    public boolean legacyRecipient;
    public long lastRepickGameTime = Long.MIN_VALUE;
    public final LinkedHashSet<String> studiedTypes = new LinkedHashSet<>();

    // --- Schema 3 fields ------------------------------------------------------------------------

    public int loadedSchemaVersion = DATA_VERSION;
    public boolean futureSchemaQuarantined;
    /** Authoritative chosen origin/class id in native selection mode, or mirrored from Origins. */
    public String selectedId = "";
    /** Host that recorded the active selection ({@code origins}, {@code native}, or empty). */
    public String selectionHost = "";
    /** Incremented on every class change, reset, or host transition; invalidates deferred callbacks. */
    public long selectionEpoch;

    public int starterSchema = DATA_VERSION;
    public int grantSequence;
    public String owedClass = "";
    @Nullable
    public UUID grantId;
    public GearStatus gearStatus = GearStatus.UNSEEN;
    public int deliveredMask;
    public SuppliesStatus suppliesStatus = SuppliesStatus.UNSEEN;
    public final List<PendingSlot> remaining = new ArrayList<>();

    /** Starting perks that could not be enabled yet (e.g., perk cap) and should retry without overriding toggles. */
    public final Set<String> pendingStartingPerks = new LinkedHashSet<>();
    /** Standalone Forge progression track (dormant when Runic Skills is installed). */
    public final NativeProgress nativeProgress = new NativeProgress();
    /** Persisted server game-time cooldown deadlines keyed by full perk/power path. */
    public final Map<String, Long> cooldownUntil = new LinkedHashMap<>();
    /** Monotonic revision bumped whenever synchronized presentation state changes. */
    public int stateRevision;
    /** Whether a legacy unopened Treasure Bags bag conversion was already performed for this player. */
    public boolean legacyBagConverted;

    public boolean hasAppliedClass() {
        return !this.appliedClass.isEmpty();
    }

    public String appliedPath() {
        int colon = this.appliedClass.indexOf(':');
        return colon < 0 ? this.appliedClass : this.appliedClass.substring(colon + 1);
    }

    public int freeLevels() {
        return Math.max(0, this.grantPrimary) + Math.max(0, this.grantSecondary);
    }

    public void clearApplied() {
        this.appliedClass = "";
        this.appliedPrimary = "";
        this.appliedSecondary = "";
        this.appliedStartLevel = 0;
        this.appliedCapBonus = 0;
        this.grantPrimary = 0;
        this.grantSecondary = 0;
        this.appliedPerks.clear();
        this.appliedPowers.clear();
        this.pendingStartingPerks.clear();
    }

    public void bumpRevision() {
        this.stateRevision++;
    }

    public void rememberStudied(String entityTypeId) {
        String clean = clampId(entityTypeId);
        if (clean.isEmpty()) return;
        if (this.studiedTypes.remove(clean)) {
            this.studiedTypes.add(clean);
            return;
        }
        this.studiedTypes.add(clean);
        while (this.studiedTypes.size() > MAX_STUDIED_TYPES) {
            this.studiedTypes.remove(this.studiedTypes.iterator().next());
        }
    }

    public void setCooldownUntil(String key, long deadlineTick) {
        String clean = clampId(key);
        if (clean.isEmpty() || deadlineTick <= 0) return;
        cooldownUntil.put(clean, deadlineTick);
        while (cooldownUntil.size() > MAX_COOLDOWN_ENTRIES) {
            cooldownUntil.remove(cooldownUntil.keySet().iterator().next());
        }
    }

    public long cooldownDeadline(String key) {
        return cooldownUntil.getOrDefault(key, 0L);
    }

    public void pruneExpiredCooldowns(long now) {
        cooldownUntil.values().removeIf(until -> until <= now);
    }

    public boolean hasPendingRemaining() {
        return !remaining.isEmpty();
    }

    public void copyFrom(ClassState other) {
        deserializeNBT(other.serializeNBT());
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = serializeBase();
        // Server-only overflow remainders and journal metadata.
        ListTag remList = new ListTag();
        for (int i = 0; i < remaining.size() && i < MAX_REMAINING_SLOTS; i++) {
            remList.add(remaining.get(i).toNbt());
        }
        tag.put("remaining", remList);
        if (grantId != null) tag.putUUID("grantId", grantId);
        tag.putInt("grantSequence", Math.max(0, grantSequence));
        tag.putBoolean("legacyBagConverted", legacyBagConverted);
        return tag;
    }

    /** Bounded presentation-only snapshot for client synchronization (omits server-only stack NBT). */
    public CompoundTag serializeClientNBT() {
        CompoundTag tag = serializeBase();
        tag.putInt("remainingCount", remaining.size());
        return tag;
    }

    private CompoundTag serializeBase() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("dataVersion", Math.max(DATA_VERSION, loadedSchemaVersion));
        tag.putString("appliedClass", this.appliedClass);
        tag.putString("appliedPrimary", this.appliedPrimary);
        tag.putString("appliedSecondary", this.appliedSecondary);
        tag.putInt("appliedStartLevel", this.appliedStartLevel);
        tag.putInt("appliedCapBonus", this.appliedCapBonus);
        tag.putInt("grantPrimary", this.grantPrimary);
        tag.putInt("grantSecondary", this.grantSecondary);
        tag.put("appliedPerks", strings(this.appliedPerks));
        tag.put("appliedPowers", strings(this.appliedPowers));
        tag.putString("firstClass", this.firstClass);
        tag.putBoolean("starterBagGranted", this.starterBagGranted);
        tag.putString("starterBagClass", this.starterBagClass);
        tag.putString("pendingBagClass", this.pendingBagClass);
        tag.putBoolean("legacyAudited", this.legacyAudited);
        tag.putBoolean("legacyRecipient", this.legacyRecipient);
        tag.putLong("lastRepickGameTime", this.lastRepickGameTime);
        tag.put("studiedTypes", strings(this.studiedTypes));

        // Schema 3
        tag.putString("selectedId", this.selectedId);
        tag.putString("selectionHost", this.selectionHost);
        tag.putLong("selectionEpoch", this.selectionEpoch);
        tag.putInt("starterSchema", this.starterSchema);
        tag.putString("owedClass", this.owedClass);
        tag.putString("gearStatus", this.gearStatus.name());
        tag.putInt("deliveredMask", this.deliveredMask);
        tag.putString("suppliesStatus", this.suppliesStatus.name());
        tag.put("pendingStartingPerks", strings(this.pendingStartingPerks));
        tag.put("nativeProgress", this.nativeProgress.serializeNBT());
        CompoundTag cds = new CompoundTag();
        int count = 0;
        for (Map.Entry<String, Long> e : cooldownUntil.entrySet()) {
            if (count++ >= MAX_COOLDOWN_ENTRIES) break;
            if (e.getValue() != null && e.getValue() > 0) cds.putLong(e.getKey(), e.getValue());
        }
        tag.put("cooldownUntil", cds);
        tag.putInt("stateRevision", this.stateRevision);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        int version = tag.contains("dataVersion", Tag.TAG_INT) ? tag.getInt("dataVersion") : 1;
        this.loadedSchemaVersion = Math.max(1, version);
        this.futureSchemaQuarantined = version > DATA_VERSION;

        this.appliedClass = clampId(tag.getString("appliedClass"));
        this.appliedPrimary = clampId(tag.getString("appliedPrimary"));
        this.appliedSecondary = clampId(tag.getString("appliedSecondary"));
        this.appliedStartLevel = Math.max(0, Math.min(256, tag.getInt("appliedStartLevel")));
        this.appliedCapBonus = Math.max(0, Math.min(256, tag.getInt("appliedCapBonus")));
        this.grantPrimary = Math.max(0, Math.min(256, tag.getInt("grantPrimary")));
        this.grantSecondary = Math.max(0, Math.min(256, tag.getInt("grantSecondary")));
        readStrings(tag, "appliedPerks", this.appliedPerks, 64);
        readStrings(tag, "appliedPowers", this.appliedPowers, 32);
        this.firstClass = clampId(tag.getString("firstClass"));
        this.starterBagGranted = tag.getBoolean("starterBagGranted");
        this.starterBagClass = clampId(tag.getString("starterBagClass"));
        this.pendingBagClass = clampId(tag.getString("pendingBagClass"));
        this.legacyAudited = tag.getBoolean("legacyAudited");
        this.legacyRecipient = tag.getBoolean("legacyRecipient");
        this.lastRepickGameTime = tag.contains("lastRepickGameTime", Tag.TAG_LONG)
                ? tag.getLong("lastRepickGameTime") : Long.MIN_VALUE;

        List<String> studied = new ArrayList<>();
        readStrings(tag, "studiedTypes", studied, MAX_STUDIED_TYPES);
        this.studiedTypes.clear();
        for (String id : studied) rememberStudied(id);

        this.selectedId = clampId(tag.getString("selectedId"));
        this.selectionHost = clampId(tag.getString("selectionHost"));
        this.selectionEpoch = Math.max(0L, tag.getLong("selectionEpoch"));
        this.starterSchema = tag.contains("starterSchema", Tag.TAG_INT) ? tag.getInt("starterSchema") : version;
        this.grantSequence = Math.max(0, tag.getInt("grantSequence"));
        this.owedClass = clampId(tag.getString("owedClass"));
        this.grantId = tag.hasUUID("grantId") ? tag.getUUID("grantId") : null;
        this.deliveredMask = tag.getInt("deliveredMask") & 0x3F;
        this.legacyBagConverted = tag.getBoolean("legacyBagConverted");
        this.stateRevision = Math.max(0, tag.getInt("stateRevision"));

        if (this.futureSchemaQuarantined) {
            this.gearStatus = GearStatus.REVIEW;
            this.suppliesStatus = SuppliesStatus.REVIEW;
        } else if (version < 3 && !tag.contains("gearStatus", Tag.TAG_STRING)) {
            // Migrate Schema 1 / Schema 2 safely without creating a second grant or automatic gear backfill.
            if (this.starterBagGranted) {
                this.gearStatus = GearStatus.LEGACY;
                this.suppliesStatus = SuppliesStatus.LEGACY;
                if (this.owedClass.isEmpty() && !this.starterBagClass.isEmpty() && !"legacy".equals(this.starterBagClass)) {
                    this.owedClass = this.starterBagClass;
                }
            } else if (!this.pendingBagClass.isEmpty()) {
                this.owedClass = this.pendingBagClass;
                this.gearStatus = GearStatus.UNSEEN;
                this.suppliesStatus = SuppliesStatus.UNSEEN;
            } else {
                this.gearStatus = GearStatus.UNSEEN;
                this.suppliesStatus = SuppliesStatus.UNSEEN;
            }
        } else {
            this.gearStatus = GearStatus.fromOrdinalOrName(tag, "gearStatus", GearStatus.UNSEEN);
            this.suppliesStatus = SuppliesStatus.fromOrdinalOrName(tag, "suppliesStatus", SuppliesStatus.UNSEEN);
        }

        this.remaining.clear();
        if (tag.contains("remaining", Tag.TAG_LIST)) {
            ListTag remList = tag.getList("remaining", Tag.TAG_COMPOUND);
            for (int i = 0; i < remList.size() && i < MAX_REMAINING_SLOTS; i++) {
                PendingSlot slot = PendingSlot.fromNbt(remList.getCompound(i));
                if (slot != null) this.remaining.add(slot);
            }
        }

        readStrings(tag, "pendingStartingPerks", this.pendingStartingPerks, 16);

        if (tag.contains("nativeProgress", Tag.TAG_COMPOUND)) {
            this.nativeProgress.deserializeNBT(tag.getCompound("nativeProgress"));
        } else {
            this.nativeProgress.deserializeNBT(new CompoundTag());
        }

        this.cooldownUntil.clear();
        if (tag.contains("cooldownUntil", Tag.TAG_COMPOUND)) {
            CompoundTag cds = tag.getCompound("cooldownUntil");
            int count = 0;
            for (String key : cds.getAllKeys()) {
                if (count++ >= MAX_COOLDOWN_ENTRIES) break;
                String clean = clampId(key);
                long until = cds.getLong(key);
                if (!clean.isEmpty() && until > 0) this.cooldownUntil.put(clean, until);
            }
        }
    }

    public static String clampId(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) return "";
        return raw.length() > MAX_ID_LENGTH ? raw.substring(0, MAX_ID_LENGTH) : raw;
    }

    private static ListTag strings(Iterable<String> values) {
        ListTag list = new ListTag();
        for (String value : values) list.add(StringTag.valueOf(value));
        return list;
    }

    private static void readStrings(CompoundTag tag, String key, Collection<String> into, int limit) {
        into.clear();
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size() && i < limit; i++) {
            String s = clampId(list.getString(i));
            if (!s.isEmpty()) into.add(s);
        }
    }
}
