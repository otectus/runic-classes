package com.otectus.runicclasses.mixin;

import com.otectus.runicclasses.host.Hosts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Native Forge wear-avoidance hook for Quartermaster, native Keen Edge, and native Steady Hands.
 * Completely inactive when Runic Skills is installed (Runic Skills' {@code WearAvoidance} owns wear then).
 */
@Mixin(ItemStack.class)
public abstract class NativeWearMixin {

    @ModifyVariable(
            method = "hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private int runicclasses$nativeWearAvoidance(int amount, int unusedAmount, RandomSource random, ServerPlayer user) {
        if (user == null || amount <= 0 || Hosts.progression().isRunicSkills()) return amount;
        double chance = Hosts.progression().nativeWearAvoidance(user, (ItemStack) (Object) this);
        if (chance <= 0.0) return amount;
        int kept = 0;
        for (int i = 0; i < amount; i++) {
            if (random.nextDouble() >= chance) kept++;
        }
        return kept;
    }
}
