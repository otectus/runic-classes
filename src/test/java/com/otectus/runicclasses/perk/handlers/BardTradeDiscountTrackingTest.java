package com.otectus.runicclasses.perk.handlers;

import com.otectus.runicclasses.kit.KitDispatcher;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Verifies Silver Tongue trade-discount delta tracking and rollback safety in {@link BardPerks} (SE-016):
 * duplicate {@code containerOpened} events and skipped {@code resetSpecialPrices()} cannot double-stack
 * discounts, and vanilla {@code resetSpecialPrices()} zeroing before {@code Close} never causes overcharges.
 */
class BardTradeDiscountTrackingTest {

    private static MerchantOffer blankOffer(int initialSpecialPriceDiff) {
        MerchantOffer offer = new MerchantOffer((ItemStack) null, (ItemStack) null, (ItemStack) null, 0, 12, 1, 0.05f, 0);
        if (initialSpecialPriceDiff != 0) {
            offer.addToSpecialPriceDiff(initialSpecialPriceDiff);
        }
        return offer;
    }

    @Test
    void kitDispatcherSubscribesToContainerCloseForDiscountCleanup() throws NoSuchMethodException {
        Method onClose = KitDispatcher.class.getDeclaredMethod("onContainerClose", PlayerContainerEvent.Close.class);
        assertNotNull(onClose.getAnnotation(SubscribeEvent.class),
                "KitDispatcher.onContainerClose must subscribe to PlayerContainerEvent.Close");
    }

    @Test
    void computeDiscountRespectsFloorCeilingAndZeroShare() {
        assertEquals(0, BardPerks.computeDiscount(1, 0.10), "Base cost of 1 cannot be discounted below 1");
        assertEquals(1, BardPerks.computeDiscount(2, 0.10), "Base cost >= 2 gets at least 1 discount when share > 0");
        assertEquals(2, BardPerks.computeDiscount(20, 0.10));
        assertEquals(0, BardPerks.computeDiscount(20, 0.0), "Zero share must yield zero discount");
        assertEquals(4, BardPerks.computeDiscount(5, 1.0), "Discount must never reduce base cost below 1");
    }

    @Test
    void duplicateContainerOpenedOnSameMenuDoesNotDoubleStack() {
        BardPerks.TradeDiscountTracker tracker = new BardPerks.TradeDiscountTracker();
        UUID bard = UUID.randomUUID();
        Object menu1 = new Object();

        MerchantOffer neutral = blankOffer(0);
        MerchantOffer goodRep = blankOffer(-3);
        MerchantOffer badRepExactZero = blankOffer(2); // +2 - 2 == 0 after discount
        List<MerchantOffer> offers = List.of(neutral, goodRep, badRepExactZero);

        tracker.applyForContainerOpen(bard, menu1, offers, o -> 2);
        assertEquals(-2, neutral.getSpecialPriceDiff());
        assertEquals(-5, goodRep.getSpecialPriceDiff());
        assertEquals(0, badRepExactZero.getSpecialPriceDiff());

        // Second containerOpened on the exact same open menu must NOT double-stack!
        tracker.applyForContainerOpen(bard, menu1, offers, o -> 2);
        assertEquals(-2, neutral.getSpecialPriceDiff(), "Neutral offer must not double-stack on duplicate open");
        assertEquals(-5, goodRep.getSpecialPriceDiff(), "Reputation-discounted offer must not double-stack");
        assertEquals(0, badRepExactZero.getSpecialPriceDiff(), "Bad-rep offer landing on 0 must not double-stack");
    }

    @Test
    void skippedResetSpecialPricesRollsBackCleanlyOnCloseAndNeverStacksOnReopen() {
        BardPerks.TradeDiscountTracker tracker = new BardPerks.TradeDiscountTracker();
        UUID bard = UUID.randomUUID();
        Object menu1 = new Object();
        Object menu2 = new Object();

        MerchantOffer neutral = blankOffer(0);
        MerchantOffer goodRep = blankOffer(-3);
        MerchantOffer badRep = blankOffer(5);
        List<MerchantOffer> offers = List.of(neutral, goodRep, badRep);

        tracker.applyForContainerOpen(bard, menu1, offers, o -> 2);
        assertEquals(-2, neutral.getSpecialPriceDiff());
        assertEquals(-5, goodRep.getSpecialPriceDiff());
        assertEquals(3, badRep.getSpecialPriceDiff());

        // Close WITHOUT resetSpecialPrices() -> deltas must roll back to pre-open values!
        tracker.rollbackForContainer(bard, menu1);
        assertEquals(0, neutral.getSpecialPriceDiff());
        assertEquals(-3, goodRep.getSpecialPriceDiff());
        assertEquals(5, badRep.getSpecialPriceDiff());
        assertEquals(0, tracker.activeSessionCount());
        assertEquals(0, tracker.trackedOfferCount());

        // Reopen with a new container -> applies exactly once, never -4 / -7 / +1.
        tracker.applyForContainerOpen(bard, menu2, offers, o -> 2);
        assertEquals(-2, neutral.getSpecialPriceDiff());
        assertEquals(-5, goodRep.getSpecialPriceDiff());
        assertEquals(3, badRep.getSpecialPriceDiff());
    }

