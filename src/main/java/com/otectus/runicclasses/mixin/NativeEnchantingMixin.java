package com.otectus.runicclasses.mixin;

import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.kit.Perks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native Forge enchanting-power bonus for Wizard's Scholar's Eye (+1 effective enchanting power)
 * when Runic Skills is absent. Completely inactive when Runic Skills is installed.
 */
@Mixin(EnchantmentMenu.class)
public abstract class NativeEnchantingMixin {

    @Unique
    private Player runicclasses$enchantUser;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("TAIL"))
    private void runicclasses$captureEnchantUser(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        this.runicclasses$enchantUser = inventory == null ? null : inventory.player;
    }

    @ModifyArg(
            method = "lambda$slotsChanged$0(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentCost(Lnet/minecraft/util/RandomSource;IILnet/minecraft/world/item/ItemStack;)I"
            ),
            index = 2,
            require = 1
    )
    private int runicclasses$nativeEnchantPower(int power) {
        Player player = this.runicclasses$enchantUser;
        if (player == null || Hosts.progression().isRunicSkills()) return power;
        if (!Perks.on(player, "cls_wizard_scholars_eye")) return power;
        int bonus = (int) Math.max(0, Math.min(16, Math.round(Perks.v("cls_wizard_scholars_eye", 0))));
        return power + bonus;
    }
}
