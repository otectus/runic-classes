package com.otectus.runicclasses.integration.instruments;

import com.cstav.genshinstrument.block.partial.InstrumentBlockEntity;
import com.cstav.genshinstrument.capability.instrumentOpen.InstrumentOpenProvider;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent;
import com.cstav.genshinstrument.event.NoteSoundPlayedEvent;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.otectus.runicclasses.kit.BardPerformance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Typed quarantine for Genshin Instruments 5.0's played-note events. */
final class GenshinInstrumentBridge {

    private GenshinInstrumentBridge() {}

    static void init() {
        MinecraftForge.EVENT_BUS.register(GenshinInstrumentBridge.class);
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
        if (event.level().isClientSide() || !event.isByPlayer() || event.soundMeta() == null) return;
        event.entityInfo().ifPresent(info -> {
            if (!(info.entity instanceof ServerPlayer player) || !validOpenSession(player, info, event.soundMeta())) return;
            BardPerformance.recordValidatedBeat(player, player.level().getGameTime());
        });
    }

    /** GI trusts note metadata; bind it back to the server-owned open capability and held/world object. */
    private static boolean validOpenSession(ServerPlayer player, InstrumentPlayedEvent<?>.EntityInfo info,
                                            NoteSoundMetadata metadata) {
        if (!InstrumentOpenProvider.isOpen(player) || metadata.instrumentId() == null) return false;
        if (info.isItemInstrument()) {
            InteractionHand hand = info.hand.orElse(null);
            if (hand == null) return false;
            ItemStack held = player.getItemInHand(hand);
            return !held.isEmpty() && InstrumentIntegration.mayPerform(player, held)
                    && !InstrumentIntegration.isBroken(held)
                    && metadata.instrumentId().equals(BuiltInRegistries.ITEM.getKey(held.getItem()));
        }
        if (!info.isBlockInstrument()) return false;
        BlockPos open = InstrumentOpenProvider.getBlockPos(player);
        if (open == null || !open.equals(metadata.pos()) || player.distanceToSqr(open.getCenter()) > 64.0) return false;
        if (!(player.level().getBlockEntity(open) instanceof InstrumentBlockEntity)) return false;
        return metadata.instrumentId().equals(BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(open).getBlock()));
    }
}
