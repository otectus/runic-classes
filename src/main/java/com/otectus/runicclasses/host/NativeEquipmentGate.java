package com.otectus.runicclasses.host;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Equipment gate used when Runic Skills is absent ({@link #ALLOW_ALL}) or installed-but-broken
 * ({@link #FAIL_CLOSED}, so a broken Skills bridge never silently unlocks gated items).
 */
public final class NativeEquipmentGate implements EquipmentGate {

    public static final NativeEquipmentGate ALLOW_ALL = new NativeEquipmentGate(true);
    public static final NativeEquipmentGate FAIL_CLOSED = new NativeEquipmentGate(false);

    private final boolean allow;

    private NativeEquipmentGate(boolean allow) {
        this.allow = allow;
    }

    @Override
    public boolean isEnforcing() {
        return !allow;
    }

    @Override
    public boolean isHealthy() {
        return allow;
    }

    @Override
    public List<GateAction> refused(Player player, ItemStack stack, List<GateAction> actions) {
        return allow ? List.of() : new ArrayList<>(actions);
    }

    @Override
    public boolean allows(@Nullable Player player, ItemStack stack, GateAction action) {
        return allow && player != null;
    }

    @Override
    public Verdict inspect(Player player, ItemStack stack, GateAction action) {
        return allow
                ? Verdict.allow("no Runic Skills rule")
                : Verdict.deny("Runic Skills bridge degraded (fail-closed)", Map.of());
    }

    @Override
    public Verdict inspectAtLevelOne(ServerLevel level, ItemStack stack, GateAction action) {
        return allow
                ? Verdict.allow("no Runic Skills rule")
                : Verdict.deny("Runic Skills bridge degraded (fail-closed)", Map.of());
    }

    @Override
    public Map<String, Integer> itemRequirements(ResourceLocation itemId) {
        return Map.of();
    }
}
