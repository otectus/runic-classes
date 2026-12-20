package com.otectus.runicclasses.service;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.equipment.EssentialPlan;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.SupplyPlan;
import com.otectus.runicclasses.state.ClassState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single serialized server-authoritative starter grant coordinator (§4 Delivery, anti-duplication
 * and migration).
 *
 * <p>Enforces the invariant: at most one authoritative starter entitlement per real player UUID per
 * save. Separates essential 5-piece starter gear (direct delivery only) from optional provisions/bags
 * (validated via {@link SupplyPlan}). Uses per-UUID re-entry fencing and overworld {@link GrantJournal}
 * checkpoints before irreversible cross-save exposure.
 */
public final class StarterGrantService {

    private record BlockedAttempt(int classRevision, int loadoutRevision, String owedClass, String reason) {
        boolean stillCurrent(int classes, int loadouts, String owed) {
            return classRevision == classes && loadoutRevision == loadouts && owedClass.equals(owed);
        }
    }

    private static final Set<UUID> IN_FLIGHT = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, BlockedAttempt> BLOCKED = new ConcurrentHashMap<>();

    private StarterGrantService() {}

    /**
     * Main entry called from server class reconciliation, login, respawn, and reload.
     * Returns {@code true} if {@link ClassState} mutated and should be synchronized.
     */
    public static boolean process(ServerPlayer player, ClassState state, @Nullable ClassDefinition current) {
        if (!isEligibleRecipient(player)) return false;
        UUID uuid = player.getUUID();
        if (!IN_FLIGHT.add(uuid)) return false;
        try {
            MinecraftServer server = player.getServer();
            if (server == null) return false;
            GrantJournal journal = GrantJournal.get(server);
            boolean changed = GrantMigration.migrateOnLogin(player, state, journal);

            // Quarantine unknown future schemas and unresolved crash reviews
            if (state.futureSchemaQuarantined || state.gearStatus == ClassState.GearStatus.REVIEW) {
                return changed;
            }

            // Capture first eligible owed choice ONCE (never silently replace delayed A with B)
            if (current != null && state.firstClass.isEmpty()) {
                state.firstClass = current.id().toString();
                changed = true;
            }
            if (state.owedClass.isEmpty()
                    && state.gearStatus == ClassState.GearStatus.UNSEEN
                    && state.suppliesStatus == ClassState.SuppliesStatus.UNSEEN
                    && !state.starterBagGranted) {
                if (current == null) return changed;
                if (current.isClassless()
                        && !RCServerConfig.get(RCServerConfig.CLASSLESS_GETS_UNIVERSAL_BAG, true)) {
                    return changed;
                }
                state.owedClass = current.id().toString();
                state.pendingBagClass = state.owedClass;
                changed = true;
            }

            // Retry any held overflow remainders on login/readiness automatically if space opened up
            if (state.gearStatus == ClassState.GearStatus.PARTIAL && state.hasPendingRemaining()) {
                ClaimResult autoClaim = claimPendingInternal(player, state, journal, true);
                if (autoClaim.claimed() > 0) changed = true;
            }

            String owed = state.owedClass;
            if (owed.isEmpty()) return changed;
            ResourceLocation owedId = ResourceLocation.tryParse(owed);
            ClassDefinition owedDef = owedId == null ? null : ClassDataManager.server().byId(owedId);
            if (owedDef == null) return changed;

            // 1. Direct essential starter equipment path (independent of supplies)
            changed |= processEssentials(player, state, journal, owedDef);

            // 2. Provisions / supplies path (independent of essentials)
            changed |= processSupplies(player, state, journal, owedDef);

            // Keep legacy boolean field synchronized for external readers (JourneyCapture)
            boolean gearSettled = state.gearStatus == ClassState.GearStatus.DONE
                    || state.gearStatus == ClassState.GearStatus.SKIPPED
                    || state.gearStatus == ClassState.GearStatus.LEGACY;
            boolean suppliesSettled = state.suppliesStatus == ClassState.SuppliesStatus.DONE
                    || state.suppliesStatus == ClassState.SuppliesStatus.SKIPPED
                    || state.suppliesStatus == ClassState.SuppliesStatus.LEGACY;
            if (gearSettled && suppliesSettled && !state.starterBagGranted) {
                state.starterBagGranted = true;
                if (state.starterBagClass.isEmpty()) state.starterBagClass = owedDef.id().toString();
                state.pendingBagClass = "";
                changed = true;
            }
            return changed;
        } finally {
            IN_FLIGHT.remove(uuid);
        }
    }

