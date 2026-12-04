package com.otectus.runicclasses.gametest.integration.instruments;

import com.crims.effectiveinstruments.api.EffectiveInstrumentsAPI;
import com.crims.effectiveinstruments.aura.AuraManager;
import com.crims.effectiveinstruments.compat.immersivemelodies.ImmersiveMelodiesAuraHandler;
import com.crims.effectiveinstruments.durability.InstrumentDurability;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** Test-only quarantine for Effective Instruments 1.6.0. Call only when {@code effectiveinstruments} is loaded. */
public final class EffectiveInstrumentsTestHelper {

    private EffectiveInstrumentsTestHelper() {}

    public static int durability(ItemStack stack) {
        return InstrumentDurability.getCurrent(stack);
    }

    public static int maxDurability(ItemStack stack) {
        return InstrumentDurability.getMax(stack);
    }

    public static void setDurability(ItemStack stack, int durability) {
        InstrumentDurability.set(stack, durability);
    }

    public static boolean isBroken(ItemStack stack) {
        return InstrumentDurability.isBroken(stack);
    }

    public static boolean hasMobileState(ServerPlayer player) {
        return EffectiveInstrumentsAPI.getMobileState(player) != null;
    }

    @Nullable
    public static String mobileAuraId(ServerPlayer player) {
        EffectiveInstrumentsAPI.MobileState state = EffectiveInstrumentsAPI.getMobileState(player);
        return state == null ? null : state.auraId();
    }

    public static void clearPlayer(ServerPlayer player) {
        AuraManager.onInstrumentClose(player);
        ImmersiveMelodiesAuraHandler.onExplicitClear(player);
    }
}
