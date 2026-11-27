package com.otectus.runicclasses.service;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.equipment.EquipmentNotices;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.integration.treasurebags.TreasureBagsBridge;
import com.otectus.runicclasses.state.ClassState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootDataId;
import net.minecraft.world.level.storage.loot.LootDataManager;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The one-time starter kit (docs/plan.md 2.9, docs/equipment.md).
 *
 * <p>Treasure Bags' universal spawn bag is granted by Silent Lib at {@code PlayerLoggedInEvent}, before
 * heritage, race or class exist, so a class kit cannot be chosen there. The grant happens at the first
 * confirmed, eligible class: any class, or Classless when {@code classlessGetsUniversalBag} is on.
 *
 * <p>Both paths that hand out a kit, that first confirmation and {@code /runicclasses bag give}, go
 * through {@link #deliver}, and both record a grant only when it returns a delivery: a usable Treasure
 * Bags bag, or the class loot table's own stacks. A kit that cannot be delivered (its table missing or
 * rejected, rolling nothing, or throwing) stays owed for the class first qualified for
 * ({@link ClassState#pendingBagClass}). The failed attempt is remembered with the data it was made
 * against, and the next attempt waits until that data changes ({@code /reload}) or the player logs in
 * again, so a broken table costs one roll, one log line and one message, not one every ten ticks.
 *
 * <p>Legacy: a player Silent Lib gave the universal bag before Runic Classes first saw them gets no
 * class kit. Silent Lib records that grant at the same login it makes it, and for a brand-new player
 * that is the first login, before any class is chosen, so the live flag cannot tell a new player from
 * an old one. {@link #auditLegacy} reads the flag at login ahead of Silent Lib's own listener and keeps
 * that answer. A schema 1 save that was never audited keeps 0.1.0's rule (the live flag).
 */
public final class StarterBagService {

    /** Silent Lib's record of spawn items given: {@code PlayerPersisted -> silentlib.SpawnItemsGiven}. */
    private static final String SILENT_LIB_COMPOUND = "silentlib.SpawnItemsGiven";
    /** The key Silent Lib writes for Treasure Bags' {@code treasurebags:starting_inventory} grant. */
    private static final String LEGACY_GRANT_KEY = "treasurebags.starting_inventory";
    /** {@link ClassState#starterBagClass} for a player who received the universal bag before Runic Classes. */
    public static final String LEGACY = "legacy";

    /** How a kit reached the player, or that it did not. */
    public enum Route { BAG, ITEMS, NONE }

    /**
     * One delivery attempt. Shared by the first-confirmation grant and the operator command.
     *
     * @param stacks  stacks handed over (one for a bag)
     * @param items   items handed over, counted across stacks
     * @param dropped whether part of it was dropped at the player's feet (a full inventory)
     * @param problem with {@link Route#NONE}, why nothing was delivered; with {@link Route#ITEMS}, why
     *                a Treasure Bags bag was not used although the mod is installed; otherwise null
     */
    public record Delivery(Route route, int stacks, int items, boolean dropped, @Nullable String problem) {

        public boolean delivered() {
            return route != Route.NONE;
        }

        static Delivery failed(String problem) {
            return new Delivery(Route.NONE, 0, 0, false, problem);
        }
    }

    /** The data a failed attempt was made against; the next attempt waits until any of it changes. */
    private record Failure(WeakReference<LootDataManager> lootData, int classRevision, int loadoutRevision,
                           String owed, String problem) {

        boolean stillCurrent(LootDataManager loot, int classes, int loadouts, String owedNow) {
            return lootData.get() == loot && classRevision == classes && loadoutRevision == loadouts && owed.equals(owedNow);
        }
    }

    private static final Map<UUID, Failure> FAILURES = new ConcurrentHashMap<>();
    private static final AtomicInteger DELIVERED = new AtomicInteger();
    private static final AtomicInteger FAILED_ATTEMPTS = new AtomicInteger();

    private StarterBagService() {}

    // --------------------------------------------------------------------------- first confirmation

    /**
     * Records the first confirmation, settles the legacy rule, and delivers the owed kit if there is
     * one and its data works.
     *
     * @param current the chosen class, or {@code null} when the layer is empty (only an owed kit is tried)
     * @return whether the state changed (the caller syncs only then)
     */
    static boolean maybeGrant(ServerPlayer player, ClassState state, @Nullable ClassDefinition current) {
        if (state.starterBagGranted) return false;
        boolean changed = false;
        if (current != null && state.firstClass.isEmpty()) {
            state.firstClass = current.id().toString();
            changed = true;
        }
        if (current != null && priorRecipient(player, state)) {
            // Silent Lib gave this player the universal bag before Runic Classes first saw them.
            state.starterBagGranted = true;
            state.starterBagClass = LEGACY;
            state.pendingBagClass = "";
            FAILURES.remove(player.getUUID());
            ClassReconciler.log("{} received the universal bag before Runic Classes; no class kit.", player.getGameProfile().getName());
            return true;
        }
        if (state.pendingBagClass.isEmpty()) {
            if (current == null) return changed;
            // Waiting as Classless with the universal bag switched off: nothing is owed yet, nothing to do.
            if (current.isClassless() && !RCServerConfig.get(RCServerConfig.CLASSLESS_GETS_UNIVERSAL_BAG, true)) return changed;
            state.pendingBagClass = current.id().toString();
            changed = true;
        }
        // Never into a dead player's inventory: it is not carried to the respawned player. Respawn retries.
        if (!player.isAlive()) return changed;
        return attempt(player, state) || changed;
    }

    /** One delivery of the owed kit, unless the last one failed against the data still in force. */
    private static boolean attempt(ServerPlayer player, ClassState state) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        LootDataManager loot = server.getLootData();
        int classes = ClassDataManager.server().revision();
        int loadouts = LoadoutManager.snapshot().revision();
        String owedId = state.pendingBagClass;
        Failure last = FAILURES.get(player.getUUID());
        if (last != null && last.stillCurrent(loot, classes, loadouts, owedId)) return false;

        ResourceLocation id = ResourceLocation.tryParse(owedId);
        ClassDefinition owed = id == null ? null : ClassDataManager.server().byId(id);
        Delivery delivery = owed == null
                ? Delivery.failed("class " + owedId + " has no class definition")
                : deliver(player, owed);
        if (!delivery.delivered()) {
            FAILURES.put(player.getUUID(), new Failure(new WeakReference<>(loot), classes, loadouts, owedId, delivery.problem()));
            FAILED_ATTEMPTS.incrementAndGet();
            String name = player.getGameProfile().getName();
            String path = id == null ? owedId : id.getPath();
            RunicClasses.LOGGER.warn("Could not give {} the {} starter kit: {}. The kit stays owed and is tried again after "
                    + "the next /reload or login; to give it by hand, run /runicclasses bag give {} {}.", name, owedId,
                    delivery.problem(), name, path);
            player.displayClientMessage(Component.translatable("message.runicclasses.kit.pending", className(id)), false);
            return false;
        }
        FAILURES.remove(player.getUUID());
        record(state, owed);
        announce(player, owed, delivery);
        return true;
    }

    /** Marks {@code def}'s kit as received: the one-time grant is used up. */
    public static void record(ClassState state, ClassDefinition def) {
        state.starterBagGranted = true;
        state.starterBagClass = def.id().toString();
        state.pendingBagClass = "";
        if (state.firstClass.isEmpty()) state.firstClass = def.id().toString();
    }

    private static void announce(ServerPlayer player, ClassDefinition def, Delivery delivery) {
        DELIVERED.incrementAndGet();
        Component name = className(def.id());
        player.displayClientMessage(Component.translatable(delivery.route() == Route.BAG
                ? "message.runicclasses.bag.granted" : "message.runicclasses.kit.granted", name), false);
        if (delivery.dropped()) player.displayClientMessage(Component.translatable("message.runicclasses.kit.dropped"), false);
        RunicClasses.LOGGER.info("Gave {} the {} starter kit ({}: {} stack(s), {} item(s){}{}).", player.getGameProfile().getName(),
                def.id(), delivery.route() == Route.BAG ? "Treasure Bags bag" : "items", delivery.stacks(), delivery.items(),
                delivery.dropped() ? ", part dropped at their feet" : "",
                delivery.problem() == null ? "" : "; not a bag because " + delivery.problem());
    }

    // ------------------------------------------------------------------------------------- delivery

    /**
     * Hands {@code def}'s kit to the player now: one Treasure Bags bag when a usable one exists for the
     * class's effective loot table, otherwise that table's stacks. Records nothing; callers decide.
     * Never throws: a table that fails while rolling is a failed delivery.
     */
    public static Delivery deliver(ServerPlayer player, ClassDefinition def) {
        ClassDefinition.StarterBag bag = def.starterBag();
        if (bag == null) return Delivery.failed(def.id() + " names no starter_bag");
        MinecraftServer server = player.getServer();
        if (server == null) return Delivery.failed("there is no server");
        LootTable table = server.getLootData().getElement(new LootDataId<>(LootDataType.TABLE, bag.lootTable()));
        if (table == null || table == LootTable.EMPTY) {
            return Delivery.failed("loot table " + bag.lootTable() + " is missing, or Minecraft rejected it while loading"
                    + " (its parse error is in the server log)");
        }
        String notABag = null;
        if (bag.bagType() != null && TreasureBagsBridge.isLoaded()) {
            TreasureBagsBridge.BagCheck check = TreasureBagsBridge.usableBag(bag.bagType(), bag.lootTable());
            if (check.usable()) {
                // A bag rolls its table when it is opened, and Treasure Bags refuses to open one that rolls
                // nothing. One quiet roll now proves this one opens to something; its stacks are discarded.
                List<ItemStack> probe = roll(player, table, bag.lootTable(), true);
                if (probe == null) return Delivery.failed("rolling loot table " + bag.lootTable() + " failed (see the error above)");
                if (probe.isEmpty()) return Delivery.failed("loot table " + bag.lootTable() + " rolled no items for this player");
                boolean dropped = giveOrDrop(player, check.stack());
                pickupSound(player);
                return new Delivery(Route.BAG, 1, 1, dropped, null);
            }
            notABag = check.reason();
        }
        List<ItemStack> stacks = roll(player, table, bag.lootTable(), false);
        if (stacks == null) return Delivery.failed("rolling loot table " + bag.lootTable() + " failed (see the error above)");
        if (stacks.isEmpty()) return Delivery.failed("loot table " + bag.lootTable() + " rolled no items for this player");
        int items = 0;
        boolean dropped = false;
        for (ItemStack stack : stacks) {
            items += stack.getCount();
            dropped |= giveOrDrop(player, stack);
        }
        pickupSound(player);
        return new Delivery(Route.ITEMS, stacks.size(), items, dropped, notABag);
    }

    /** The non-empty stacks one roll gives, or {@code null} when the roll threw (logged with its cause). */
    @Nullable
    private static List<ItemStack> roll(ServerPlayer player, LootTable table, ResourceLocation id, boolean quiet) {
        try {
            List<ItemStack> stacks = quiet
                    ? EquipmentNotices.quietly(() -> table.getRandomItems(giftParams(player)))
                    : table.getRandomItems(giftParams(player));
            stacks.removeIf(ItemStack::isEmpty);
            return stacks;
        } catch (RuntimeException e) {
            RunicClasses.LOGGER.error("Rolling the starter loot table {} for {} failed", id, player.getGameProfile().getName(), e);
            return null;
        }
    }

    /** The gift context Silent Lib's {@code LootUtils.gift} builds for an opened Treasure Bags bag. */
    static LootParams giftParams(ServerPlayer player) {
        return new LootParams.Builder(player.serverLevel())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withLuck(player.getLuck())
                .create(LootContextParamSets.GIFT);
    }

    /**
     * Into the main inventory (merging first), and whatever does not fit is dropped at the player's feet
     * for them alone to pick up, and never despawns: a full inventory loses no part of a one-time kit,
     * to a passer-by or to the five-minute item timer.
     *
     * @return whether anything was dropped
     */
    private static boolean giveOrDrop(ServerPlayer player, ItemStack stack) {
        ItemStack rest = ItemHandlerHelper.insertItemStacked(new PlayerMainInvWrapper(player.getInventory()), stack, false);
        if (rest.isEmpty()) return false;
        ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), rest);
        drop.setNoPickUpDelay();
        drop.setTarget(player.getUUID());
        drop.setUnlimitedLifetime();
        drop.setDeltaMovement(drop.getDeltaMovement().multiply(0, 1, 0));
        player.level().addFreshEntity(drop);
        return true;
    }

    private static void pickupSound(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY() + 0.5, player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
                0.2F, ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
    }

    private static Component className(@Nullable ResourceLocation id) {
        return id == null ? Component.literal("?") : Component.translatable("origin." + id.getNamespace() + "." + id.getPath() + ".name");
    }

    // --------------------------------------------------------------------------------------- legacy

    /**
     * Called at login ahead of Silent Lib's listener: records once whether Silent Lib had already given
     * this player Treasure Bags' universal bag at an earlier login.
     */
    public static void auditLegacy(Player player, ClassState state) {
        if (state.legacyAudited) return;
        state.legacyAudited = true;
        state.legacyRecipient = silentLibFlag(player);
    }

    /** Whether this player counts as having received the universal bag before Runic Classes. */
    public static boolean priorRecipient(Player player, ClassState state) {
        return state.legacyAudited ? state.legacyRecipient : silentLibFlag(player);
    }

    /** Whether Silent Lib's persisted record says the universal spawn bag was given. */
    public static boolean silentLibFlag(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return persisted.getCompound(SILENT_LIB_COMPOUND).getBoolean(LEGACY_GRANT_KEY);
    }

    // ---------------------------------------------------------------------------------- diagnostics

    /** Why the last attempt for this player failed, while that failure still blocks a retry; else null. */
    @Nullable
    public static String lastProblem(UUID player) {
        Failure failure = FAILURES.get(player);
        return failure == null ? null : failure.problem();
    }

    /** Lets the next reconcile try again now (an operator handed the kit out, or a test reset its data). */
    public static void forget(UUID player) {
        FAILURES.remove(player);
    }

    public static int delivered() {
        return DELIVERED.get();
    }

    public static int failedAttempts() {
        return FAILED_ATTEMPTS.get();
    }

    public static void clearAll() {
        FAILURES.clear();
        DELIVERED.set(0);
        FAILED_ATTEMPTS.set(0);
    }
}
