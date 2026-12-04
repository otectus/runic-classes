package com.otectus.runicclasses.integration.instruments;

import com.otectus.runicclasses.kit.BardPerformance;
import immersive_melodies.item.InstrumentItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Typed quarantine for Immersive Melodies 0.8.5 playback state. */
final class ImmersiveMelodiesBridge {

    private ImmersiveMelodiesBridge() {}

    static void tick(ServerPlayer player, long now, boolean effectiveInstalled) {
        ItemStack stack = playableSheet(player.getMainHandItem(), now)
                ? player.getMainHandItem() : playableSheet(player.getOffhandItem(), now) ? player.getOffhandItem() : ItemStack.EMPTY;
        if (stack.isEmpty() || !InstrumentIntegration.mayPerform(player, stack)) return;
        if (!effectiveInstalled || EffectiveInstrumentsBridge.allowsSheetPerformance(player, stack)) {
            BardPerformance.recordValidatedBeat(player, now);
        }
    }

    /** A free-play note is valid only while the matching screen's instrument remains held. */
    static ItemStack heldInstrument(ServerPlayer player) {
        if (player.getMainHandItem().getItem() instanceof InstrumentItem) return player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof InstrumentItem) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    private static boolean playableSheet(ItemStack stack, long now) {
        if (!(stack.getItem() instanceof InstrumentItem instrument)) return false;
        var playback = InstrumentItem.getPlayback(stack);
        if (playback.isEmpty() || playback.get().startTime() > now) return false;
        // Empty enabled_tracks is muted. Paused/ended songs are rejected by getPlayback after IM's
        // inventoryServerTick clears the server-owned `playing` flag.
        return !instrument.getEnabledTracks(stack).isEmpty();
    }
}
