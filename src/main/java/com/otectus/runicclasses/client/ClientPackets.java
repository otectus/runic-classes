package com.otectus.runicclasses.client;

import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.network.S2CLoadoutPreview;
import com.otectus.runicclasses.network.S2CNativeView;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Client-side packet consumer with session and revision barriers (MED-02).
 * Only ever reached through {@code DistExecutor} on the physical client.
 */
public final class ClientPackets {

    private record PendingState(long sessionId, int revision, long epoch, CompoundTag tag) {}

    private static volatile long activeSessionId = Long.MIN_VALUE;
    private static volatile int lastStateRevision = -1;
    private static volatile long lastEpoch = -1L;
    private static volatile PendingState pendingState;
    private static volatile S2CLoadoutPreview lastPreview;

    private ClientPackets() {}

    public static void applyState(long sessionId, int revision, long epoch, CompoundTag tag) {
        if (sessionId != activeSessionId) {
            activeSessionId = sessionId;
            lastStateRevision = -1;
            lastEpoch = -1L;
        } else if (epoch < lastEpoch || (epoch == lastEpoch && revision < lastStateRevision)) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        ClassState state = RCCapabilities.get(player);
        if (state == null) {
            pendingState = new PendingState(sessionId, revision, epoch, tag.copy());
            return;
        }
        state.deserializeNBT(tag);
        lastStateRevision = revision;
        lastEpoch = epoch;
        ClassHelper.invalidate(player.getUUID());
        ClassIconCache.clear();
        pendingState = null;
    }

    static void flushPending() {
        PendingState pending = pendingState;
        if (pending == null) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || RCCapabilities.get(player) == null) return;
        applyState(pending.sessionId(), pending.revision(), pending.epoch(), pending.tag());
    }

    static void forgetAll() {
        pendingState = null;
        activeSessionId = Long.MIN_VALUE;
        lastStateRevision = -1;
        lastEpoch = -1L;
        lastPreview = null;
        ClassIconCache.clear();
    }

    public static void applyDefinitions(long sessionId, Map<ResourceLocation, String> raw, int revision) {
        if (sessionId != activeSessionId) {
            activeSessionId = sessionId;
            lastStateRevision = -1;
            lastEpoch = -1L;
            ClassDataManager.clearClient();
        }
        if (ClassDataManager.commitClient(raw, revision)) {
            ClassIconCache.clear();
        }
    }

    public static void applyPreview(S2CLoadoutPreview preview) {
        if (preview.sessionId() != activeSessionId && activeSessionId != Long.MIN_VALUE) {
            return;
        }
        lastPreview = preview;
    }

    @Nullable
    public static List<S2CLoadoutPreview.SlotPreview> previewFor(ResourceLocation classId) {
        S2CLoadoutPreview p = lastPreview;
        return p == null ? null : p.previews().get(classId);
    }

    public static void handleNativeView(S2CNativeView msg) {
        if (activeSessionId != Long.MIN_VALUE && msg.sessionId() != activeSessionId) {
            activeSessionId = msg.sessionId();
        }
        Minecraft mc = Minecraft.getInstance();
        switch (msg.kind()) {
            case OPEN_CHOOSER -> mc.setScreen(new NativeClassScreen(msg.nonce(), msg.epoch(), msg.dataRevision(), msg.modeOrdinal()));
            case OPEN_PROGRESS -> {
                if (msg.progress() != null) mc.setScreen(new NativeProgressScreen(msg.progress()));
            }
            case UPDATE_PROGRESS -> {
                if (msg.progress() != null && mc.screen instanceof NativeProgressScreen screen) {
                    screen.updateView(msg.progress());
                }
            }
        }
    }
}
