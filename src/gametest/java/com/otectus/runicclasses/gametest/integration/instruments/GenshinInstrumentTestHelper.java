package com.otectus.runicclasses.gametest.integration.instruments;

import com.cstav.genshinstrument.capability.instrumentOpen.InstrumentOpenProvider;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent;
import com.cstav.genshinstrument.event.NoteSoundPlayedEvent;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.cstav.genshinstrument.sound.GISounds;
import com.cstav.genshinstrument.sound.held.InitiatorID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.common.MinecraftForge;

import java.util.Optional;

/** Test-only quarantine for Genshin Instruments 5.0. Call only when {@code genshinstrument} is loaded. */
public final class GenshinInstrumentTestHelper {

    private GenshinInstrumentTestHelper() {}

    public static void openItem(ServerPlayer player, InteractionHand hand) {
        InstrumentOpenProvider.setOpen(player, hand);
    }

    public static void close(ServerPlayer player) {
        InstrumentOpenProvider.setClosed(player);
    }

    public static boolean postNote(ServerPlayer player, ResourceLocation instrumentId) {
        NoteSoundMetadata meta = new NoteSoundMetadata(player.blockPosition(), 0, 100, instrumentId, Optional.empty());
        NoteSoundPlayedEvent event = new NoteSoundPlayedEvent(player, GISounds.WINDSONG_LYRE_NOTE_SOUNDS[0], meta);
        MinecraftForge.EVENT_BUS.post(event);
        return event.isCanceled();
    }

    public static boolean postHeldNote(ServerPlayer player, ResourceLocation instrumentId, boolean attackPhase) {
        NoteSoundMetadata meta = new NoteSoundMetadata(player.blockPosition(), 0, 100, instrumentId, Optional.empty());
        HeldNoteSoundPlayedEvent event = new HeldNoteSoundPlayedEvent(
                player,
                GISounds.NIGHTWIND_HORN[0],
                meta,
                attackPhase ? HeldSoundPhase.ATTACK : HeldSoundPhase.RELEASE,
                InitiatorID.fromEntity(player));
        MinecraftForge.EVENT_BUS.post(event);
        return event.isCanceled();
    }
}
