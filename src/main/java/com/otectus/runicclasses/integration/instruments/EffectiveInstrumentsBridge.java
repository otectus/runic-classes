package com.otectus.runicclasses.integration.instruments;

import com.crims.effectiveinstruments.api.EffectiveInstrumentsAPI;
import com.crims.effectiveinstruments.compat.immersivemelodies.ImmersiveMelodiesAuraHandler;
import com.crims.effectiveinstruments.durability.InstrumentDurability;
import com.crims.effectiveinstruments.event.StationaryInstrumentNoteService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Typed quarantine for Effective Instruments 1.6.0. */
final class EffectiveInstrumentsBridge {

    private EffectiveInstrumentsBridge() {}

    static boolean isBroken(ItemStack instrument) {
        return InstrumentDurability.isBroken(instrument);
    }

    /**
     * EI owns free-play aura activation, durability wear and the broken gate. Returning false suppresses
     * only the Bard proc; Immersive Melodies still owns its audible packet.
     */
    static boolean processFreePlayNote(ServerPlayer player, ItemStack instrument) {
        ResourceLocation id = InstrumentIntegration.itemId(instrument);
        boolean brokenBefore = InstrumentDurability.isBroken(instrument);
        if (StationaryInstrumentNoteService.processPlayedNote(player, id) || brokenBefore) {
            ImmersiveMelodiesAuraHandler.onExplicitClear(player);
            return false;
        }
        if (!InstrumentDurability.isBroken(instrument)) {
            ImmersiveMelodiesAuraHandler.onScreenOpened(player, id);
        }
        return true;
    }

    /**
     * A broken instrument never counts as a performance. While unbroken sheet playback is active, wake EI's
     * mobile musician set if it has not yet published a mobile state for this player.
     */
    static boolean allowsSheetPerformance(ServerPlayer player, ItemStack instrument) {
        if (InstrumentDurability.isBroken(instrument)) {
            ImmersiveMelodiesAuraHandler.onExplicitClear(player);
            return false;
        }
        if (EffectiveInstrumentsAPI.getMobileState(player) == null) {
            ResourceLocation id = InstrumentIntegration.itemId(instrument);
            ImmersiveMelodiesAuraHandler.onScreenOpened(player, id);
            ImmersiveMelodiesAuraHandler.onScreenClosed(player, id);
        }
        return true;
    }
}
