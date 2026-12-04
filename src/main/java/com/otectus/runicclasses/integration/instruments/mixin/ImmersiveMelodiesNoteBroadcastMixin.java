package com.otectus.runicclasses.integration.instruments.mixin;

import com.otectus.runicclasses.integration.instruments.InstrumentIntegration;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Observes IM 0.8.5's genuine server free-play relay; the optional target is named and never remapped. */
@Pseudo
@Mixin(targets = "immersive_melodies.network.c2s.NoteBroadcastRequest", remap = false)
public abstract class ImmersiveMelodiesNoteBroadcastMixin {

    @Shadow public abstract int tone();
    @Shadow public abstract int velocity();

    @Inject(method = "handle(Lnet/minecraft/world/entity/player/Player;)V", at = @At("HEAD"), require = 0)
    private void runicclasses$observeFreePlay(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer) {
            InstrumentIntegration.immersiveFreePlayNote(serverPlayer, tone(), velocity());
        }
    }
}
