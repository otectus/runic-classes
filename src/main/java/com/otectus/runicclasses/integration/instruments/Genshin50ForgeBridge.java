package com.otectus.runicclasses.integration.instruments;

import com.cstav.genshinstrument.capability.instrumentOpen.InstrumentOpenProvider;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent;
import com.cstav.genshinstrument.event.NoteSoundPlayedEvent;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Optional;

/** Quarantined Forge-event listener for Genshin Instruments 5.0 legacy releases. */
public final class Genshin50ForgeBridge {

    private Genshin50ForgeBridge() {}

    static void register() {
        MinecraftForge.EVENT_BUS.register(Genshin50ForgeBridge.class);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public static void notePlayed(NoteSoundPlayedEvent event) {
        record(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public static void heldNotePlayed(HeldNoteSoundPlayedEvent event) {
        if (event.phase == HeldSoundPhase.ATTACK) record(event);
    }

    private static void record(InstrumentPlayedEvent<?> event) {
        NoteSoundMetadata metadata = event.soundMeta();
        if (event.level().isClientSide() || !event.isByPlayer() || metadata == null) return;
        event.entityInfo().ifPresent(info -> {
            Optional<InteractionHand> hand = info.hand;
            GenshinInstrumentBridge.recordValidatedNote(
                    event.level(),
                    true,
                    info.entity,
                    hand,
                    info.isItemInstrument(),
                    info.isBlockInstrument(),
                    metadata.instrumentId(),
                    metadata.pos(),
                    InstrumentOpenProvider::isOpen,
                    InstrumentOpenProvider::getBlockPos);
        });
    }
}
