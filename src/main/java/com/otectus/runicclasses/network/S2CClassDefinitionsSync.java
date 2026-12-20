package com.otectus.runicclasses.network;

import com.otectus.runicclasses.data.ClassIds;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Server-committed class definitions snapshot (packet 1, PLAY_TO_CLIENT).
 * Validates count (0..256), namespace, duplicate keys, per-entry UTF-8 byte ceiling (65,536),
 * and aggregate payload byte ceiling (512 KiB) on both encode and decode (MED-02).
 */
public record S2CClassDefinitionsSync(long sessionId, Map<ResourceLocation, String> raw, int revision) {

    public static final int MAX_FILES = 256;
    public static final int MAX_ENTRY_UTF8_BYTES = 65_536;
    public static final int MAX_TOTAL_BYTES = 512 * 1024;
    public static final int MAX_ID_BYTES = 128;

    public static void encode(S2CClassDefinitionsSync msg, FriendlyByteBuf buf) {
        if (msg.raw.size() > MAX_FILES) {
            throw new IllegalArgumentException("Too many class definitions to encode: " + msg.raw.size());
        }
        int totalBytes = 0;
        for (Map.Entry<ResourceLocation, String> entry : msg.raw.entrySet()) {
            String keyStr = entry.getKey().toString();
            if (!ClassIds.MOD_ID.equals(entry.getKey().getNamespace()) || keyStr.length() > MAX_ID_BYTES) {
                throw new IllegalArgumentException("Invalid class definition id: " + keyStr);
            }
            byte[] utf8 = entry.getValue().getBytes(StandardCharsets.UTF_8);
            if (utf8.length > MAX_ENTRY_UTF8_BYTES) {
                throw new IllegalArgumentException("Class definition too large: " + keyStr + " (" + utf8.length + " bytes)");
            }
            totalBytes += keyStr.length() + utf8.length;
            if (totalBytes > MAX_TOTAL_BYTES) {
                throw new IllegalArgumentException("Total class definitions payload exceeds " + MAX_TOTAL_BYTES + " bytes");
            }
        }
        buf.writeLong(msg.sessionId);
        buf.writeVarInt(msg.revision);
        buf.writeVarInt(msg.raw.size());
        for (Map.Entry<ResourceLocation, String> entry : msg.raw.entrySet()) {
            buf.writeResourceLocation(entry.getKey());
            buf.writeUtf(entry.getValue(), MAX_ENTRY_UTF8_BYTES);
        }
    }

    public static S2CClassDefinitionsSync decode(FriendlyByteBuf buf) {
        long sessionId = buf.readLong();
        int revision = buf.readVarInt();
        int count = buf.readVarInt();
        if (revision < 0) throw new DecoderException("Negative class definition revision: " + revision);
        if (count < 0 || count > MAX_FILES) {
            throw new DecoderException("Class definition count out of range: " + count);
        }
        Map<ResourceLocation, String> raw = new LinkedHashMap<>(count);
        int totalBytes = 0;
        for (int i = 0; i < count; i++) {
            String keyRaw = buf.readUtf(MAX_ID_BYTES);
            ResourceLocation key = ResourceLocation.tryParse(keyRaw);
            if (key == null || !ClassIds.MOD_ID.equals(key.getNamespace())) {
                throw new DecoderException("Invalid class definition key: " + keyRaw);
            }
            if (raw.containsKey(key)) {
                throw new DecoderException("Duplicate class definition key: " + key);
            }
            String json = buf.readUtf(MAX_ENTRY_UTF8_BYTES);
            byte[] utf8 = json.getBytes(StandardCharsets.UTF_8);
            if (utf8.length > MAX_ENTRY_UTF8_BYTES) {
                throw new DecoderException("Class definition UTF-8 size exceeded for " + key);
            }
            totalBytes += keyRaw.length() + utf8.length;
            if (totalBytes > MAX_TOTAL_BYTES) {
                throw new DecoderException("Aggregate class definitions payload exceeds " + MAX_TOTAL_BYTES + " bytes");
            }
            raw.put(key, json);
        }
        return new S2CClassDefinitionsSync(sessionId, raw, revision);
    }

    public static void handle(S2CClassDefinitionsSync msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.runicclasses.client.ClientPackets.applyDefinitions(
                        msg.sessionId, msg.raw, msg.revision)));
        ctx.get().setPacketHandled(true);
    }
}
