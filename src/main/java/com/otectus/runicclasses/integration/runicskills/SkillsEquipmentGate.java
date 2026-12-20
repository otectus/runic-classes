package com.otectus.runicclasses.integration.runicskills;

import com.mojang.authlib.GameProfile;
import com.otectus.runicclasses.host.EquipmentGate;
import com.otectus.runicclasses.host.GateAction;
import com.otectus.runicskills.common.capability.SkillCapability;
import com.otectus.runicskills.integration.lock.LockAction;
import com.otectus.runicskills.integration.lock.LockAudit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Runic Skills equipment gate adapter. Loaded reflectively only when {@code runicskills} is installed.
 */
public final class SkillsEquipmentGate implements EquipmentGate {

    private static final EnumMap<GateAction, LockAction> ACTION_MAP = new EnumMap<>(GateAction.class);

    static {
        for (GateAction action : GateAction.values()) {
            try {
                ACTION_MAP.put(action, LockAction.valueOf(action.name()));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    @Override
    public boolean isEnforcing() {
        return true;
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    @Override
    public List<GateAction> refused(Player player, ItemStack stack, List<GateAction> actions) {
        List<GateAction> out = new ArrayList<>();
        SkillCapability skills = SkillCapability.get(player);
        if (skills == null) {
            out.addAll(actions);
            return out;
        }
        for (GateAction action : actions) {
            LockAction mapped = ACTION_MAP.get(action);
            if (mapped == null || !skills.canUseItemSilent(player, stack, mapped)) out.add(action);
        }
        return out;
    }

    @Override
    public boolean allows(@Nullable Player player, ItemStack stack, GateAction action) {
        if (player == null) return false;
        SkillCapability skills = SkillCapability.get(player);
        LockAction mapped = ACTION_MAP.get(action);
        return skills != null && mapped != null && skills.canUseItemSilent(player, stack, mapped);
    }

    @Override
    public Verdict inspect(Player player, ItemStack stack, GateAction action) {
        SkillCapability skills = SkillCapability.get(player);
        LockAction mapped = ACTION_MAP.get(action);
        if (skills == null || mapped == null) {
            return Verdict.deny("Runic Skills capability unavailable", Map.of());
        }
        boolean ok = skills.canUseItemSilent(player, stack, mapped);
        if (ok) return Verdict.allow("Runic Skills canUseItemSilent");
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Map<String, Integer> reqs = id == null ? Map.of() : LockAudit.requirements(id.toString());
        return Verdict.deny(reqs.isEmpty() ? "Runic Skills stack/typed gate" : "Runic Skills item gate", reqs);
    }

    private static final GameProfile LEVEL_ONE_AUDIT_PROFILE = new GameProfile(
            UUID.fromString("00000000-0000-4000-8000-72756e696331"), "RCLevel1Audit");

    @Override
    public Verdict inspectAtLevelOne(ServerLevel level, ItemStack stack, GateAction action) {
        LockAction mapped = ACTION_MAP.get(action);
        if (mapped == null) return Verdict.deny("unsupported LockAction " + action, Map.of());
        FakePlayer probe = FakePlayerFactory.get(level, LEVEL_ONE_AUDIT_PROFILE);
        probe.setGameMode(GameType.SURVIVAL);
        SkillCapability fresh = new SkillCapability();
        boolean ok = fresh.canUseItemSilent(probe, stack, mapped);
        if (ok) return Verdict.allow("Runic Skills Level-1 baseline");
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Map<String, Integer> reqs = id == null ? Map.of() : LockAudit.requirements(id.toString());
        return Verdict.deny(reqs.isEmpty() ? "Runic Skills Level-1 stack/typed gate" : "Runic Skills Level-1 item gate", reqs);
    }

    @Override
    public Map<String, Integer> itemRequirements(ResourceLocation itemId) {
        return itemId == null ? Map.of() : LockAudit.requirements(itemId.toString());
    }
}
