package com.otectus.runicclasses.event;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinitionLoader;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.equipment.EquipmentNotices;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.LoadoutValidator;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.kit.AllyPolicy;
import com.otectus.runicclasses.kit.BarbarianKnockback;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.Deferred;
import com.otectus.runicclasses.kit.KitDispatcher;
import com.otectus.runicclasses.kit.PerkAttributes;
import com.otectus.runicclasses.kit.UseReceipt;
import com.otectus.runicclasses.network.C2SClassAction;
import com.otectus.runicclasses.network.RCNetwork;
import com.otectus.runicclasses.perk.handlers.BardPerks;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.service.ClassReconciler;
import com.otectus.runicclasses.service.ClassTransition;
import com.otectus.runicclasses.service.StarterBagService;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Server lifecycle hooks for reconciliation, single-sync login/respawn, dimension transitions,
 * datapack reload handling, and clean server teardown (MED-01).
 */
public final class ClassLifecycleHandler {

    private ClassLifecycleHandler() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLoginAudit(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        ClassState state = RCCapabilities.get(player);
        if (state != null) StarterBagService.auditLegacy(player, state);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        ClassHelper.invalidate(player.getUUID());
        StarterBagService.forget(player.getUUID());
        RCNetwork.syncDefinitions(player);
        boolean syncedByReconcile = ClassReconciler.reconcile(player);
        KitDispatcher.reindexPlayer(player);
        if (!syncedByReconcile) {
            PerkAttributes.refresh(player);
            RCNetwork.syncState(player);
        }
        RCNetwork.syncPreview(player);
        Hosts.selection().onPlayerLogin(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        var uuid = event.getEntity().getUUID();
        if (event.getEntity() instanceof ServerPlayer sp) {
            Hosts.selection().onPlayerLogout(sp);
        }
        ClassHelper.invalidate(uuid);
        ClassReconciler.forget(uuid);
        CombatMemory.clear(uuid);
        UseReceipt.forget(uuid);
        AllyPolicy.forget(uuid);
        BardPerks.forget(uuid);
        C2SClassAction.forget(uuid);
        KitDispatcher.removePlayer(uuid);
        EquipmentNotices.forget(uuid);
        StarterBagService.forget(uuid);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer fresh)) return;
        event.getOriginal().reviveCaps();
        ClassState old = RCCapabilities.get(event.getOriginal());
        ClassState now = RCCapabilities.get(fresh);
        if (old != null && now != null) {
            now.copyFrom(old);
            if (event.isWasDeath()) now.selectionEpoch++;
        }
        event.getOriginal().invalidateCaps();
        ClassHelper.invalidate(fresh.getUUID());
        if (event.isWasDeath()) {
            CombatMemory.onDeath(fresh.getUUID());
            UseReceipt.forget(fresh.getUUID());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean synced = ClassReconciler.reconcile(player);
        KitDispatcher.reindexPlayer(player);
        if (!synced) {
            PerkAttributes.refresh(player);
            RCNetwork.syncState(player);
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassTransition.onDimensionChange(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player instanceof FakePlayer || player.tickCount % 10 != 5) return;
        ClassReconciler.reconcile(player);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!ClassDataManager.takePendingReconcile()) return;
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) ClassReconciler.reconcile(player);
    }

    @SubscribeEvent
    public static void onReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new ClassDefinitionLoader());
        event.addListener(new LoadoutManager());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) return;
        logEquipmentRoute(event.getPlayerList().getServer());
        for (ServerPlayer player : event.getPlayerList().getPlayers()) {
            RCNetwork.syncDefinitions(player);
            RCNetwork.syncPreview(player);
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        RCNetwork.nextServerSession();
        Hosts.progression().refreshPowerGatesIfChanged();
        for (ClassDefinitionValidator.Problem problem : ClassDefinitionValidator.validateOrigins(ClassDataManager.server().byId())) {
            RunicClasses.LOGGER.warn("Class data: {}", problem.message());
        }
        logEquipmentRoute(event.getServer());
    }

    private static void logEquipmentRoute(net.minecraft.server.MinecraftServer server) {
        if (server == null) return;
        LoadoutValidator.Report report = LoadoutValidator.validate(server);
        for (String problem : report.route()) RunicClasses.LOGGER.warn("Starter equipment: {}", problem);
        for (String problem : report.unavailable()) RunicClasses.LOGGER.warn("Starter equipment: {}", problem);
        if (!report.absent().isEmpty()) {
            RunicClasses.LOGGER.info("Starter equipment: {} candidate(s) skipped because an optional mod is not installed.", report.absent().size());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ClassHelper.clearServer();
        ClassDataManager.clearServer();
        ClassTransition.clearAll();
        Hosts.selection().clearAll();
        C2SClassAction.clearAll();
        CombatMemory.clearAll();
        UseReceipt.clearAll();
        AllyPolicy.clear();
        BardPerks.clear();
        Deferred.clear();
        BarbarianKnockback.clear();
        KitDispatcher.clear();
        LoadoutManager.clear();
        EquipmentNotices.clearAll();
        StarterBagService.clearAll();
    }
}
