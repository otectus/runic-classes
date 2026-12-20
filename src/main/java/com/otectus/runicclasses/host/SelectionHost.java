package com.otectus.runicclasses.host;

import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.service.RepickService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Abstraction for where the player's chosen class lives and how selection screens open.
 * Implemented by Origins when installed, and by {@link NativeSelectionHost} on standalone Forge.
 */
public interface SelectionHost {

    String id();

    boolean isOrigins();

    boolean isHealthy();

    ClassHelper.Selection selection(Player player);

    boolean hasCompletedOtherLayers(ServerPlayer player);

    boolean isValidChoice(ServerPlayer player, ResourceLocation classId);

    boolean setClass(ServerPlayer player, ResourceLocation classId, boolean notifyChosen);

    boolean clearClass(ServerPlayer player, boolean prompt);

    RepickService.Result reopenSelection(ServerPlayer player, boolean fromOrb, @Nullable InteractionHand hand);

    List<ClassDefinitionValidator.Problem> validateSelectionLayer(Map<ResourceLocation, ClassDefinition> definitions);

    /** Called on server login after definitions and state have synced. */
    default void onPlayerLogin(ServerPlayer player) {}

    /** Called when a player disconnects to clear any short-lived server selection nonces. */
    default void onPlayerLogout(ServerPlayer player) {}

    /** Clears all transient state on server stop. */
    default void clearAll() {}
}
