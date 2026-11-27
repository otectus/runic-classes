package com.otectus.runicclasses.equipment;

import com.otectus.runicskills.common.capability.SkillCapability;
import com.otectus.runicskills.integration.lock.LockAction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Runic Skills decides whether a player may use a stack: this asks its stack-aware silent check
 * ({@link SkillCapability#canUseItemSilent(Player, ItemStack, LockAction)}), which applies stack
 * providers and typed gates as well as the item table. Nothing is cached: a verdict belongs to one
 * player, one stack and the moment it was asked.
 */
public final class EquipmentEligibility {

    private EquipmentEligibility() {}

    /** The actions in {@code actions} the player may not perform with {@code stack}; empty when all pass. */
    public static List<LockAction> refused(Player player, ItemStack stack, List<LockAction> actions) {
        List<LockAction> out = new ArrayList<>();
        SkillCapability skills = SkillCapability.get(player);
        if (skills == null) {
            out.addAll(actions);
            return out;
        }
        for (LockAction action : actions) {
            if (!skills.canUseItemSilent(player, stack, action)) out.add(action);
        }
        return out;
    }

    public static boolean allows(@Nullable Player player, ItemStack stack, LockAction action) {
        if (player == null) return false;
        SkillCapability skills = SkillCapability.get(player);
        return skills != null && skills.canUseItemSilent(player, stack, action);
    }
}
