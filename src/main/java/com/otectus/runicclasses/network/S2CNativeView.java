package com.otectus.runicclasses.network;

import com.otectus.runicclasses.host.ProgressionHost;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Opens or updates the standalone Forge native class chooser or progress screen (packet 2, PLAY_TO_CLIENT).
 */
public record S2CNativeView(
        long sessionId,
        ViewKind kind,
        long nonce,
        long epoch,
        int dataRevision,
        int modeOrdinal,
        @Nullable ProgressionHost.ProgressView progress
) {
    public enum ViewKind { OPEN_CHOOSER, OPEN_PROGRESS, UPDATE_PROGRESS }

    private static final int MAX_LIST = 64;
    private static final int MAX_STR = 128;

    public static S2CNativeView chooser(long sessionId, long nonce, long epoch, int dataRevision, int modeOrdinal) {
        return new S2CNativeView(sessionId, ViewKind.OPEN_CHOOSER, nonce, epoch, dataRevision, modeOrdinal, null);
    }

    public static S2CNativeView progress(long sessionId, boolean open, int dataRevision, ProgressionHost.ProgressView view) {
        return new S2CNativeView(sessionId, open ? ViewKind.OPEN_PROGRESS : ViewKind.UPDATE_PROGRESS,
                0L, 0L, dataRevision, 0, view);
    }

    public static void encode(S2CNativeView msg, FriendlyByteBuf buf) {
        buf.writeLong(msg.sessionId);
        buf.writeVarInt(msg.kind.ordinal());
        buf.writeLong(msg.nonce);
        buf.writeVarLong(msg.epoch);
        buf.writeVarInt(msg.dataRevision);
        buf.writeVarInt(msg.modeOrdinal);
        boolean hasProgress = msg.progress != null;
        buf.writeBoolean(hasProgress);
        if (hasProgress) {
            ProgressionHost.ProgressView p = msg.progress;
            buf.writeUtf(p.hostId(), MAX_STR);
            buf.writeVarInt(p.earnedRank());
            buf.writeVarInt(p.effectiveRank());
            buf.writeVarInt(p.maxRank());
            buf.writeVarInt(p.promotionCostLevels());
            buf.writeVarInt(p.discountBankHundredths());
            buf.writeUtf(p.nextEligiblePerk(), MAX_STR);
            writeList(buf, p.enabledPerks());
            writeList(buf, p.unlockedPerks());
            writeList(buf, p.equippedPowers());
            buf.writeVarInt(Math.min(MAX_LIST, p.powerStates().size()));
            int n = 0;
            for (Map.Entry<String, String> e : p.powerStates().entrySet()) {
                if (n++ >= MAX_LIST) break;
                buf.writeUtf(e.getKey(), MAX_STR);
                buf.writeUtf(e.getValue(), MAX_STR);
            }
            buf.writeVarInt(Math.min(MAX_LIST, p.cooldownRemainingTicks().size()));
            n = 0;
            for (Map.Entry<String, Long> e : p.cooldownRemainingTicks().entrySet()) {
                if (n++ >= MAX_LIST) break;
                buf.writeUtf(e.getKey(), MAX_STR);
                buf.writeVarLong(Math.max(0L, e.getValue()));
            }
        }
    }

    public static S2CNativeView decode(FriendlyByteBuf buf) {
        long sessionId = buf.readLong();
        int kindOrd = buf.readVarInt();
        ViewKind[] kinds = ViewKind.values();
        if (kindOrd < 0 || kindOrd >= kinds.length) throw new DecoderException("Invalid view kind: " + kindOrd);
        long nonce = buf.readLong();
        long epoch = buf.readVarLong();
        int dataRevision = buf.readVarInt();
        int modeOrdinal = buf.readVarInt();
        if (epoch < 0 || dataRevision < 0 || modeOrdinal < 0 || modeOrdinal > 8) {
            throw new DecoderException("Invalid native view bounds");
        }
        ProgressionHost.ProgressView progress = null;
        if (buf.readBoolean()) {
            String hostId = buf.readUtf(MAX_STR);
            int earned = buf.readVarInt();
            int effective = buf.readVarInt();
            int maxRank = buf.readVarInt();
            int cost = buf.readVarInt();
            int bank = buf.readVarInt();
            if (earned < 0 || effective < 0 || maxRank < 0 || cost < 0 || bank < 0 || bank > 500) {
                throw new DecoderException("Invalid native progress numbers");
            }
            String nextPerk = buf.readUtf(MAX_STR);
            List<String> enabled = readList(buf);
            List<String> unlocked = readList(buf);
            List<String> equipped = readList(buf);
            int psCount = buf.readVarInt();
            if (psCount < 0 || psCount > MAX_LIST) throw new DecoderException("Too many power states: " + psCount);
            Map<String, String> powerStates = new LinkedHashMap<>(psCount);
            for (int i = 0; i < psCount; i++) powerStates.put(buf.readUtf(MAX_STR), buf.readUtf(MAX_STR));
            int cdCount = buf.readVarInt();
            if (cdCount < 0 || cdCount > MAX_LIST) throw new DecoderException("Too many cooldown entries: " + cdCount);
            Map<String, Long> cooldowns = new LinkedHashMap<>(cdCount);
            for (int i = 0; i < cdCount; i++) {
                String k = buf.readUtf(MAX_STR);
                long v = buf.readVarLong();
                if (v < 0) throw new DecoderException("Negative cooldown");
                cooldowns.put(k, v);
            }
            progress = new ProgressionHost.ProgressView(hostId, earned, effective, maxRank, cost, bank,
                    nextPerk, enabled, unlocked, equipped, powerStates, cooldowns);
        }
        return new S2CNativeView(sessionId, kinds[kindOrd], nonce, epoch, dataRevision, modeOrdinal, progress);
    }

    private static void writeList(FriendlyByteBuf buf, List<String> list) {
        int size = Math.min(MAX_LIST, list.size());
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) buf.writeUtf(list.get(i), MAX_STR);
    }

    private static List<String> readList(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_LIST) throw new DecoderException("List size out of bounds: " + count);
        List<String> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) out.add(buf.readUtf(MAX_STR));
        return List.copyOf(out);
    }

    public static void handle(S2CNativeView msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.runicclasses.client.ClientPackets.handleNativeView(msg)));
        ctx.get().setPacketHandled(true);
    }
}
