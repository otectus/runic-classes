package com.otectus.runicclasses.client;

import com.otectus.runicclasses.data.ClassIds;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Registers client item model predicates for the Ranger's Hazel Bow ({@code minecraft:pulling}
 * and {@code minecraft:pull}) once during {@code FMLClientSetupEvent} (§4 Rendering and animation).
 */
public final class StarterItemProperties {

    private static final ResourceLocation PULL = new ResourceLocation("minecraft", "pull");
    private static final ResourceLocation PULLING = new ResourceLocation("minecraft", "pulling");

    private StarterItemProperties() {}

    public static void register() {
        Item bow = ForgeRegistries.ITEMS.getValue(ClassIds.id("hazel_bow"));
        if (bow == null || bow == Items.AIR) return;
        ItemProperties.register(bow, PULL, (stack, level, entity, seed) -> {
            if (entity == null || entity.getUseItem() != stack) return 0.0F;
            float elapsed = (float) (stack.getUseDuration() - entity.getUseItemRemainingTicks());
            return Mth.clamp(elapsed / 20.0F, 0.0F, 1.0F);
        });
        ItemProperties.register(bow, PULLING, (stack, level, entity, seed) ->
                entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
    }
}
