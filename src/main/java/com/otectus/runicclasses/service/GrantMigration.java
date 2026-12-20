package com.otectus.runicclasses.service;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.EssentialPlan;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import com.otectus.runicclasses.state.ClassState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Schema 1/2 -> Schema 3 starter grant migration and explicit one-time operator conversion for
 * legacy unopened Treasure Bags kit bags (§4 Migration).
 *
 * <p>Guarantees:
 * <ul>
 *   <li>Existing saves with {@code starterBagGranted=true} or a positive audited Silent Lib flag
 *       settle as {@code LEGACY} with zero automatic gear backfill or second provisions payout.</li>
 *   <li>A v2 {@code pendingBagClass} maps to {@code owedClass} for that same unpaid choice.</li>
 *   <li>An unknown future schema is quarantined as {@code REVIEW} and never mutated automatically.</li>
 *   <li>An operator may explicitly convert ONE unopened matching physical legacy kit bag per UUID
 *       into direct native essential equipment (removing the bag under a journal intent, with no
 *       second provisions payout).</li>
 * </ul>
 */
public final class GrantMigration {

    private GrantMigration() {}

    public static boolean migrateOnLogin(ServerPlayer player, ClassState state, GrantJournal journal) {
        boolean changed = false;

        // 1. Unknown future schema: quarantine as REVIEW and refuse automatic mutation.
        if (state.futureSchemaQuarantined) {
            if (state.gearStatus != ClassState.GearStatus.REVIEW) {
                state.gearStatus = ClassState.GearStatus.REVIEW;
                changed = true;
            }
            if (state.suppliesStatus != ClassState.SuppliesStatus.REVIEW) {
                state.suppliesStatus = ClassState.SuppliesStatus.REVIEW;
                changed = true;
            }
            GrantJournal.Entry entry = journal.getOrCreate(player.getUUID());
            entry.gearStatus = ClassState.GearStatus.REVIEW;
            entry.suppliesStatus = ClassState.SuppliesStatus.REVIEW;
            entry.reason = "future_schema_" + state.loadedSchemaVersion;
            journal.setDirty();
            return changed;
        }

        // 2. Prior Silent Lib universal bag or pre-Schema-3 spent bag -> LEGACY (no auto backfill)
        boolean priorSpent = state.starterBagGranted || StarterBagService.priorRecipient(player, state);
        if (priorSpent && state.gearStatus == ClassState.GearStatus.UNSEEN) {
            state.starterBagGranted = true;
            if (state.starterBagClass.isEmpty()) {
                state.starterBagClass = StarterBagService.priorRecipient(player, state)
                        ? StarterBagService.LEGACY
                        : state.firstClass;
            }
            state.gearStatus = ClassState.GearStatus.LEGACY;
            state.suppliesStatus = ClassState.SuppliesStatus.LEGACY;
            state.owedClass = "";
            state.pendingBagClass = "";
            GrantJournal.Entry entry = journal.getOrCreate(player.getUUID());
            if (entry.gearStatus == ClassState.GearStatus.UNSEEN) {
                entry.gearStatus = ClassState.GearStatus.LEGACY;
                entry.suppliesStatus = ClassState.SuppliesStatus.LEGACY;
                entry.frozenClass = state.starterBagClass;
                entry.reason = "migrated_legacy_receipt";
                journal.setDirty();
            }
            changed = true;
        }

        // 3. Schema 2 unpaid pendingBagClass -> Schema 3 owedClass
        if (!state.starterBagGranted && state.owedClass.isEmpty() && !state.pendingBagClass.isEmpty()) {
            state.owedClass = state.pendingBagClass;
            changed = true;
        }

        // 4. Reconcile conservative union with overworld GrantJournal
        changed |= journal.reconcilePlayer(player, state);
        return changed;
    }

    public record ConversionResult(boolean ok, String detail, int deliveredItems) {}

