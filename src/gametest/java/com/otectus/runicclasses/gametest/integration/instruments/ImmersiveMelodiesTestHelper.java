package com.otectus.runicclasses.gametest.integration.instruments;

import immersive_melodies.item.InstrumentItem;
import immersive_melodies.network.c2s.NoteBroadcastRequest;
import immersive_melodies.resources.ServerMelodyManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Test-only quarantine for Immersive Melodies 0.8.5. Call only when {@code immersive_melodies} is loaded. */
public final class ImmersiveMelodiesTestHelper {

    private ImmersiveMelodiesTestHelper() {}

    public static void startSheetPlayback(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof InstrumentItem)) return;
        CompoundTag tag = stack.getOrCreateTag();
        ResourceLocation melody = ServerMelodyManager.getRandomMelody();
        if (melody == null) melody = new ResourceLocation("immersive_melodies", "waltz");
        tag.putString(InstrumentItem.TAG_MELODY, melody.toString());
        tag.putLong(InstrumentItem.TAG_START_TIME, player.level().getGameTime());
        tag.remove(InstrumentItem.TAG_PAUSED_TIME);
        tag.putBoolean(InstrumentItem.TAG_PLAYING, true);
        tag.putIntArray(InstrumentItem.TAG_TRACKS, new int[]{0});
    }

    public static void setEnabledTracks(ItemStack stack, int... tracks) {
        stack.getOrCreateTag().putIntArray(InstrumentItem.TAG_TRACKS, tracks);
    }

    public static void pauseSheet(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof InstrumentItem item) {
            item.pause(stack, player.level());
        }
    }

    public static void sendFreePlayNote(ServerPlayer player, int tone, int velocity) {
        new NoteBroadcastRequest(tone, velocity).handle(player);
    }
}
