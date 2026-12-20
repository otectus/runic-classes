package com.otectus.runicclasses.integration.instruments;

import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Quarantined Architectury callback adapter for Genshin Instruments 5.2+, where played-note hooks are
 * {@code dev.architectury.event.Event} interfaces rather than Forge {@code Event} subclasses.
 */
final class Genshin52ArchitecturyBridge {

    private static final Logger LOGGER = LoggerFactory.getLogger("runicclasses");

    private static final String NOTE_EVENT = "com.cstav.genshinstrument.event.NoteSoundPlayedEvent";
    private static final String HELD_EVENT = "com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent";
    private static final String HELD_ARGS = HELD_EVENT + "$HeldNoteSoundPlayedEventArgs";
    private static final String BASE_ARGS = "com.cstav.genshinstrument.event.InstrumentPlayedEvent$InstrumentPlayedEventArgs";
    private static final String ENTITY_INFO = BASE_ARGS + "$EntityInfo";
    private static final String ENTITY_DATA = "com.cstav.genshinstrument.util.InstrumentEntityData";
    private static final String ARCH_EVENT = "dev.architectury.event.Event";
    private static final String ARCH_RESULT = "dev.architectury.event.EventResult";

    private Genshin52ArchitecturyBridge() {}

    static boolean register() {
        try {
            ClassLoader cl = Genshin52ArchitecturyBridge.class.getClassLoader();
            Handles h = resolveHandles(cl);
            registerHandlers(cl, h, player -> invokeIsOpen(h.dataIsOpen, player),
                    player -> invokeBlockPos(h.dataBlockPos, player));
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Runic Classes could not bind Genshin Instruments 5.2+ Architectury events; Bard GI tracking inactive", e);
            return false;
        }
    }

    static final class Handles {
        final Class<?> noteInterface;
        final Object noteEventBus;
        final Class<?> heldInterface;
        final Object heldEventBus;
        final Method registerMethod;
        final Object eventResultPass;
        final Method argsLevel;
        final Method argsByPlayer;
        final Method argsEntityInfo;
        final Method argsSoundMeta;
        final Field heldPhase;
        final Field infoEntity;
        final Field infoHand;
        final Method infoIsItem;
        final Method infoIsBlock;
        final Method dataIsOpen;
        final Method dataBlockPos;

        Handles(Class<?> noteInterface, Object noteEventBus, Class<?> heldInterface, Object heldEventBus,
                Method registerMethod, Object eventResultPass,
                Method argsLevel, Method argsByPlayer, Method argsEntityInfo, Method argsSoundMeta,
                Field heldPhase, Field infoEntity, Field infoHand, Method infoIsItem, Method infoIsBlock,
                Method dataIsOpen, Method dataBlockPos) {
            this.noteInterface = noteInterface;
            this.noteEventBus = noteEventBus;
            this.heldInterface = heldInterface;
            this.heldEventBus = heldEventBus;
            this.registerMethod = registerMethod;
            this.eventResultPass = eventResultPass;
            this.argsLevel = argsLevel;
            this.argsByPlayer = argsByPlayer;
            this.argsEntityInfo = argsEntityInfo;
            this.argsSoundMeta = argsSoundMeta;
            this.heldPhase = heldPhase;
            this.infoEntity = infoEntity;
            this.infoHand = infoHand;
            this.infoIsItem = infoIsItem;
            this.infoIsBlock = infoIsBlock;
            this.dataIsOpen = dataIsOpen;
            this.dataBlockPos = dataBlockPos;
        }
    }

