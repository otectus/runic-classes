package com.otectus.runicclasses;

import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.host.ProgressionHost;
import com.otectus.runicclasses.network.C2SClassAction;
import com.otectus.runicclasses.network.S2CClassDefinitionsSync;
import com.otectus.runicclasses.network.S2CClassStateSync;
import com.otectus.runicclasses.network.S2CLoadoutPreview;
import com.otectus.runicclasses.network.S2CNativeView;
import com.otectus.runicclasses.state.ClassState;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies Protocol 2 packet encoding, decoding, and hard wire-bound enforcement (MED-01/02).
 */
class PacketBoundsTest {

    @Test
    void stateSyncRoundTripsClientPresentationPayload() {
        ClassState state = new ClassState();
        state.appliedClass = "runicclasses:fighter";
        state.selectedId = "runicclasses:fighter";
        state.selectionHost = "native";
        state.selectionEpoch = 3L;
        state.gearStatus = ClassState.GearStatus.DONE;
        state.deliveredMask = ClassState.MASK_CORE_FIVE;
        state.stateRevision = 7;

        S2CClassStateSync msg = new S2CClassStateSync(42L, 7, 3L, state.serializeClientNBT());
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        S2CClassStateSync.encode(msg, buf);
        S2CClassStateSync decoded = S2CClassStateSync.decode(buf);

        assertEquals(42L, decoded.sessionId());
        assertEquals(7, decoded.revision());
        assertEquals(3L, decoded.epoch());
        assertEquals("runicclasses:fighter", decoded.state().getString("appliedClass"));
    }

    @Test
    void definitionsSyncRejectsOversizedCountAndBadNamespace() {
        FriendlyByteBuf badCount = new FriendlyByteBuf(Unpooled.buffer());
        badCount.writeLong(1L);
        badCount.writeVarInt(1);
        badCount.writeVarInt(300); // > 256 limit
        assertThrows(DecoderException.class, () -> S2CClassDefinitionsSync.decode(badCount));

        FriendlyByteBuf badNs = new FriendlyByteBuf(Unpooled.buffer());
        badNs.writeLong(1L);
        badNs.writeVarInt(1);
        badNs.writeVarInt(1);
        badNs.writeResourceLocation(new ResourceLocation("minecraft", "evil"));
        badNs.writeUtf("{}", 65536);
        assertThrows(DecoderException.class, () -> S2CClassDefinitionsSync.decode(badNs));
    }

    @Test
    void c2sActionEnforcesActionBoundsAndRoundTripsCleanly() {
        C2SClassAction msg = new C2SClassAction(C2SClassAction.Action.CONFIRM_CLASS, "runicclasses:ranger", 12345L, 2);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        C2SClassAction.encode(msg, buf);
        assertTrue(buf.readableBytes() <= C2SClassAction.MAX_PACKET_BYTES, "C2S packet must stay within 256-byte cap");
        C2SClassAction decoded = C2SClassAction.decode(buf);
        assertEquals(C2SClassAction.Action.CONFIRM_CLASS, decoded.action());
        assertEquals("runicclasses:ranger", decoded.path());
        assertEquals(12345L, decoded.nonce());
        assertEquals(2, decoded.revision());

        FriendlyByteBuf badEnum = new FriendlyByteBuf(Unpooled.buffer());
        badEnum.writeVarInt(99);
        assertThrows(DecoderException.class, () -> C2SClassAction.decode(badEnum));
    }

    @Test
    void nativeViewAndPreviewRoundTripWithinBounds() {
        S2CNativeView chooser = S2CNativeView.chooser(1L, 999L, 4L, 2, 0);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        S2CNativeView.encode(chooser, buf);
        S2CNativeView out = S2CNativeView.decode(buf);
        assertEquals(S2CNativeView.ViewKind.OPEN_CHOOSER, out.kind());
        assertEquals(999L, out.nonce());
        assertEquals(4L, out.epoch());

        ProgressionHost.ProgressView pview = new ProgressionHost.ProgressView(
                "native", 1, 8, 36, 2, 0, "cls_monk_flowing_step",
                List.of("cls_monk_open_hand"), List.of("cls_monk_open_hand"),
                List.of(), Map.of("cls_monk_opening_palm", "LOCKED"), Map.of());
        S2CNativeView prog = S2CNativeView.progress(1L, true, 2, pview);
        FriendlyByteBuf progBuf = new FriendlyByteBuf(Unpooled.buffer());
        S2CNativeView.encode(prog, progBuf);
        S2CNativeView progOut = S2CNativeView.decode(progBuf);
        assertEquals(S2CNativeView.ViewKind.OPEN_PROGRESS, progOut.kind());
        assertEquals(8, progOut.progress().effectiveRank());
        assertEquals("LOCKED", progOut.progress().powerStates().get("cls_monk_opening_palm"));

        ResourceLocation fighter = new ResourceLocation("runicclasses", "fighter");
        S2CLoadoutPreview preview = new S2CLoadoutPreview(1L, 5, Map.of(
                fighter, List.of(
                        new S2CLoadoutPreview.SlotPreview("primary", "melee", new ResourceLocation("runicclasses", "line_sword"), 1),
                        new S2CLoadoutPreview.SlotPreview("head", "armor", new ResourceLocation("runicclasses", "watch_line_helmet"), 1)
                )
        ));
        FriendlyByteBuf pbuf = new FriendlyByteBuf(Unpooled.buffer());
        S2CLoadoutPreview.encode(preview, pbuf);
        S2CLoadoutPreview pout = S2CLoadoutPreview.decode(pbuf);
        assertEquals(5, pout.revision());
        assertEquals(2, pout.previews().get(fighter).size());
        assertFalse(pout.previews().isEmpty());
    }

    @Test
    void stateSyncRejectsOversizedTagPayload() {
        CompoundTag huge = new CompoundTag();
        huge.putString("junk", "A".repeat(40000));
        S2CClassStateSync msg = new S2CClassStateSync(1L, 1, 0L, huge);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        S2CClassStateSync.encode(msg, buf);
        assertThrows(RuntimeException.class, () -> S2CClassStateSync.decode(buf));
    }
}
