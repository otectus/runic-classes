package com.otectus.runicclasses.perk.handlers;

import com.otectus.runicclasses.kit.KitDispatcher;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BardPerksAndDeathPriorityTest {

    @Test
    void kitDispatcherDeathRescuesRunAtHighPriority() throws NoSuchMethodException {
        Method onDeath = KitDispatcher.class.getDeclaredMethod("onDeath", LivingDeathEvent.class);
        SubscribeEvent annotation = onDeath.getAnnotation(SubscribeEvent.class);
        assertNotNull(annotation, "KitDispatcher.onDeath must be annotated with @SubscribeEvent");
        assertEquals(EventPriority.HIGH, annotation.priority(),
                "KitDispatcher.onDeath must run at HIGH priority so class death-rescues cancel before NORMAL/LOWEST observers");
    }

    @Test
    void silverTongueDefersNumismaticCoinsOnlyWhenRunecraftCoreLoaded() {
        assertTrue(BardPerks.shouldSkipOfferForCoinHaggler(true, "numismaticoverhaul"),
                "Numismatic coins must defer to Runecraft Core's VillagerCoinHagglerMixin when loaded");
        assertFalse(BardPerks.shouldSkipOfferForCoinHaggler(false, "numismaticoverhaul"),
                "Standalone RunicClasses must preserve Silver Tongue discounts without Runecraft Core");
        assertFalse(BardPerks.shouldSkipOfferForCoinHaggler(true, "minecraft"),
                "Non-coin vanilla items must still receive Silver Tongue discounts");
        assertFalse(BardPerks.shouldSkipOfferForCoinHaggler(true, null),
                "Unregistered/null namespaces must not be treated as Numismatic coins");
    }
}
