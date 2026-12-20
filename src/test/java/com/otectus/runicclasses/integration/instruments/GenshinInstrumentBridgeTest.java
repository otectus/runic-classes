package com.otectus.runicclasses.integration.instruments;

import net.minecraft.core.BlockPos;
import net.minecraftforge.eventbus.api.Event;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenshinInstrumentBridgeTest {

    interface FakeNoteListener {
        Object onNoteSoundPlayed(FakeArgs args);
    }

    interface FakeHeldListener {
        Object onHeldNoteSoundPlayed(FakeHeldArgs args);
    }

    static class FakeBus<T> {
        T registered;

        public void register(Object listener) {
            @SuppressWarnings("unchecked")
            T cast = (T) listener;
            this.registered = cast;
        }
    }

    enum FakePhase {
        ATTACK, RELEASE
    }

    static class FakeArgs {
        public Object level() { return null; }
        public boolean isByPlayer() { return false; }
        public Optional<?> entityInfo() { return Optional.empty(); }
        public Object soundMeta() { return null; }
    }

    static class FakeHeldArgs extends FakeArgs {
        public FakePhase phase = FakePhase.ATTACK;
    }

    static class FakeEntityInfo {
        public Object entity;
        public Optional<?> hand = Optional.empty();
        public boolean isItemInstrument() { return false; }
        public boolean isBlockInstrument() { return false; }
    }

    static class FakeForgeEvent extends Event {}

    @Test
    void classifiesGenshinApiModesSafely() {
        assertEquals(
                GenshinInstrumentBridge.ApiMode.GI_52_ARCHITECTURY,
                GenshinInstrumentBridge.classifyApiMode(FakeNoteListener.class, FakeBus.class));
        assertEquals(
                GenshinInstrumentBridge.ApiMode.GI_50_FORGE,
                GenshinInstrumentBridge.classifyApiMode(FakeForgeEvent.class, null));
        assertEquals(
                GenshinInstrumentBridge.ApiMode.UNSUPPORTED,
                GenshinInstrumentBridge.classifyApiMode(FakeNoteListener.class, null));
        assertEquals(
                GenshinInstrumentBridge.ApiMode.UNSUPPORTED,
                GenshinInstrumentBridge.classifyApiMode(String.class, FakeBus.class));
    }

    @Test
    void registersArchitecturyProxiesAndFiltersHeldPhases() throws Exception {
        FakeBus<FakeNoteListener> noteBus = new FakeBus<>();
        FakeBus<FakeHeldListener> heldBus = new FakeBus<>();
        Object passToken = new Object();

        Field phaseField = FakeHeldArgs.class.getField("phase");
        Method registerMethod = FakeBus.class.getMethod("register", Object.class);
        Genshin52ArchitecturyBridge.Handles handles = new Genshin52ArchitecturyBridge.Handles(
                FakeNoteListener.class,
                noteBus,
                FakeHeldListener.class,
                heldBus,
                registerMethod,
                passToken,
                FakeArgs.class.getMethod("level"),
                FakeArgs.class.getMethod("isByPlayer"),
                FakeArgs.class.getMethod("entityInfo"),
                FakeArgs.class.getMethod("soundMeta"),
                phaseField,
                FakeEntityInfo.class.getField("entity"),
                FakeEntityInfo.class.getField("hand"),
                FakeEntityInfo.class.getMethod("isItemInstrument"),
                FakeEntityInfo.class.getMethod("isBlockInstrument"),
                GenshinInstrumentBridgeTest.class.getMethod("dummyOpen"),
                GenshinInstrumentBridgeTest.class.getMethod("dummyPos"));

        AtomicInteger openChecks = new AtomicInteger();
        Genshin52ArchitecturyBridge.registerHandlers(
                getClass().getClassLoader(),
                handles,
                p -> {
                    openChecks.incrementAndGet();
                    return true;
                },
                p -> BlockPos.ZERO);

        assertSame(passToken, noteBus.registered.onNoteSoundPlayed(new FakeArgs()));

        FakeHeldArgs attack = new FakeHeldArgs();
        attack.phase = FakePhase.ATTACK;
        assertTrue(Genshin52ArchitecturyBridge.isAttackPhase(phaseField, attack));
        assertSame(passToken, heldBus.registered.onHeldNoteSoundPlayed(attack));

        FakeHeldArgs release = new FakeHeldArgs();
        release.phase = FakePhase.RELEASE;
        assertFalse(Genshin52ArchitecturyBridge.isAttackPhase(phaseField, release));
        assertSame(passToken, heldBus.registered.onHeldNoteSoundPlayed(release));
        assertEquals(0, openChecks.get());
    }

    public static boolean dummyOpen() { return false; }
    public static BlockPos dummyPos() { return BlockPos.ZERO; }
}
