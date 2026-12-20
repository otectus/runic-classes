package com.otectus.runicclasses.service;

import com.otectus.runicclasses.host.Hosts;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

import javax.annotation.Nullable;

/**
 * Re-opening or clearing class selection for the Class Orb and operator commands.
 * Delegates to Origins when installed, or {@link com.otectus.runicclasses.host.NativeSelectionHost}
 * on standalone Forge.
 */
public final class RepickService {

    public record Result(@Nullable Component refusal) {
        public boolean ok() {
            return refusal == null;
        }
    }

    private RepickService() {}

    public static Result repick(ServerPlayer player, boolean fromOrb) {
        return repick(player, fromOrb, InteractionHand.MAIN_HAND);
    }

    public static Result repick(ServerPlayer player, boolean fromOrb, @Nullable InteractionHand hand) {
        return Hosts.selection().reopenSelection(player, fromOrb, hand);
    }

    public static boolean clear(ServerPlayer player, boolean prompt) {
        return Hosts.selection().clearClass(player, prompt);
    }
}
