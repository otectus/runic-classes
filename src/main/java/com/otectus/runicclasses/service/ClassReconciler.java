package com.otectus.runicclasses.service;

import com.otectus.runicclasses.RunicClasses;
import com.otectus.runicclasses.config.RCCommonConfig;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.state.ClassState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Facade delegating class reconciliation to {@link ClassTransition}.
 * Host-independent: contains zero direct Runic Skills or Origins imports.
 */
public final class ClassReconciler {

    private ClassReconciler() {}

    public static boolean reconcile(ServerPlayer player) {
        return ClassTransition.reconcile(player);
    }

    public static boolean matches(ClassState state, ClassDefinition def) {
        if (!def.id().toString().equals(state.appliedClass)) return false;
        if (def.primary() == null || def.secondary() == null) return false;
        if (!def.primary().getPath().equals(state.appliedPrimary)) return false;
        if (!def.secondary().getPath().equals(state.appliedSecondary)) return false;
        if (def.startLevel() != state.appliedStartLevel || def.capBonus() != state.appliedCapBonus) return false;
        return perkPaths(def).equals(state.appliedPerks) && powerPaths(def).equals(state.appliedPowers);
    }

    public static void onRespec(ServerPlayer player) {
        ClassTransition.onRespec(player);
    }

    public static void forget(UUID player) {
        ClassTransition.forget(player);
    }

    private static List<String> perkPaths(ClassDefinition def) {
        List<String> out = new ArrayList<>();
        for (ClassDefinition.PerkBinding binding : def.perks()) out.add(binding.path());
        return out;
    }

    private static List<String> powerPaths(ClassDefinition def) {
        List<String> out = new ArrayList<>();
        if (def.powers() != null) for (ResourceLocation id : def.powers().all()) out.add(id.getPath());
        return out;
    }

    static void log(String message, Object... args) {
        if (RCCommonConfig.debug()) RunicClasses.LOGGER.info(message, args);
        else RunicClasses.LOGGER.debug(message, args);
    }
}
