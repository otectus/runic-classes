package com.otectus.runicclasses.integration.irons;

import com.otectus.runicclasses.RunicClasses;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;

/**
 * Iron's Spells 'n Spellbooks optional bridge.
 * Exposes one unified {@link #active()} decision for attributes, casts, and refunds (MED-04),
 * and separates full-mana no-ops from absent bridge fallbacks (HIGH-08).
 */
public final class IronsSpellsBridge {

    public static final String MOD_ID = "irons_spellbooks";

    public interface Impl {
        boolean addManaFraction(ServerPlayer player, double fraction);

        boolean hasRefundableCooldown(ServerPlayer player, String spellId, double fraction);

        boolean refundCooldown(ServerPlayer player, String spellId, double fraction);

        @Nullable
        String spellIdOf(DamageSource source);
    }

    private static volatile Impl impl;
    private static volatile boolean degraded;
    private static volatile String failureReason = "";
    private static Boolean loaded;

    private IronsSpellsBridge() {}

    public static boolean isLoaded() {
        Boolean cached = loaded;
        if (cached == null) {
            cached = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
            loaded = cached;
        }
        return cached;
    }

    public static void init() {
        if (!isLoaded()) return;
        try {
            Class.forName("com.otectus.runicclasses.integration.irons.IronsSpellsEvents").getMethod("install").invoke(null);
            degraded = false;
            failureReason = "";
            RunicClasses.LOGGER.info("Iron's Spells found: caster class Perks and Powers use their spell branches.");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            impl = null;
            degraded = true;
            failureReason = e.toString();
            RunicClasses.LOGGER.error("Iron's Spells is installed but its class bridge failed to load; caster classes use their vanilla fallbacks.", e);
        }
    }

    static void install(Impl implementation) {
        impl = implementation;
    }

    public static boolean active() {
        return impl != null;
    }

    public static boolean isDegraded() {
        return degraded;
    }

    public static String status() {
        if (active()) return "active";
        if (degraded) return "degraded (" + failureReason + ")";
        return "absent";
    }

    public static boolean addManaFraction(ServerPlayer player, double fraction) {
        Impl current = impl;
        return current != null && current.addManaFraction(player, fraction);
    }

    public static boolean hasRefundableCooldown(ServerPlayer player, @Nullable String spellId, double fraction) {
        Impl current = impl;
        return current != null && spellId != null && current.hasRefundableCooldown(player, spellId, fraction);
    }

    public static boolean refundCooldown(ServerPlayer player, String spellId, double fraction) {
        Impl current = impl;
        return current != null && current.refundCooldown(player, spellId, fraction);
    }

    @Nullable
    public static String spellIdOf(DamageSource source) {
        Impl current = impl;
        return current == null ? null : current.spellIdOf(source);
    }
}
