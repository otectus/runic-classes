package com.otectus.runicclasses.data;

import com.otectus.runicclasses.host.Hosts;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/**
 * Stable identifiers for Runic Classes. Kept completely free of optional-host classes (Origins / Runic Skills)
 * so bare Forge loads it safely while preserving the exact erased binary field signatures expected by
 * Runecraft Core ({@code ClassIds.CLASS_LAYER : Lnet/minecraft/resources/ResourceKey;}).
 */
public final class ClassIds {

    private ClassIds() {}

    public static final String MOD_ID = "runicclasses";

    public static final ResourceLocation CLASS_LAYER_ID = new ResourceLocation(MOD_ID, "class");

    /** The "no class" choice. A real, selectable option so neither Origins nor native selection blocks on it. */
    public static final ResourceLocation CLASSLESS = new ResourceLocation(MOD_ID, "classless");

    /** Origins' sentinel location for an unchosen layer. */
    public static final ResourceLocation EMPTY_ORIGIN_ID = new ResourceLocation("origins", "empty");

    /**
     * The third Origins layer ({@code runicclasses:class}, order 20). Erased field type is
     * {@code Lnet/minecraft/resources/ResourceKey;} for binary compatibility with Runecraft Core.
     */
    @SuppressWarnings("rawtypes")
    public static final ResourceKey CLASS_LAYER = Hosts.createClassLayerKey();

    @SuppressWarnings("rawtypes")
    public static final ResourceKey EMPTY_ORIGIN = Hosts.createEmptyOriginKey();

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    /** True for no origin at all and for Origins' empty sentinel. */
    public static boolean isEmpty(@Nullable ResourceKey<?> key) {
        return key == null || EMPTY_ORIGIN_ID.equals(key.location());
    }

    public static boolean isEmpty(@Nullable ResourceLocation id) {
        return id == null || EMPTY_ORIGIN_ID.equals(id);
    }
}