    static Handles resolveHandles(ClassLoader cl) throws ReflectiveOperationException {
        Class<?> noteIface = Class.forName(NOTE_EVENT, true, cl);
        Class<?> heldIface = Class.forName(HELD_EVENT, true, cl);
        Class<?> heldArgs = Class.forName(HELD_ARGS, true, cl);
        Class<?> baseArgs = Class.forName(BASE_ARGS, true, cl);
        Class<?> entityInfo = Class.forName(ENTITY_INFO, true, cl);
        Class<?> archEvent = Class.forName(ARCH_EVENT, true, cl);
        Class<?> archResult = Class.forName(ARCH_RESULT, true, cl);
        Class<?> entityData = Class.forName(ENTITY_DATA, true, cl);

        return new Handles(
                noteIface,
                noteIface.getField("EVENT").get(null),
                heldIface,
                heldIface.getField("EVENT").get(null),
                archEvent.getMethod("register", Object.class),
                archResult.getMethod("pass").invoke(null),
                baseArgs.getMethod("level"),
                baseArgs.getMethod("isByPlayer"),
                baseArgs.getMethod("entityInfo"),
                baseArgs.getMethod("soundMeta"),
                heldArgs.getField("phase"),
                entityInfo.getField("entity"),
                entityInfo.getField("hand"),
                entityInfo.getMethod("isItemInstrument"),
                entityInfo.getMethod("isBlockInstrument"),
                entityData.getMethod("isOpen", Player.class),
                entityData.getMethod("getBlockPos", Player.class));
    }

    static void registerHandlers(ClassLoader cl, Handles h,
                                 Predicate<Player> isOpenCheck,
                                 Function<Player, BlockPos> blockPosGetter) throws ReflectiveOperationException {
        Object noteProxy = Proxy.newProxyInstance(cl, new Class<?>[]{h.noteInterface}, (proxy, method, args) -> {
            if (args != null && args.length == 1 && args[0] != null) {
                dispatchPlayed(h, args[0], isOpenCheck, blockPosGetter);
            }
            return methodReturnDefault(method.getReturnType(), h.eventResultPass);
        });
        Object heldProxy = Proxy.newProxyInstance(cl, new Class<?>[]{h.heldInterface}, (proxy, method, args) -> {
            if (args != null && args.length == 1 && args[0] != null && isAttackPhase(h.heldPhase, args[0])) {
                dispatchPlayed(h, args[0], isOpenCheck, blockPosGetter);
            }
            return methodReturnDefault(method.getReturnType(), h.eventResultPass);
        });
        h.registerMethod.invoke(h.noteEventBus, noteProxy);
        h.registerMethod.invoke(h.heldEventBus, heldProxy);
    }

    static boolean isAttackPhase(Field phaseField, Object argsObj) {
        try {
            Object phase = phaseField.get(argsObj);
            return phase instanceof Enum<?> e && "ATTACK".equals(e.name());
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static void dispatchPlayed(Handles h, Object argsObj,
                                       Predicate<Player> isOpenCheck,
                                       Function<Player, BlockPos> blockPosGetter) {
        try {
            Level level = (Level) h.argsLevel.invoke(argsObj);
            boolean byPlayer = Boolean.TRUE.equals(h.argsByPlayer.invoke(argsObj));
            Object metaObj = h.argsSoundMeta.invoke(argsObj);
            if (!(metaObj instanceof NoteSoundMetadata metadata) || level == null || level.isClientSide() || !byPlayer) {
                return;
            }
            Optional<?> infoOpt = (Optional<?>) h.argsEntityInfo.invoke(argsObj);
            if (infoOpt == null || infoOpt.isEmpty()) return;
            Object info = infoOpt.get();
            Object rawEntity = h.infoEntity.get(info);
            Optional<InteractionHand> hand = (Optional<InteractionHand>) h.infoHand.get(info);
            boolean isItem = Boolean.TRUE.equals(h.infoIsItem.invoke(info));
            boolean isBlock = Boolean.TRUE.equals(h.infoIsBlock.invoke(info));
            GenshinInstrumentBridge.recordValidatedNote(
                    level,
                    true,
                    rawEntity,
                    hand,
                    isItem,
                    isBlock,
                    metadata.instrumentId(),
                    metadata.pos(),
                    isOpenCheck,
                    blockPosGetter);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Error handling Genshin Instruments 5.2+ note event", e);
        }
    }

    private static boolean invokeIsOpen(Method m, Player player) {
        try {
            return Boolean.TRUE.equals(m.invoke(null, player));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static BlockPos invokeBlockPos(Method m, Player player) {
        try {
            return (BlockPos) m.invoke(null, player);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static Object methodReturnDefault(Class<?> returnType, Object eventResultPass) {
        if (returnType == void.class) return null;
        if (returnType == boolean.class) return false;
        if (returnType.isInstance(eventResultPass)) return eventResultPass;
        return null;
    }
}
