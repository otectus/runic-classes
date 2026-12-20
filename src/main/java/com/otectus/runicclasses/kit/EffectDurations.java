package com.otectus.runicclasses.kit;

import com.otectus.runicclasses.RunicClasses;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;

/**
 * Rescales an effect instance's duration in place before vanilla stores it.
 * Surfaces degraded compatibility cleanly in diagnostics (LOW-03).
 */
public final class EffectDurations {

    private static Field duration;
    private static volatile boolean failed;
    private static volatile String failureReason = "";

    private EffectDurations() {}

    public static boolean isDegraded() {
        return failed;
    }

    public static String status() {
        return failed ? "degraded (" + failureReason + ")" : "ok";
    }

    public static void scale(MobEffectInstance instance, double factor) {
        if (instance == null || instance.isInfiniteDuration() || !Double.isFinite(factor) || factor <= 0 || factor == 1.0) return;
        int current = instance.getDuration();
        int scaled = (int) Math.max(1, Math.min(Integer.MAX_VALUE - 1, Math.round(current * factor)));
        set(instance, scaled);
    }

    private static void set(MobEffectInstance instance, int ticks) {
        if (failed) return;
        try {
            if (duration == null) duration = ObfuscationReflectionHelper.findField(MobEffectInstance.class, "f_19503_");
            duration.setInt(instance, ticks);
        } catch (RuntimeException | IllegalAccessException e) {
            failed = true;
            failureReason = e.toString();
            RunicClasses.LOGGER.warn("Effect durations cannot be adjusted ({}); duration Perks are inactive.", e.toString());
        }
    }
}
