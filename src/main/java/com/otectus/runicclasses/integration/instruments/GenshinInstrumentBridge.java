package com.otectus.runicclasses.integration.instruments;

import com.cstav.genshinstrument.block.partial.InstrumentBlockEntity;
import com.otectus.runicclasses.kit.BardPerformance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/** Typed quarantine and version detector for Genshin Instruments 5.0 (Forge) and 5.2+ (Architectury). */
final class GenshinInstrumentBridge {

    enum ApiMode {
        GI_52_ARCHITECTURY,
        GI_50_FORGE,
        UNSUPPORTED
    }

    private static final Logger LOGGER = LoggerFactory.getLogger("runicclasses");
    private static final String NOTE_EVENT_CLASS = "com.cstav.genshinstrument.event.NoteSoundPlayedEvent";
    private static final String ARCH_EVENT_CLASS = "dev.architectury.event.Event";

    private GenshinInstrumentBridge() {}

    static void init() {
        ClassLoader cl = GenshinInstrumentBridge.class.getClassLoader();
        ApiMode mode = detectApiMode(cl);
        switch (mode) {
            case GI_52_ARCHITECTURY -> {
                if (Genshin52ArchitecturyBridge.register()) {
                    LOGGER.info("Genshin Instruments 5.2+ Architectury hook active for Bard performance");
                }
            }
            case GI_50_FORGE -> {
                Genshin50ForgeBridge.register();
                LOGGER.info("Genshin Instruments 5.0 Forge EventBus hook active for Bard performance");
            }
            case UNSUPPORTED -> LOGGER.warn(
                    "Genshin Instruments detected, but NoteSoundPlayedEvent API is incompatible; Bard GI tracking disabled");
        }
    }

    static ApiMode detectApiMode(ClassLoader cl) {
        try {
            Class<?> noteEvent = Class.forName(NOTE_EVENT_CLASS, false, cl);
            Class<?> archEvent = null;
            if (noteEvent.isInterface()) {
                try {
                    archEvent = Class.forName(ARCH_EVENT_CLASS, false, cl);
                } catch (ClassNotFoundException ignored) {
                }
            }
            return classifyApiMode(noteEvent, archEvent);
        } catch (ClassNotFoundException | LinkageError e) {
            return ApiMode.UNSUPPORTED;
        }
    }

    static ApiMode classifyApiMode(Class<?> noteEvent, Class<?> archEvent) {
        if (noteEvent == null) return ApiMode.UNSUPPORTED;
        if (noteEvent.isInterface()) {
            return archEvent != null ? ApiMode.GI_52_ARCHITECTURY : ApiMode.UNSUPPORTED;
        }
        if (Event.class.isAssignableFrom(noteEvent)) {
            return ApiMode.GI_50_FORGE;
        }
        return ApiMode.UNSUPPORTED;
    }

    static void recordValidatedNote(Level level,
                                    boolean byPlayer,
                                    Object rawEntity,
                                    Optional<InteractionHand> handOpt,
                                    boolean isItemInstrument,
                                    boolean isBlockInstrument,
                                    ResourceLocation instrumentId,
                                    BlockPos metaPos,
                                    Predicate<Player> isOpenCheck,
                                    Function<Player, BlockPos> openBlockPosGetter) {
        if (level == null || level.isClientSide() || !byPlayer || instrumentId == null) return;
        if (!(rawEntity instanceof ServerPlayer player)) return;
        if (!validOpenSession(player, handOpt, isItemInstrument, isBlockInstrument, instrumentId, metaPos,
                isOpenCheck, openBlockPosGetter)) {
            return;
        }
        BardPerformance.recordValidatedBeat(player, player.level().getGameTime());
    }

    /** GI trusts note metadata; bind it back to the server-owned open state and held/world object. */
    private static boolean validOpenSession(ServerPlayer player,
                                            Optional<InteractionHand> handOpt,
                                            boolean isItemInstrument,
                                            boolean isBlockInstrument,
                                            ResourceLocation instrumentId,
                                            BlockPos metaPos,
                                            Predicate<Player> isOpenCheck,
                                            Function<Player, BlockPos> openBlockPosGetter) {
        if (!isOpenCheck.test(player)) return false;
        if (isItemInstrument) {
            InteractionHand hand = handOpt != null ? handOpt.orElse(null) : null;
            if (hand == null) return false;
            ItemStack held = player.getItemInHand(hand);
            return !held.isEmpty() && InstrumentIntegration.mayPerform(player, held)
                    && !InstrumentIntegration.isBroken(held)
                    && instrumentId.equals(BuiltInRegistries.ITEM.getKey(held.getItem()));
        }
        if (!isBlockInstrument) return false;
        BlockPos open = openBlockPosGetter.apply(player);
        if (open == null || !open.equals(metaPos) || player.distanceToSqr(open.getCenter()) > 64.0) return false;
        if (!(player.level().getBlockEntity(open) instanceof InstrumentBlockEntity)) return false;
        return instrumentId.equals(BuiltInRegistries.BLOCK.getKey(player.level().getBlockState(open).getBlock()));
    }
}
