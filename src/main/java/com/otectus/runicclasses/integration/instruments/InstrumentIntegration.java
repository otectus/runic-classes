package com.otectus.runicclasses.integration.instruments;

import com.otectus.runicclasses.equipment.EquipmentEligibility;
import com.otectus.runicclasses.kit.BardPerformance;
import com.otectus.runicskills.integration.lock.LockAction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/** Optional, server-only instrument integrations; provider classes link only when their mod is loaded. */
public final class InstrumentIntegration {

    private static boolean genshin;
    private static boolean melodies;
    private static boolean effective;

    private InstrumentIntegration() {}

    public static void init() {
        ModList mods = ModList.get();
        genshin = mods.isLoaded("genshinstrument");
        melodies = mods.isLoaded("immersive_melodies");
        effective = mods.isLoaded("effectiveinstruments");
        if (genshin) GenshinInstrumentBridge.init();
    }

    /** Genuine vanilla use start; merely holding a horn does not count. */
    public static void itemUseStarted(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof InstrumentItem && mayPerform(player, stack)) {
            BardPerformance.recordValidatedBeat(player, player.level().getGameTime());
        }
    }

    /** Called at the existing ten-tick class-kit cadence. */
    public static void periodicTick(ServerPlayer player, long now) {
        if (melodies) ImmersiveMelodiesBridge.tick(player, now, effective);
    }

    /** Entry point for the optional IM packet observer mixin. */
    public static void immersiveFreePlayNote(ServerPlayer player, int tone, int velocity) {
        if (!melodies || tone < 0 || tone > 127 || velocity <= 0 || velocity > 127) return;
        ItemStack instrument = ImmersiveMelodiesBridge.heldInstrument(player);
        if (instrument.isEmpty() || !mayPerform(player, instrument)) return;
        if (effective && !EffectiveInstrumentsBridge.processFreePlayNote(player, instrument)) return;
        BardPerformance.recordValidatedBeat(player, player.level().getGameTime());
    }

    static boolean mayPerform(ServerPlayer player, ItemStack stack) {
        return EquipmentEligibility.allows(player, stack, LockAction.USE);
    }

    static boolean isBroken(ItemStack stack) {
        return effective && EffectiveInstrumentsBridge.isBroken(stack);
    }

    static net.minecraft.resources.ResourceLocation itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }
}
