package com.otectus.runicclasses.integration.origins;

import com.otectus.runicclasses.data.ClassIds;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import io.github.edwinmindcraft.origins.api.registry.OriginsDynamicRegistries;
import net.minecraft.resources.ResourceKey;

/**
 * Isolated Origins key factory loaded reflectively by {@link com.otectus.runicclasses.host.Hosts}
 * only when Origins is installed. Keeps Origins classes completely out of {@link ClassIds}.
 */
public final class OriginsKeyFactory {

    private OriginsKeyFactory() {}

    public static ResourceKey<OriginLayer> classLayer() {
        return ResourceKey.create(OriginsDynamicRegistries.LAYERS_REGISTRY, ClassIds.CLASS_LAYER_ID);
    }

    public static ResourceKey<Origin> emptyOrigin() {
        return ResourceKey.create(OriginsDynamicRegistries.ORIGINS_REGISTRY, ClassIds.EMPTY_ORIGIN_ID);
    }

    public static ResourceKey<Origin> originKey(net.minecraft.resources.ResourceLocation id) {
        return ResourceKey.create(OriginsDynamicRegistries.ORIGINS_REGISTRY, id);
    }
}