    @Test
    void vanillaResetSpecialPricesBeforeCloseDoesNotOverchargeNextCustomer() {
        BardPerks.TradeDiscountTracker tracker = new BardPerks.TradeDiscountTracker();
        UUID bard = UUID.randomUUID();
        Object menu1 = new Object();
        Object menu2 = new Object();

        MerchantOffer neutral = blankOffer(0);
        MerchantOffer goodRep = blankOffer(-3);
        List<MerchantOffer> offers = List.of(neutral, goodRep);

        tracker.applyForContainerOpen(bard, menu1, offers, o -> 2);
        assertEquals(-2, neutral.getSpecialPriceDiff());
        assertEquals(-5, goodRep.getSpecialPriceDiff());

        // Vanilla Villager.stopTrading() runs resetSpecialPrices() BEFORE PlayerContainerEvent.Close.
        neutral.resetSpecialPriceDiff();
        goodRep.resetSpecialPriceDiff();

        tracker.rollbackForContainer(bard, menu1);
        assertEquals(0, neutral.getSpecialPriceDiff(), "Must NOT overcharge (+2) after vanilla resetSpecialPrices");
        assertEquals(0, goodRep.getSpecialPriceDiff(), "Must NOT overcharge (+2) after vanilla resetSpecialPrices");
        assertEquals(0, tracker.activeSessionCount());
        assertEquals(0, tracker.trackedOfferCount());

        // Next Bard trade open applies fresh discount cleanly.
        goodRep.addToSpecialPriceDiff(-3);
        tracker.applyForContainerOpen(bard, menu2, offers, o -> 2);
        assertEquals(-2, neutral.getSpecialPriceDiff());
        assertEquals(-5, goodRep.getSpecialPriceDiff());
    }

    @Test
    void reopenWithoutCloseOrResetNeverDoubleStacksForSameOrSecondBard() {
        BardPerks.TradeDiscountTracker tracker = new BardPerks.TradeDiscountTracker();
        UUID bardA = UUID.randomUUID();
        UUID bardB = UUID.randomUUID();
        MerchantOffer offer = blankOffer(0);

        // Open #1 by Bard A
        tracker.applyForContainerOpen(bardA, new Object(), List.of(offer), o -> 3);
        assertEquals(-3, offer.getSpecialPriceDiff());

        // Open #2 by Bard A with a new container, no close and no resetSpecialPrices()
        tracker.applyForContainerOpen(bardA, new Object(), List.of(offer), o -> 3);
        assertEquals(-3, offer.getSpecialPriceDiff(), "Same player new menu without close/reset must not stack");

        // Open #3 by Bard B on the same offer, still no close and no resetSpecialPrices()
        tracker.applyForContainerOpen(bardB, new Object(), List.of(offer), o -> 3);
        assertEquals(-3, offer.getSpecialPriceDiff(), "Second Bard opening unreset offer must not stack deltas");
        assertEquals(1, tracker.activeSessionCount(), "Bard A's superseded session must be detached cleanly");
    }

    @Test
    void reopenAfterVanillaResetAndNewUpdateSpecialPricesWithoutCloseDoesNotOvercharge() {
        BardPerks.TradeDiscountTracker tracker = new BardPerks.TradeDiscountTracker();
        UUID bard = UUID.randomUUID();
        MerchantOffer offer = blankOffer(-3);

        tracker.applyForContainerOpen(bard, new Object(), List.of(offer), o -> 2);
        assertEquals(-5, offer.getSpecialPriceDiff());

        // Suppose vanilla resetSpecialPrices() ran (0) and updateSpecialPrices() re-applied -3,
        // while PlayerContainerEvent.Close never fired.
        offer.resetSpecialPriceDiff();
        offer.addToSpecialPriceDiff(-3);

        tracker.applyForContainerOpen(bard, new Object(), List.of(offer), o -> 2);
        assertEquals(-5, offer.getSpecialPriceDiff(),
                "Must not falsely undo +2 when current diff (-3) rose above prior applied diff (-5)");
    }

    @Test
    void skippedOffersAreUntrackedAndLogoutRollsBackUnresetDiscounts() {
        BardPerks.TradeDiscountTracker tracker = new BardPerks.TradeDiscountTracker();
        UUID bard = UUID.randomUUID();
        MerchantOffer skippedCoinOffer = blankOffer(0);
        MerchantOffer normalOffer = blankOffer(0);

        tracker.applyForContainerOpen(bard, new Object(), List.of(skippedCoinOffer, normalOffer),
                o -> o == skippedCoinOffer ? 0 : 2);
        assertEquals(0, skippedCoinOffer.getSpecialPriceDiff());
        assertEquals(-2, normalOffer.getSpecialPriceDiff());
        assertEquals(1, tracker.trackedOfferCount(), "Skipped offers with 0 discount must not be tracked");

        tracker.forget(bard);
        assertEquals(0, normalOffer.getSpecialPriceDiff(), "Player logout must roll back unreset discount");
        assertEquals(0, tracker.activeSessionCount());
        assertEquals(0, tracker.trackedOfferCount());
    }
}
