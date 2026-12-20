package com.otectus.runicclasses.network;

import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.LoadoutDefinition;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.LoadoutResolver;
import com.otectus.runicclasses.equipment.ResolvedLoadout;
import com.otectus.runicclasses.host.ProgressionHost;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * {@code runicclasses:main}, protocol 2 (MED-02, 1E).
 * Preserves packet IDs 0 and 1, appends 2 (native view), 3 (C2S native action), and 4 (bounded preview).
 */
public final class RCNetwork {

    public static final String PROTOCOL = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ClassIds.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static final AtomicLong SESSION_COUNTER = new AtomicLong(System.currentTimeMillis() & 0xFFFFFFFFL);
    private static volatile long currentSessionId = SESSION_COUNTER.incrementAndGet();

    private RCNetwork() {}

    public static void nextServerSession() {
        currentSessionId = SESSION_COUNTER.incrementAndGet();
    }

    public static long sessionId() {
        return currentSessionId;
    }

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, S2CClassStateSync.class, S2CClassStateSync::encode, S2CClassStateSync::decode,
                S2CClassStateSync::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CClassDefinitionsSync.class, S2CClassDefinitionsSync::encode,
                S2CClassDefinitionsSync::decode, S2CClassDefinitionsSync::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CNativeView.class, S2CNativeView::encode, S2CNativeView::decode,
                S2CNativeView::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, C2SClassAction.class, C2SClassAction::encode, C2SClassAction::decode,
                C2SClassAction::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, S2CLoadoutPreview.class, S2CLoadoutPreview::encode, S2CLoadoutPreview::decode,
                S2CLoadoutPreview::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void syncState(ServerPlayer player) {
        ClassState state = RCCapabilities.get(player);
        if (state == null || player.connection == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CClassStateSync(currentSessionId, state.stateRevision, state.selectionEpoch, state.serializeClientNBT()));
    }

    public static void syncDefinitions(ServerPlayer player) {
        if (player.connection == null) return;
        ClassDataManager.Snapshot snapshot = ClassDataManager.server();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CClassDefinitionsSync(currentSessionId, snapshot.rawJson(), snapshot.revision()));
    }

    public static void syncPreview(ServerPlayer player) {
        if (player.connection == null) return;
        LoadoutManager.Snapshot snapshot = LoadoutManager.snapshot();
        if (snapshot.byClass().isEmpty()) return;
        LoadoutResolver.Settings settings = LoadoutResolver.Settings.fromConfig();
        Map<ResourceLocation, List<S2CLoadoutPreview.SlotPreview>> map = new LinkedHashMap<>();
        int classes = 0;
        for (Map.Entry<ResourceLocation, LoadoutDefinition> entry : snapshot.byClass().entrySet()) {
            if (classes++ >= S2CLoadoutPreview.MAX_CLASSES) break;
            ResolvedLoadout resolved = LoadoutResolver.resolve(entry.getValue(), player, settings, snapshot.revision());
            List<S2CLoadoutPreview.SlotPreview> slots = new ArrayList<>();
            for (ResolvedLoadout.SlotResult sr : resolved.slots()) {
                if (slots.size() >= S2CLoadoutPreview.MAX_SLOTS_PER_CLASS) break;
                if (sr.emits() && sr.prototype() != null) {
                    slots.add(new S2CLoadoutPreview.SlotPreview(
                            sr.slot().id(),
                            sr.slot().role().key(),
                            LoadoutResolver.idOf(sr.prototype()),
                            sr.slot().count()));
                }
            }
            map.put(entry.getKey(), List.copyOf(slots));
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CLoadoutPreview(currentSessionId, snapshot.revision(), map));
    }

    public static void sendNativeChooser(ServerPlayer player, long nonce, long epoch, int dataRevision, int modeOrdinal) {
        if (player.connection == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                S2CNativeView.chooser(currentSessionId, nonce, epoch, dataRevision, modeOrdinal));
    }

    public static void sendNativeProgress(ServerPlayer player, boolean open, ProgressionHost.ProgressView view) {
        if (player.connection == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                S2CNativeView.progress(currentSessionId, open, ClassDataManager.server().revision(), view));
    }
}
