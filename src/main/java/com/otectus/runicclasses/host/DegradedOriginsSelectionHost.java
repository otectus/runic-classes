package com.otectus.runicclasses.host;

import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.service.RepickService;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Used when Origins IS installed in {@code ModList} but its adapter failed to link:
 * never opens a competing native selector or mutates player class state until repaired.
 */
final class DegradedOriginsSelectionHost implements SelectionHost {

    private final String reason;

    DegradedOriginsSelectionHost(String reason) {
        this.reason = reason;
    }

    @Override
    public String id() {
        return "origins(degraded)";
    }

    @Override
    public boolean isOrigins() {
        return true;
    }

    @Override
    public boolean isHealthy() {
        return false;
    }

    @Override
    public ClassHelper.Selection selection(Player player) {
        return new ClassHelper.Selection(ClassHelper.Kind.NO_CONTAINER, null, null);
    }

    @Override
    public boolean hasCompletedOtherLayers(ServerPlayer player) {
        return false;
    }

    @Override
    public boolean isValidChoice(ServerPlayer player, ResourceLocation classId) {
        return false;
    }

    @Override
    public boolean setClass(ServerPlayer player, ResourceLocation classId, boolean notifyChosen) {
        return false;
    }

    @Override
    public boolean clearClass(ServerPlayer player, boolean prompt) {
        return false;
    }

    @Override
    public RepickService.Result reopenSelection(ServerPlayer player, boolean fromOrb, @Nullable InteractionHand hand) {
        return new RepickService.Result(Component.translatable("message.runicclasses.orb.unavailable"));
    }

    @Override
    public List<ClassDefinitionValidator.Problem> validateSelectionLayer(Map<ResourceLocation, ClassDefinition> definitions) {
        return List.of(new ClassDefinitionValidator.Problem(
                ClassDefinitionValidator.Severity.WARNING,
                "Origins adapter degraded: " + reason));
    }
}