    /**
     * Explicit one-time operator conversion of a single physical unopened legacy kit bag
     * ({@code treasurebags:treasure_bag} with bag type {@code runicclasses:<slug>_kit}) into direct
     * native essential equipment. No second provisions payout.
     */
    public static ConversionResult convertLegacyBag(ServerPlayer player, ClassState state, String classSlug) {
        MinecraftServer server = player.getServer();
        if (server == null) return new ConversionResult(false, "server unavailable", 0);
        if (state.futureSchemaQuarantined || state.gearStatus == ClassState.GearStatus.REVIEW) {
            return new ConversionResult(false, "player receipt is quarantined for REVIEW", 0);
        }
        if (state.legacyBagConverted) {
            return new ConversionResult(false, "legacy bag conversion was already used for this player", 0);
        }
        if (state.gearStatus != ClassState.GearStatus.LEGACY) {
            return new ConversionResult(false, "player does not hold a LEGACY receipt (current status: " + state.gearStatus + ")", 0);
        }
        ResourceLocation classId = ClassIds.id(classSlug);
        if (StarterCatalog.byClass(classId) == null) {
            return new ConversionResult(false, "unknown class " + classSlug, 0);
        }
        ClassDefinition def = ClassDataManager.server().byId(classId);
        if (def == null) {
            return new ConversionResult(false, "no loaded class definition for " + classId, 0);
        }
        // Validate the legacy receipt matches the requested class (unless old Silent Lib 'legacy' marker)
        if (!state.starterBagClass.isEmpty()
                && !StarterBagService.LEGACY.equals(state.starterBagClass)
                && !classId.toString().equals(state.starterBagClass)) {
            return new ConversionResult(false, "legacy receipt is for " + state.starterBagClass + ", not " + classId, 0);
        }

        // Locate exactly one physical unopened matching Treasure Bags kit bag in main inventory
        String expectedBagType = ClassIds.MOD_ID + ":" + classSlug + "_kit";
        int bagSlot = findUnopenedKitBagSlot(player.getInventory(), expectedBagType);
        if (bagSlot < 0) {
            return new ConversionResult(false, "no unopened " + expectedBagType + " bag found in player's inventory", 0);
        }

        // Preflight essential plan BEFORE surrendering the physical bag
        EssentialPlan plan = EssentialPlan.build(classId, player);
        if (!plan.complete()) {
            return new ConversionResult(false, "essential plan blocked: " + String.join("; ", plan.blockers()), 0);
        }

        GrantJournal journal = GrantJournal.get(server);
        GrantJournal.Entry entry = journal.getOrCreate(player.getUUID());
        if (entry.legacyBagConverted) {
            state.legacyBagConverted = true;
            return new ConversionResult(false, "journal shows legacy bag conversion already completed", 0);
        }

        // Record intent & checkpoint before removing bag and delivering essentials
        entry.sequence++;
        UUID grantId = UUID.randomUUID();
        entry.grantId = grantId;
        entry.frozenClass = classId.toString();
        entry.reason = "legacy_bag_conversion";
        entry.legacyBagConverted = true;
        for (EssentialPlan.SlotItem item : plan.items()) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item.template().getItem());
            entry.slots.put(item.slotId(), new GrantJournal.SlotReceipt(
                    item.slotId(), item.bit(), itemId.toString(), item.count(), 0, GrantJournal.SlotState.INTENDED));
        }
        journal.checkpoint(server);

        // Surrender exactly one physical unopened bag
        ItemStack bagStack = player.getInventory().getItem(bagSlot);
        bagStack.shrink(1);
        if (bagStack.isEmpty()) player.getInventory().setItem(bagSlot, ItemStack.EMPTY);

        // Deliver direct native essentials (no supplies payout!)
        boolean autoEquip = RCServerConfig.get(RCServerConfig.AUTO_EQUIP_EMPTY, true);
        RCServerConfig.OverflowMode overflow = RCServerConfig.get(RCServerConfig.OVERFLOW_MODE, RCServerConfig.OverflowMode.SAFE_DROP);
        int deliveredCount = 0;
        state.grantSequence = entry.sequence;
        state.grantId = grantId;
        state.legacyBagConverted = true;
        state.remaining.clear();

        for (EssentialPlan.SlotItem item : plan.items()) {
            ItemStack copy = item.copyStack();
            GrantJournal.stampGrantTag(copy, grantId, item.slotId(), entry.sequence);
            DeliverySink.Outcome outcome = DeliverySink.deliver(
                    player, copy, item.equipSlot(), item.primaryWeapon(), autoEquip, overflow);
            deliveredCount += outcome.committedTotal();
            GrantJournal.SlotReceipt r = entry.slots.get(item.slotId());
            if (r != null) {
                r.committedCount = outcome.committedTotal();
                if (outcome.fullyCommitted()) {
                    r.state = GrantJournal.SlotState.COMMITTED;
                    entry.deliveredMask |= item.bit();
                    state.deliveredMask |= item.bit();
                } else {
                    r.state = GrantJournal.SlotState.PENDING_HOLD;
                    state.remaining.add(new ClassState.PendingSlot(
                            item.slotId(), item.bit(), outcome.remainder().save(new CompoundTag()), outcome.remainder().getCount()));
                }
            }
        }
        state.gearStatus = state.remaining.isEmpty() ? ClassState.GearStatus.DONE : ClassState.GearStatus.PARTIAL;
        entry.gearStatus = state.gearStatus;
        journal.checkpoint(server);
        player.inventoryMenu.broadcastChanges();

        RunicClasses.LOGGER.info("Converted legacy unopened bag {} for {} into {} direct starter item(s) (status={}).",
                expectedBagType, player.getGameProfile().getName(), deliveredCount, state.gearStatus);
        return new ConversionResult(true, "ok", deliveredCount);
    }

    /** Searches the player's main inventory for an unopened Treasure Bags bag of {@code expectedBagType}. */
    public static int findUnopenedKitBagSlot(Inventory inv, String expectedBagType) {
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack stack = inv.items.get(i);
            if (isUnopenedKitBag(stack, expectedBagType)) return i;
        }
        return -1;
    }

    public static boolean isUnopenedKitBag(ItemStack stack, String expectedBagType) {
        if (stack.isEmpty()) return false;
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!"treasurebags".equals(itemId.getNamespace()) || !"treasure_bag".equals(itemId.getPath())) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) return false;
        return expectedBagType.equals(tag.getString("BagType"))
                || expectedBagType.equals(tag.getString("bag_type"))
                || expectedBagType.equals(tag.getCompound("TreasureBags").getString("BagType"));
    }
}
