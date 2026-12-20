package com.otectus.runicclasses.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Owner-only synchronized presentation class state (packet 0, PLAY_TO_CLIENT).
 * Enforces a 32 KiB NBT byte budget and carries session/revision/epoch metadata (MED-02).
 */
public record S2CClassStateSync(long sessionId, int revision, long epoch, CompoundTag state) {

    public static final int MAX_STATE_BYTES = 32 * 1024;

    public static void encode(S2CClassStateSync msg, FriendlyByteBuf buf) {
        buf.writeLong(msg.sessionId);
        buf.writeVarInt(msg.revision);
        buf.writeVarLong(msg.epoch);
        buf.writeNbt(msg.state);
    }

    public static S2CClassStateSync decode(FriendlyByteBuf buf) {
        long sessionId = buf.readLong();
        int revision = buf.readVarInt();
        long epoch = buf.readVarLong();
        if (revision < 0 || epoch < 0) {
            throw new DecoderException("Invalid class state metadata: revision=" + revision + ", epoch=" + epoch);
        }
        CompoundTag tag = buf.readNbt(new NbtAccounter(MAX_STATE_BYTES));
        return new S2CClassStateSync(sessionId, revision, epoch, tag == null ? new CompoundTag() : tag);
    }

    public static void handle(S2CClassStateSync msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.runicclasses.client.ClientPackets.applyState(
                        msg.sessionId, msg.revision, msg.epoch, msg.state)));
        ctx.get().setPacketHandled(true);
    }
}
