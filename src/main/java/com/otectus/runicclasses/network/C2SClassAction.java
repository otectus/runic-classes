package com.otectus.runicclasses.network;

import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.host.NativeProgressionHost;
import com.otectus.runicclasses.host.NativeSelectionHost;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import io.netty.handler.codec.DecoderException;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Bounded client-to-server request packet for native selection and native progression (packet 3, PLAY_TO_SERVER).
 *
 * <p>Strictly bounded to 256 encoded bytes, one action enum, optional known path (<= 128 bytes),
 * nonce, and revision. Server derives the acting player solely from the network context, rate-limits
 * to at most 4 actions per second per UUID, and rejects host-conflicting requests with zero side effects (MED-02).
 */
public record C2SClassAction(Action action, String path, long nonce, int revision) {

    public enum Action {
        CONFIRM_CLASS,
        PROMOTE_RANK,
        TOGGLE_PERK,
        TOGGLE_POWER,
        REQUEST_PROGRESS_VIEW
    }

    public static final int MAX_PATH_BYTES = 128;
    public static final int MAX_PACKET_BYTES = 256;
    private static final int MAX_ACTIONS_PER_SECOND = 4;
    private static final Map<UUID, ArrayDeque<Long>> RATE_LIMIT = new ConcurrentHashMap<>();

    public static void encode(C2SClassAction msg, FriendlyByteBuf buf) {
        String safePath = msg.path == null ? "" : msg.path;
        if (safePath.getBytes(StandardCharsets.UTF_8).length > MAX_PATH_BYTES) {
            throw new IllegalArgumentException("C2SClassAction path exceeds " + MAX_PATH_BYTES + " bytes");
        }
        int start = buf.writerIndex();
        buf.writeVarInt(msg.action.ordinal());
        buf.writeUtf(safePath, MAX_PATH_BYTES);
        buf.writeLong(msg.nonce);
        buf.writeVarInt(msg.revision);
        if (buf.writerIndex() - start > MAX_PACKET_BYTES) {
            throw new IllegalArgumentException("C2SClassAction exceeds " + MAX_PACKET_BYTES + " bytes");
        }
    }

    public static C2SClassAction decode(FriendlyByteBuf buf) {
        int start = buf.readerIndex();
        int ord = buf.readVarInt();
        Action[] actions = Action.values();
        if (ord < 0 || ord >= actions.length) throw new DecoderException("Unknown C2SClassAction: " + ord);
        String path = buf.readUtf(MAX_PATH_BYTES);
        long nonce = buf.readLong();
        int revision = buf.readVarInt();
        if (revision < 0) throw new DecoderException("Negative client revision: " + revision);
        if (buf.readerIndex() - start > MAX_PACKET_BYTES) {
            throw new DecoderException("C2SClassAction exceeded max wire size");
        }
        return new C2SClassAction(actions[ord], path, nonce, revision);
    }

    public static void handle(C2SClassAction msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.isRemoved()) return;
            if (!allowRate(player.getUUID(), player.level().getGameTime())) return;
            dispatch(player, msg);
        });
        context.setPacketHandled(true);
    }

    private static void dispatch(ServerPlayer player, C2SClassAction msg) {
        switch (msg.action) {
            case CONFIRM_CLASS -> {
                // Reject selection packets completely when Origins owns selection.
                if (Hosts.selection().isOrigins() || !(Hosts.selection() instanceof NativeSelectionHost nativeSel)) return;
                ResourceLocation classId = msg.path.contains(":")
                        ? ResourceLocation.tryParse(msg.path) : ClassIds.id(msg.path);
                if (classId == null || !ClassIds.MOD_ID.equals(classId.getNamespace())) return;
                Component error = nativeSel.confirmFromClient(player, classId, msg.nonce, msg.revision);
                if (error != null) {
                    player.displayClientMessage(error.copy().withStyle(ChatFormatting.RED), true);
                }
            }
            case PROMOTE_RANK -> {
                if (Hosts.progression().isRunicSkills() || !(Hosts.progression() instanceof NativeProgressionHost nativeProg)) return;
                Component error = nativeProg.promote(player);
                if (error != null) {
                    player.displayClientMessage(error.copy().withStyle(ChatFormatting.RED), true);
                } else {
                    sendProgressUpdate(player, false);
                }
            }
            case TOGGLE_PERK -> {
                if (Hosts.progression().isRunicSkills() || !(Hosts.progression() instanceof NativeProgressionHost nativeProg)) return;
                if (msg.path.isEmpty() || msg.path.length() > MAX_PATH_BYTES) return;
                Component error = nativeProg.togglePerk(player, msg.path);
                if (error != null) {
                    player.displayClientMessage(error.copy().withStyle(ChatFormatting.RED), true);
                } else {
                    sendProgressUpdate(player, false);
                }
            }
            case TOGGLE_POWER -> {
                if (Hosts.progression().isRunicSkills() || !(Hosts.progression() instanceof NativeProgressionHost nativeProg)) return;
                if (msg.path.isEmpty() || msg.path.length() > MAX_PATH_BYTES) return;
                Component error = nativeProg.togglePower(player, msg.path);
                if (error != null) {
                    player.displayClientMessage(error.copy().withStyle(ChatFormatting.RED), true);
                } else {
                    sendProgressUpdate(player, false);
                }
            }
            case REQUEST_PROGRESS_VIEW -> {
                if (Hosts.progression().isRunicSkills()) return;
                sendProgressUpdate(player, true);
            }
        }
    }

    private static void sendProgressUpdate(ServerPlayer player, boolean open) {
        ClassState state = RCCapabilities.get(player);
        if (state == null) return;
        RCNetwork.sendNativeProgress(player, open, Hosts.progression().describe(player, state));
    }

    static boolean allowRate(UUID player, long now) {
        ArrayDeque<Long> history = RATE_LIMIT.computeIfAbsent(player, k -> new ArrayDeque<>(8));
        synchronized (history) {
            while (!history.isEmpty() && now - history.peekFirst() >= 20L) history.pollFirst();
            if (history.size() >= MAX_ACTIONS_PER_SECOND) return false;
            history.addLast(now);
            return true;
        }
    }

    public static void forget(UUID player) {
        RATE_LIMIT.remove(player);
    }

    public static void clearAll() {
        RATE_LIMIT.clear();
    }
}