    private static boolean processEssentials(ServerPlayer player, ClassState state, GrantJournal journal, ClassDefinition owedDef) {
        if (state.gearStatus == ClassState.GearStatus.DONE
                || state.gearStatus == ClassState.GearStatus.PARTIAL
                || state.gearStatus == ClassState.GearStatus.SKIPPED
                || state.gearStatus == ClassState.GearStatus.LEGACY
                || state.gearStatus == ClassState.GearStatus.REVIEW) {
            return false;
        }

        if (!RCServerConfig.get(RCServerConfig.STARTER_EQUIPMENT_ENABLED, true)) {
            state.gearStatus = ClassState.GearStatus.SKIPPED;
            GrantJournal.Entry entry = journal.getOrCreate(player.getUUID());
            entry.frozenClass = owedDef.id().toString();
            entry.gearStatus = ClassState.GearStatus.SKIPPED;
            entry.reason = "disabled_by_config";
            journal.setDirty();
            return true;
        }

        int classRev = ClassDataManager.server().revision();
        int loadoutRev = LoadoutManager.snapshot().revision();
        BlockedAttempt prev = BLOCKED.get(player.getUUID());
        if (prev != null && prev.stillCurrent(classRev, loadoutRev, owedDef.id().toString())) {
            return false;
        }

        EssentialPlan plan = EssentialPlan.build(owedDef.id(), player);
        if (!plan.complete()) {
            String reason = String.join("; ", plan.blockers());
            BLOCKED.put(player.getUUID(), new BlockedAttempt(classRev, loadoutRev, owedDef.id().toString(), reason));
            RunicClasses.LOGGER.warn("Deferred essential starter gear for {} ({}): {}. Entitlement remains pending until reload/login.",
                    player.getGameProfile().getName(), owedDef.id(), reason);
            return false;
        }
        BLOCKED.remove(player.getUUID());

        MinecraftServer server = player.getServer();
        if (server == null) return false;

        // Reserve in GrantJournal and flush durable checkpoint BEFORE physical delivery
        GrantJournal.Entry entry = journal.getOrCreate(player.getUUID());
        entry.sequence++;
        UUID grantId = UUID.randomUUID();
        entry.grantId = grantId;
        entry.frozenClass = owedDef.id().toString();
        entry.gearStatus = ClassState.GearStatus.RESERVED;
        entry.reason = "initial_grant";
        for (EssentialPlan.SlotItem item : plan.items()) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item.template().getItem());
            entry.slots.put(item.slotId(), new GrantJournal.SlotReceipt(
                    item.slotId(), item.bit(), itemId.toString(), item.count(), 0, GrantJournal.SlotState.INTENDED));
        }
        journal.checkpoint(server);

        state.grantSequence = entry.sequence;
        state.grantId = grantId;
        state.gearStatus = ClassState.GearStatus.RESERVED;

        boolean autoEquip = RCServerConfig.get(RCServerConfig.AUTO_EQUIP_EMPTY, true);
        RCServerConfig.OverflowMode overflow = RCServerConfig.get(RCServerConfig.OVERFLOW_MODE, RCServerConfig.OverflowMode.SAFE_DROP);

        int storedTotal = 0;
        int droppedTotal = 0;
        int pendingTotal = 0;
        state.remaining.clear();

        for (EssentialPlan.SlotItem item : plan.items()) {
            if ((state.deliveredMask & item.bit()) != 0) continue;
            ItemStack copy = item.copyStack();
            GrantJournal.stampGrantTag(copy, grantId, item.slotId(), entry.sequence);
            DeliverySink.Outcome out = DeliverySink.deliver(
                    player, copy, item.equipSlot(), item.primaryWeapon(), autoEquip, overflow);
            storedTotal += out.equippedOrStored();
            droppedTotal += out.dropped();
            GrantJournal.SlotReceipt receipt = entry.slots.get(item.slotId());
            if (receipt != null) {
                receipt.committedCount = out.committedTotal();
                if (out.fullyCommitted()) {
                    receipt.state = GrantJournal.SlotState.COMMITTED;
                    state.deliveredMask |= item.bit();
                    entry.deliveredMask |= item.bit();
                } else {
                    receipt.state = GrantJournal.SlotState.PENDING_HOLD;
                    pendingTotal += out.remainder().getCount();
                    if (state.remaining.size() < ClassState.MAX_REMAINING_SLOTS) {
                        state.remaining.add(new ClassState.PendingSlot(
                                item.slotId(), item.bit(), out.remainder().save(new CompoundTag()), out.remainder().getCount()));
                    }
                }
            }
        }

        state.gearStatus = state.remaining.isEmpty() ? ClassState.GearStatus.DONE : ClassState.GearStatus.PARTIAL;
        entry.gearStatus = state.gearStatus;
        journal.checkpoint(server);
        player.inventoryMenu.broadcastChanges();
        playPickupSound(player);

        Component className = Component.translatable("origin." + owedDef.id().getNamespace() + "." + owedDef.id().getPath() + ".name");
        player.displayClientMessage(Component.translatable("message.runicclasses.grant.delivered",
                className, storedTotal, droppedTotal, pendingTotal), false);
        if (pendingTotal > 0) {
            player.displayClientMessage(Component.translatable("message.runicclasses.grant.pending_hint"), false);
        }
        RunicClasses.LOGGER.info("Delivered {} starter essentials for {} (stored={}, dropped={}, pending={}, mask=0x{}).",
                owedDef.id(), player.getGameProfile().getName(), storedTotal, droppedTotal, pendingTotal,
                Integer.toHexString(state.deliveredMask));
        return true;
    }

    private static boolean processSupplies(ServerPlayer player, ClassState state, GrantJournal journal, ClassDefinition owedDef) {
        if (state.suppliesStatus == ClassState.SuppliesStatus.DONE
                || state.suppliesStatus == ClassState.SuppliesStatus.SKIPPED
                || state.suppliesStatus == ClassState.SuppliesStatus.LEGACY
                || state.suppliesStatus == ClassState.SuppliesStatus.REVIEW) {
            return false;
        }
        if (!RCServerConfig.get(RCServerConfig.STARTER_BAG_ENABLED, true)) {
            state.suppliesStatus = ClassState.SuppliesStatus.SKIPPED;
            GrantJournal.Entry entry = journal.getOrCreate(player.getUUID());
            entry.suppliesStatus = ClassState.SuppliesStatus.SKIPPED;
            journal.setDirty();
            return true;
        }
        MinecraftServer server = player.getServer();
        if (server == null) return false;

        SupplyPlan supplyPlan = SupplyPlan.validate(server, owedDef);
        if (!supplyPlan.valid()) {
            RunicClasses.LOGGER.warn("Rejected supply plan for {} ({}): {}. Essentials remain unaffected; supplies stay owed.",
                    player.getGameProfile().getName(), owedDef.id(), supplyPlan.problem());
            return false;
        }

        boolean delivered = StarterBagService.deliverSuppliesOnce(player, state, owedDef);
        if (!delivered) return false;

        state.suppliesStatus = ClassState.SuppliesStatus.DONE;
        GrantJournal.Entry entry = journal.getOrCreate(player.getUUID());
        entry.frozenClass = owedDef.id().toString();
        entry.suppliesStatus = ClassState.SuppliesStatus.DONE;
        journal.setDirty();
        return true;
    }

    public record ClaimResult(int claimed, int stillPending) {}

    /** Owner-only `/runicclasses equipment claim`: delivers pending overflow items into freed inventory. */
    public static ClaimResult claimPending(ServerPlayer player, ClassState state) {
        MinecraftServer server = player.getServer();
        if (server == null || !isEligibleRecipient(player)) return new ClaimResult(0, state.remaining.size());
        UUID uuid = player.getUUID();
        if (!IN_FLIGHT.add(uuid)) return new ClaimResult(0, state.remaining.size());
        try {
            return claimPendingInternal(player, state, GrantJournal.get(server), false);
        } finally {
            IN_FLIGHT.remove(uuid);
        }
    }

    private static ClaimResult claimPendingInternal(ServerPlayer player, ClassState state, GrantJournal journal, boolean quiet) {
        if (state.remaining.isEmpty()) return new ClaimResult(0, 0);
        boolean autoEquip = RCServerConfig.get(RCServerConfig.AUTO_EQUIP_EMPTY, true);
        int claimed = 0;
        List<ClassState.PendingSlot> nextRemaining = new ArrayList<>();
        GrantJournal.Entry entry = journal.getOrCreate(player.getUUID());

        for (ClassState.PendingSlot pending : state.remaining) {
            ItemStack stack = ItemStack.of(pending.stackTag());
            if (stack.isEmpty()) continue;
            stack.setCount(Math.max(1, pending.count()));
            EquipmentSlot armorSlot = armorSlotForBit(pending.bit());
            boolean primary = pending.bit() == ClassState.BIT_WEAPON;
            // Claim always inserts into inventory/empty armor (never re-drops on floor)
            DeliverySink.Outcome out = DeliverySink.deliver(
                    player, stack, armorSlot, primary, autoEquip, RCServerConfig.OverflowMode.HOLD);
            claimed += out.committedTotal();
            if (out.fullyCommitted()) {
                state.deliveredMask |= pending.bit();
                entry.deliveredMask |= pending.bit();
                GrantJournal.SlotReceipt r = entry.slots.get(pending.slotId());
                if (r != null) {
                    r.committedCount = r.intendedCount;
                    r.state = GrantJournal.SlotState.COMMITTED;
                }
            } else {
                nextRemaining.add(new ClassState.PendingSlot(
                        pending.slotId(), pending.bit(), out.remainder().save(new CompoundTag()), out.remainder().getCount()));
            }
        }
        state.remaining.clear();
        state.remaining.addAll(nextRemaining);
        if (state.remaining.isEmpty() && state.gearStatus == ClassState.GearStatus.PARTIAL) {
            state.gearStatus = ClassState.GearStatus.DONE;
            entry.gearStatus = ClassState.GearStatus.DONE;
        }
        if (claimed > 0) {
            MinecraftServer server = player.getServer();
            if (server != null) journal.checkpoint(server);
            player.inventoryMenu.broadcastChanges();
            if (!quiet) playPickupSound(player);
        }
        return new ClaimResult(claimed, state.remaining.size());
    }

    public record RecoveryResult(boolean ok, String detail, int slotsIssued) {}

    /**
     * Level-3 audited operator recovery reissue ({@code starterEquipment.policy=ADMIN_RECOVERY}).
     * Permits at most ONE audited reissue per UUID after the first grant, bound to the original class,
     * sequence CAS, confirmation token, explicit lost-slot list, and logged reason. Never grants supplies.
     */
    public static RecoveryResult recover(
            ServerPlayer target,
            ClassState state,
            int expectedSequence,
            String token,
            String slotsCsv,
            String reason
    ) {
        if (RCServerConfig.get(RCServerConfig.GRANT_POLICY, RCServerConfig.GrantPolicy.ONCE)
                != RCServerConfig.GrantPolicy.ADMIN_RECOVERY) {
            return new RecoveryResult(false, "starterEquipment.policy is not ADMIN_RECOVERY", 0);
        }
        MinecraftServer server = target.getServer();
        if (server == null) return new RecoveryResult(false, "server unavailable", 0);
        if (!isEligibleRecipient(target)) return new RecoveryResult(false, "target is dead, spectator, or not a real player", 0);

        GrantJournal journal = GrantJournal.get(server);
        GrantJournal.Entry entry = journal.find(target.getUUID());
        if (entry == null || entry.frozenClass.isEmpty()) {
            return new RecoveryResult(false, "no prior starter grant journal entry exists for this player", 0);
        }
        if (entry.recoveryUsed) {
            return new RecoveryResult(false, "audited ADMIN_RECOVERY reissue was already used once for this UUID", 0);
        }
        if (entry.sequence != expectedSequence) {
            return new RecoveryResult(false, "sequence mismatch (expected " + entry.sequence + ", got " + expectedSequence + ")", 0);
        }
        String expectedToken = GrantJournal.recoveryToken(target.getUUID(), entry.sequence);
        if (!expectedToken.equalsIgnoreCase(token.trim())) {
            return new RecoveryResult(false, "invalid confirmation token (expected " + expectedToken + ")", 0);
        }

        Set<Integer> requestedBits = parseSlotBits(slotsCsv);
        if (requestedBits.isEmpty()) {
            return new RecoveryResult(false, "no valid slot names provided (use weapon,head,chest,legs,feet,ammo)", 0);
        }

        ResourceLocation classId = ResourceLocation.tryParse(entry.frozenClass);
        if (classId == null) return new RecoveryResult(false, "invalid frozen class " + entry.frozenClass, 0);
        EssentialPlan plan = EssentialPlan.build(classId, target);
        if (!plan.complete()) {
            return new RecoveryResult(false, "essential plan blocked: " + String.join("; ", plan.blockers()), 0);
        }

        entry.sequence++;
        UUID recoveryGrantId = UUID.randomUUID();
        entry.grantId = recoveryGrantId;
        entry.recoveryUsed = true;
        entry.reason = "admin_recovery:" + ClassState.clampId(reason);
        journal.checkpoint(server);

        boolean autoEquip = RCServerConfig.get(RCServerConfig.AUTO_EQUIP_EMPTY, true);
        RCServerConfig.OverflowMode overflow = RCServerConfig.get(RCServerConfig.OVERFLOW_MODE, RCServerConfig.OverflowMode.SAFE_DROP);
        int issued = 0;

        for (EssentialPlan.SlotItem item : plan.items()) {
            if (!requestedBits.contains(item.bit())) continue;
            ItemStack copy = item.copyStack();
            GrantJournal.stampGrantTag(copy, recoveryGrantId, item.slotId(), entry.sequence);
            DeliverySink.Outcome out = DeliverySink.deliver(
                    target, copy, item.equipSlot(), item.primaryWeapon(), autoEquip, overflow);
            issued++;
            if (!out.fullyCommitted() && state.remaining.size() < ClassState.MAX_REMAINING_SLOTS) {
                state.remaining.add(new ClassState.PendingSlot(
                        item.slotId(), item.bit(), out.remainder().save(new CompoundTag()), out.remainder().getCount()));
            }
        }
        state.grantSequence = entry.sequence;
        state.gearStatus = state.remaining.isEmpty() ? ClassState.GearStatus.DONE : ClassState.GearStatus.PARTIAL;
        entry.gearStatus = state.gearStatus;
        journal.checkpoint(server);
        target.inventoryMenu.broadcastChanges();
        playPickupSound(target);

        RunicClasses.LOGGER.warn("ADMIN_RECOVERY issued {} slot(s) of {} for {} (uuid={}, seq={}, reason={}).",
                issued, classId, target.getGameProfile().getName(), target.getUUID(), entry.sequence, reason);
        return new RecoveryResult(true, "ok", issued);
    }

    private static Set<Integer> parseSlotBits(String csv) {
        Set<Integer> bits = new LinkedHashSet<>();
        for (String part : csv.split(",")) {
            int bit = EssentialPlan.bitForSlotName(part.trim().toLowerCase());
            if (bit != 0) bits.add(bit);
        }
        return bits;
    }

    @Nullable
    private static EquipmentSlot armorSlotForBit(int bit) {
        return switch (bit) {
            case ClassState.BIT_HEAD -> EquipmentSlot.HEAD;
            case ClassState.BIT_CHEST -> EquipmentSlot.CHEST;
            case ClassState.BIT_LEGS -> EquipmentSlot.LEGS;
            case ClassState.BIT_FEET -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    public static boolean isEligibleRecipient(ServerPlayer player) {
        if (player == null || player instanceof FakePlayer) return false;
        if (!player.isAlive() || player.isSpectator() || player.isRemoved()) return false;
        return player.serverLevel() != null;
    }

    private static void playPickupSound(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY() + 0.5, player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
                0.2F, ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
    }

    public static void forget(UUID playerId) {
        BLOCKED.remove(playerId);
    }

    @Nullable
    public static String lastBlockedReason(UUID playerId) {
        BlockedAttempt b = BLOCKED.get(playerId);
        return b == null ? null : b.reason();
    }

    public static void clearAll() {
        IN_FLIGHT.clear();
        BLOCKED.clear();
    }
}
