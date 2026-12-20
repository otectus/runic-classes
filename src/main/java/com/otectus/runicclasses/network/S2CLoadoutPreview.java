package com.otectus.runicclasses.network;

import com.otectus.runicclasses.data.ClassIds;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Bounded, NBT-free server projection of starter equipment previews (packet 4, PLAY_TO_CLIENT).
 * Strict wire bounds: at most 14 classes, at most 12 slots per class, no arbitrary NBT (MED-02, §5).
 */
public record S2CLoadoutPreview(long sessionId, int revision, Map<ResourceLocation, List<SlotPreview>> previews) {

    public static final int MAX_CLASSES = 14;
    public static final int MAX_SLOTS_PER_CLASS = 12;
    private static final int MAX_STR = 128;

    public record SlotPreview(String slotId, String role, ResourceLocation itemId, int count) {}

    public static void encode(S2CLoadoutPreview msg, FriendlyByteBuf buf) {
        if (msg.previews.size() > MAX_CLASSES) {
            throw new IllegalArgumentException("Too many classes in preview: " + msg.previews.size());
        }
        buf.writeLong(msg.sessionId);
        buf.writeVarInt(msg.revision);
        buf.writeVarInt(msg.previews.size());
        for (Map.Entry<ResourceLocation, List<SlotPreview>> entry : msg.previews.entrySet()) {
            buf.writeResourceLocation(entry.getKey());
            List<SlotPreview> slots = entry.getValue();
            int count = Math.min(MAX_SLOTS_PER_CLASS, slots.size());
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                SlotPreview s = slots.get(i);
                buf.writeUtf(s.slotId(), 32);
                buf.writeUtf(s.role(), 32);
                buf.writeResourceLocation(s.itemId());
                buf.writeVarInt(Math.max(1, Math.min(256, s.count())));
            }
        }
    }

    public static S2CLoadoutPreview decode(FriendlyByteBuf buf) {
        long sessionId = buf.readLong();
        int revision = buf.readVarInt();
        int classCount = buf.readVarInt();
        if (revision < 0 || classCount < 0 || classCount > MAX_CLASSES) {
            throw new DecoderException("Invalid preview header: rev=" + revision + ", classes=" + classCount);
        }
        Map<ResourceLocation, List<SlotPreview>> out = new LinkedHashMap<>(classCount);
        for (int i = 0; i < classCount; i++) {
            String keyRaw = buf.readUtf(MAX_STR);
            ResourceLocation classId = ResourceLocation.tryParse(keyRaw);
            if (classId == null || !ClassIds.MOD_ID.equals(classId.getNamespace()) || out.containsKey(classId)) {
                throw new DecoderException("Invalid or duplicate preview class id: " + keyRaw);
            }
            int slotCount = buf.readVarInt();
            if (slotCount < 0 || slotCount > MAX_SLOTS_PER_CLASS) {
                throw new DecoderException("Preview slot count out of bounds: " + slotCount);
            }
            List<SlotPreview> slots = new ArrayList<>(slotCount);
            for (int j = 0; j < slotCount; j++) {
                String slotId = buf.readUtf(32);
                String role = buf.readUtf(32);
                String itemRaw = buf.readUtf(MAX_STR);
                ResourceLocation itemId = ResourceLocation.tryParse(itemRaw);
                int count = buf.readVarInt();
                if (itemId == null || count < 1 || count > 256) {
                    throw new DecoderException("Invalid preview slot entry: " + itemRaw + " x" + count);
                }
                slots.add(new SlotPreview(slotId, role, itemId, count));
            }
            out.put(classId, List.copyOf(slots));
        }
        return new S2CLoadoutPreview(sessionId, revision, Map.copyOf(out));
    }

    public static void handle(S2CLoadoutPreview msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.runicclasses.client.ClientPackets.applyPreview(msg)));
        ctx.get().setPacketHandled(true);
    }
}
