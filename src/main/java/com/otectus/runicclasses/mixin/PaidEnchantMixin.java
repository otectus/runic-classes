package com.otectus.runicclasses.mixin;

import com.otectus.runicclasses.perk.handlers.WizardPerks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Verifies genuinely paid vanilla enchanting-table operations for Wizard's Spell Economy fallback (HIGH-08).
 * Never fires on creative enchants, failed clicks, or seed-only mutations without spent XP levels.
 */
@Mixin(EnchantmentMenu.class)
public abstract class PaidEnchantMixin {

    @Unique
    private int runicclasses$levelsBefore = -1;

    @Inject(method = "clickMenuButton", at = @At("HEAD"))
    private void runicclasses$beforeEnchantClick(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer sp && !sp.level().isClientSide() && !sp.getAbilities().instabuild) {
            this.runicclasses$levelsBefore = sp.experienceLevel;
        } else {
            this.runicclasses$levelsBefore = -1;
        }
    }

    @Inject(method = "clickMenuButton", at = @At("RETURN"))
    private void runicclasses$afterEnchantClick(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        int before = this.runicclasses$levelsBefore;
        this.runicclasses$levelsBefore = -1;
        if (before < 0 || !Boolean.TRUE.equals(cir.getReturnValue())) return;
        if (!(player instanceof ServerPlayer sp) || sp.level().isClientSide() || sp.getAbilities().instabuild) return;
        int spent = before - sp.experienceLevel;
        if (spent > 0) {
            WizardPerks.onPaidEnchant(sp, spent);
        }
    }
}
