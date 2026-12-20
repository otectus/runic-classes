package com.otectus.runicclasses.integration.origins;

import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.host.SelectionHost;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.service.ClassReconciler;
import com.otectus.runicclasses.service.RepickService;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import io.github.edwinmindcraft.origins.api.OriginsAPI;
import io.github.edwinmindcraft.origins.api.capabilities.IOriginContainer;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import io.github.edwinmindcraft.origins.common.OriginsCommon;
import io.github.edwinmindcraft.origins.common.network.S2COpenOriginScreen;
import net.minecraft.core.MappedRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Origins Forge selection host. Loaded reflectively only when {@code origins} is installed.
 */
public final class OriginsSelectionHost implements SelectionHost {

    private final ResourceKey<OriginLayer> layerKey = OriginsKeyFactory.classLayer();
    private final ResourceKey<Origin> emptyKey = OriginsKeyFactory.emptyOrigin();

    @Override
    public String id() {
        return "origins";
    }

    @Override
    public boolean isOrigins() {
        return true;
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    @Override
    public ClassHelper.Selection selection(Player player) {
        IOriginContainer container = IOriginContainer.get(player).resolve().orElse(null);
        if (container == null) return new ClassHelper.Selection(ClassHelper.Kind.NO_CONTAINER, null, null);
        ResourceKey<Origin> key;
        try {
            key = container.getOrigin(layerKey);
        } catch (RuntimeException e) {
            return new ClassHelper.Selection(ClassHelper.Kind.NO_CONTAINER, null, null);
        }
        if (key == null || ClassIds.EMPTY_ORIGIN_ID.equals(key.location())) {
            return new ClassHelper.Selection(ClassHelper.Kind.EMPTY, null, null);
        }
        ResourceLocation origin = key.location();
        ClassDefinition def = ClassDataManager.forLevel(player.level()).byOrigin(origin);
        if (def == null) return new ClassHelper.Selection(ClassHelper.Kind.UNKNOWN, origin, null);
        return new ClassHelper.Selection(def.isClassless() ? ClassHelper.Kind.CLASSLESS : ClassHelper.Kind.CLASS, origin, def);
    }

    @Override
    public boolean hasCompletedOtherLayers(ServerPlayer player) {
        IOriginContainer container = IOriginContainer.get(player).resolve().orElse(null);
        return container != null && container.hasAllOrigins() && container.hasOrigin(layerKey);
    }

    @Override
    public boolean isValidChoice(ServerPlayer player, ResourceLocation classId) {
        ClassDefinition def = ClassDataManager.server().byId(classId);
        if (def == null) return false;
        OriginLayer layer = OriginsAPI.getLayersRegistry().get(layerKey.location());
        return layer != null && layer.contains(def.origin());
    }

    @Override
    public boolean setClass(ServerPlayer player, ResourceLocation classId, boolean notifyChosen) {
        ClassDefinition def = ClassDataManager.server().byId(classId);
        OriginLayer layer = OriginsAPI.getLayersRegistry().get(layerKey.location());
        if (def == null || layer == null || !layer.contains(def.origin())) return false;
        IOriginContainer container = IOriginContainer.get(player).resolve().orElse(null);
        if (container == null) return false;
        boolean hadAll = container.hadAllOrigins();
        ResourceKey<Origin> targetKey = OriginsKeyFactory.originKey(def.origin());
        container.setOrigin(layerKey, targetKey);
        if (notifyChosen) container.onChosen(targetKey, hadAll);
        OriginsCommon.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), container.getSynchronizationPacket());
        container.synchronize();
        ClassState state = RCCapabilities.get(player);
        if (state != null) {
            state.selectedId = def.origin().toString();
            state.selectionHost = "origins";
            state.selectionEpoch++;
        }
        ClassReconciler.reconcile(player);
        return true;
    }

    @Override
    public boolean clearClass(ServerPlayer player, boolean prompt) {
        IOriginContainer container = IOriginContainer.get(player).resolve().orElse(null);
        if (container == null) return false;
        container.setOrigin(layerKey, emptyKey);
        PacketDistributor.PacketTarget target = PacketDistributor.PLAYER.with(() -> player);
        OriginsCommon.CHANNEL.send(target, container.getSynchronizationPacket());
        if (prompt) OriginsCommon.CHANNEL.send(target, new S2COpenOriginScreen(false));
        container.synchronize();
        ClassState state = RCCapabilities.get(player);
        if (state != null) {
            state.selectedId = "";
            state.selectionHost = "origins";
            state.selectionEpoch++;
        }
        ClassReconciler.reconcile(player);
        return true;
    }

    @Override
    public RepickService.Result reopenSelection(ServerPlayer player, boolean fromOrb, @Nullable InteractionHand hand) {
        IOriginContainer container = IOriginContainer.get(player).resolve().orElse(null);
        ClassState state = RCCapabilities.get(player);
        if (container == null || state == null) {
            return new RepickService.Result(Component.translatable("message.runicclasses.orb.unavailable"));
        }
        long now = player.level().getGameTime();
        if (fromOrb) {
            if (!RCServerConfig.get(RCServerConfig.ALLOW_REPICK, true)) {
                return new RepickService.Result(Component.translatable("message.runicclasses.orb.disabled"));
            }
            if (!container.hasAllOrigins() || !container.hasOrigin(layerKey)) {
                return new RepickService.Result(Component.translatable("message.runicclasses.orb.incomplete"));
            }
            int cooldown = RCServerConfig.get(RCServerConfig.REPICK_COOLDOWN_TICKS, 0);
            if (cooldown > 0 && state.lastRepickGameTime != Long.MIN_VALUE) {
                long remaining = state.lastRepickGameTime + cooldown - now;
                if (remaining > 0) {
                    return new RepickService.Result(Component.translatable("message.runicclasses.orb.cooldown", (remaining + 19) / 20));
                }
            }
        }
        container.setOrigin(layerKey, emptyKey);
        container.checkAutoChoosingLayers(false);
        PacketDistributor.PacketTarget target = PacketDistributor.PLAYER.with(() -> player);
        OriginsCommon.CHANNEL.send(target, container.getSynchronizationPacket());
        OriginsCommon.CHANNEL.send(target, new S2COpenOriginScreen(false));
        container.synchronize();
        if (fromOrb) state.lastRepickGameTime = now;
        state.selectedId = "";
        state.selectionHost = "origins";
        state.selectionEpoch++;
        ClassReconciler.reconcile(player);
        return new RepickService.Result(null);
    }

    @Override
    public List<ClassDefinitionValidator.Problem> validateSelectionLayer(Map<ResourceLocation, ClassDefinition> definitions) {
        List<ClassDefinitionValidator.Problem> problems = new ArrayList<>();
        MappedRegistry<Origin> origins;
        MappedRegistry<OriginLayer> layers;
        try {
            origins = OriginsAPI.getOriginsRegistry();
            layers = OriginsAPI.getLayersRegistry();
        } catch (RuntimeException e) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.WARNING,
                    "Origins registries are not available yet: " + e.getMessage()));
            return problems;
        }
        OriginLayer layer = layers.get(layerKey.location());
        if (layer == null) {
            problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.WARNING,
                    "the class layer " + layerKey.location() + " is not loaded; no one will be asked for a class"));
            return problems;
        }
        for (ClassDefinition def : definitions.values()) {
            if (!origins.containsKey(def.origin())) {
                problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.WARNING,
                        def.id() + ": origin " + def.origin() + " is not loaded"));
            } else if (!layer.contains(def.origin())) {
                problems.add(new ClassDefinitionValidator.Problem(ClassDefinitionValidator.Severity.WARNING,
                        def.id() + ": origin " + def.origin() + " is not in the class layer"));
            }
        }
        return problems;
    }
}
