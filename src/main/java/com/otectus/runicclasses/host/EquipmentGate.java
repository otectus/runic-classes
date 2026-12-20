package com.otectus.runicclasses.host;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Abstraction for item usage/equipment eligibility gating.
 * Delegates to Runic Skills when present; fails closed if Runic Skills is installed but broken;
 * answers "no Skills rule" (allowed) when Runic Skills is absent.
 */
public interface EquipmentGate {

    record Verdict(boolean allowed, String source, Map<String, Integer> requirements) {
        public static Verdict allow(String source) {
            return new Verdict(true, source, Map.of());
        }

        public static Verdict deny(String source, Map<String, Integer> requirements) {
            return new Verdict(false, source, requirements);
        }
    }

    boolean isEnforcing();

    boolean isHealthy();

    List<GateAction> refused(Player player, ItemStack stack, List<GateAction> actions);

    boolean allows(@Nullable Player player, ItemStack stack, GateAction action);

    Verdict inspect(Player player, ItemStack stack, GateAction action);

    /**
     * Evaluates an item against a fresh Level-1 survival baseline without modifying any real player's levels.
     */
    Verdict inspectAtLevelOne(ServerLevel level, ItemStack stack, GateAction action);

    Map<String, Integer> itemRequirements(ResourceLocation itemId);
}
