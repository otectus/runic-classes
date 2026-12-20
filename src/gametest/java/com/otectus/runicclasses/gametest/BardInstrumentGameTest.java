package com.otectus.runicclasses.gametest;

import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.EquipmentEligibility;
import com.otectus.runicclasses.gametest.integration.instruments.EffectiveInstrumentsTestHelper;
import com.otectus.runicclasses.gametest.integration.instruments.GenshinInstrumentTestHelper;
import com.otectus.runicclasses.gametest.integration.instruments.ImmersiveMelodiesTestHelper;
import com.otectus.runicclasses.kit.BardPerformance;
import com.otectus.runicclasses.kit.CombatMemory;
import com.otectus.runicclasses.kit.KitDispatcher;
import com.otectus.runicclasses.registry.RCEffects;
import com.otectus.runicclasses.registry.RCPerks;
import com.otectus.runicclasses.registry.RCPowers;
import com.otectus.runicclasses.state.RCCapabilities;
import com.otectus.runicskills.common.capability.SkillCapability;
import com.otectus.runicskills.integration.lock.LockAction;
import com.otectus.runicskills.registry.powers.PowerEligibility;
import com.otectus.runicskills.registry.powers.PowerTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.otectus.runicclasses.gametest.ClassGrantGameTest.expect;
import static com.otectus.runicclasses.gametest.ClassGrantGameTest.skill;
import static com.otectus.runicclasses.gametest.ClassGrantGameTest.skills;

/**
 * End-to-end verification for Bard instrument performances across vanilla Goat Horns, Genshin
 * Instruments 5.0, Immersive Melodies 0.8.5 (sheet playback and free-play mixin), and Effective
 * Instruments 1.6.0 (durability, broken gating, and mobile aura activation).
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class BardInstrumentGameTest {

    private static final String EMPTY = "empty";
    private static final String CRESCENDO_BEAT_KEY = "bard_performance_crescendo";
    private static final String ACTIVE_WINDOW_KEY = "bard_performing";

    private static ServerPlayer onlineBard(GameTestHelper helper, String name) {
        ServerPlayer bard = TestPlayers.online(helper, name);
        bard.setGameMode(GameType.SURVIVAL);
        bard.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        TestPlayers.completeOtherLayers(bard);
        RCCapabilities.get(bard).starterBagGranted = true;
        TestPlayers.choose(bard, "bard");
        SkillCapability cap = skills(bard);
        cap.setSkillLevel(skill("intelligence"), Math.max(16, PowerEligibility.governingSkillRequirement(PowerTier.MARK)));
        cap.setSkillLevel(skill("fortune"), 36);
        cap.setPerkRank(RCPerks.get("cls_bard_battle_hymn"), 1);
        cap.setPerkRank(RCPerks.get("cls_bard_crescendo"), 1);
        cap.equipPower(RCPowers.get("cls_bard_opening_verse"));
        return bard;
    }

    private static Wolf tamedAlly(GameTestHelper helper, ServerPlayer owner) {
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 2, 2));
        wolf.tame(owner);
        wolf.setHealth(4.0f);
        return wolf;
    }

    private static void dispatchPeriodicTick(ServerPlayer player) {
        player.tickCount = player.tickCount - Math.floorMod(player.tickCount + player.getId(), 10) + 10;
        KitDispatcher.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
    }

    private static ItemStack ponderHorn() {
        ItemStack horn = new ItemStack(Items.GOAT_HORN);
        CompoundTag tag = new CompoundTag();
        tag.putString("instrument", "minecraft:ponder_goat_horn");
        horn.setTag(tag);
        return horn;
    }

    private static ItemStack stackOf(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(id)));
    }

    private static void prepareOutOfCombat(ServerPlayer bard, long now) {
        CombatMemory memory = CombatMemory.of(bard);
        memory.lastCombatTick = now - 250;
        memory.close(ACTIVE_WINDOW_KEY);
        memory.reset("crescendo");
        skills(bard).powerCooldowns.remove("cls_bard_opening_verse");
        bard.removeEffect(MobEffects.MOVEMENT_SPEED);
        bard.removeEffect(RCEffects.BATTLE_HYMN.get());
    }

    @GameTest(template = EMPTY)
    public static void vanillaGoatHornDrivesBardPerformance(GameTestHelper helper) {
        ServerPlayer bard = onlineBard(helper, "bard_horn");
        ServerPlayer outsider = TestPlayers.online(helper, "classless_horn");
        Wolf wolf = tamedAlly(helper, bard);
        try {
            TestPlayers.completeOtherLayers(outsider);
            RCCapabilities.get(outsider).starterBagGranted = true;
            TestPlayers.choose(outsider, "classless");

            ItemStack horn = ponderHorn();
            bard.setItemInHand(InteractionHand.MAIN_HAND, horn);
            outsider.setItemInHand(InteractionHand.MAIN_HAND, horn.copy());

            long now = helper.getLevel().getGameTime();
            prepareOutOfCombat(bard, now);
            bard.setHealth(10.0f);

            // Merely holding the horn does not count as performing.
            dispatchPeriodicTick(bard);
            expect(!BardPerformance.active(bard, now), "holding a goat horn must not activate BardPerformance");
            expect(!bard.hasEffect(RCEffects.BATTLE_HYMN.get()), "holding a horn must not grant Battle Hymn");
            expect(!bard.hasEffect(MobEffects.MOVEMENT_SPEED), "holding a horn must not trigger Opening Verse");

            // Non-Bards blowing a horn never activate BardPerformance.
            MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(outsider, horn.copy(), 140));
            expect(!BardPerformance.active(outsider, now), "a non-Bard blowing a horn must not activate BardPerformance");

            // Genuine horn use starts the performance, Opening Verse, and Battle Hymn.
            horn.use(bard.level(), bard, InteractionHand.MAIN_HAND);
            expect(BardPerformance.active(bard, now), "using a goat horn activates BardPerformance");
            expect(bard.hasEffect(MobEffects.MOVEMENT_SPEED) && wolf.hasEffect(MobEffects.MOVEMENT_SPEED),
                    "Opening Verse grants Speed I to the Bard and nearby allies");
            dispatchPeriodicTick(bard);
            expect(bard.hasEffect(RCEffects.BATTLE_HYMN.get()) && wolf.hasEffect(RCEffects.BATTLE_HYMN.get()),
                    "Battle Hymn applies to the Bard and nearby allies while performing");

            // Rapid replays on the same tick only advance Crescendo once.
            for (int i = 0; i < 10; i++) {
                MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(bard, horn, 140));
            }
            expect(bard.getHealth() == 10.0f && wolf.getHealth() == 4.0f,
                    "rapid horn starts within 20 ticks must not trigger Crescendo early");

            // Nine spaced beats complete the tenth beat and heal Bard + ally.
            for (int i = 0; i < 9; i++) {
                CombatMemory.of(bard).markOn(CRESCENDO_BEAT_KEY, bard, now - 20);
                MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(bard, horn, 140));
            }
            expect(bard.getHealth() > 10.0f && wolf.getHealth() > 4.0f,
                    "ten spaced performance beats heal the Bard and nearby allies via Crescendo");
        } finally {
            wolf.discard();
            TestPlayers.logOut(bard);
            TestPlayers.logOut(outsider);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void genshinInstrumentsDriveBardPerformance(GameTestHelper helper) {
        if (!ModList.get().isLoaded("genshinstrument")) {
            helper.succeed();
            return;
        }
        ServerPlayer bard = onlineBard(helper, "bard_genshin");
        Wolf wolf = tamedAlly(helper, bard);
        try {
            ResourceLocation lyreId = new ResourceLocation("genshinstrument", "windsong_lyre");
            ResourceLocation vintageId = new ResourceLocation("genshinstrument", "vintage_lyre");
            ResourceLocation hornId = new ResourceLocation("genshinstrument", "nightwind_horn");
            ItemStack lyre = stackOf(lyreId.toString());
            long now = helper.getLevel().getGameTime();
            prepareOutOfCombat(bard, now);
            bard.setHealth(10.0f);

            // Spoofed notes without an open instrument capability, with mismatched id, or empty hands are rejected.
            bard.setItemInHand(InteractionHand.MAIN_HAND, lyre);
            GenshinInstrumentTestHelper.postNote(bard, lyreId);
            expect(!BardPerformance.active(bard, now), "closed Genshin instrument note must be rejected");

            GenshinInstrumentTestHelper.openItem(bard, InteractionHand.MAIN_HAND);
            GenshinInstrumentTestHelper.postNote(bard, vintageId);
            expect(!BardPerformance.active(bard, now), "mismatched Genshin instrument id must be rejected");

            bard.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            GenshinInstrumentTestHelper.postNote(bard, lyreId);
            expect(!BardPerformance.active(bard, now), "empty hand Genshin note must be rejected");

            // Valid open Windsong Lyre note drives Opening Verse, Battle Hymn, and Crescendo.
            bard.setItemInHand(InteractionHand.MAIN_HAND, lyre);
            GenshinInstrumentTestHelper.openItem(bard, InteractionHand.MAIN_HAND);
            boolean canceled = GenshinInstrumentTestHelper.postNote(bard, lyreId);
            expect(!canceled, "unbroken Windsong Lyre note must not be canceled");
            expect(BardPerformance.active(bard, now), "valid Windsong Lyre note activates BardPerformance");
            expect(bard.hasEffect(MobEffects.MOVEMENT_SPEED) && wolf.hasEffect(MobEffects.MOVEMENT_SPEED),
                    "Windsong Lyre performance triggers Opening Verse");
            dispatchPeriodicTick(bard);
            expect(bard.hasEffect(RCEffects.BATTLE_HYMN.get()) && wolf.hasEffect(RCEffects.BATTLE_HYMN.get()),
                    "Windsong Lyre performance activates Battle Hymn");

            // Chords within 20 ticks only count once toward Crescendo.
            for (int i = 0; i < 10; i++) {
                GenshinInstrumentTestHelper.postNote(bard, lyreId);
            }
            expect(bard.getHealth() == 10.0f && wolf.getHealth() == 4.0f,
                    "chord notes on the same tick must count as one Crescendo beat");
            for (int i = 0; i < 9; i++) {
                CombatMemory.of(bard).markOn(CRESCENDO_BEAT_KEY, bard, now - 20);
                GenshinInstrumentTestHelper.postNote(bard, lyreId);
            }
            expect(bard.getHealth() > 10.0f && wolf.getHealth() > 4.0f,
                    "ten spaced Genshin beats heal via Crescendo");

            // Held notes count on ATTACK and ignore RELEASE.
            CombatMemory.of(bard).close(ACTIVE_WINDOW_KEY);
            bard.setItemInHand(InteractionHand.MAIN_HAND, stackOf(hornId.toString()));
            GenshinInstrumentTestHelper.openItem(bard, InteractionHand.MAIN_HAND);
            GenshinInstrumentTestHelper.postHeldNote(bard, hornId, false);
            expect(!BardPerformance.active(bard, now), "held-note RELEASE must not start BardPerformance");
            GenshinInstrumentTestHelper.postHeldNote(bard, hornId, true);
            expect(BardPerformance.active(bard, now), "held-note ATTACK activates BardPerformance");

            // Effective Instruments integration: single durability charge, broken gating, and offhand broken check.
            if (ModList.get().isLoaded("effectiveinstruments")) {
                ItemStack freshLyre = stackOf(lyreId.toString());
                bard.setItemInHand(InteractionHand.MAIN_HAND, freshLyre);
                GenshinInstrumentTestHelper.openItem(bard, InteractionHand.MAIN_HAND);
                int before = EffectiveInstrumentsTestHelper.durability(freshLyre);
                boolean firstCanceled = GenshinInstrumentTestHelper.postNote(bard, lyreId);
                int after = EffectiveInstrumentsTestHelper.durability(freshLyre);
                expect(!firstCanceled && after < before && before - after <= 4,
                        "EI charges durability once per Genshin note (" + before + " -> " + after + ")");

                EffectiveInstrumentsTestHelper.setDurability(freshLyre, 0);
                CombatMemory.of(bard).close(ACTIVE_WINDOW_KEY);
                boolean brokenCanceled = GenshinInstrumentTestHelper.postNote(bard, lyreId);
                expect(brokenCanceled && !BardPerformance.active(bard, now),
                        "broken Genshin instrument must be canceled by EI and blocked from BardPerformance");

                // Unbroken mainhand + broken offhand open session must still be rejected.
                ItemStack unbrokenMain = stackOf(lyreId.toString());
                bard.setItemInHand(InteractionHand.MAIN_HAND, unbrokenMain);
                bard.setItemInHand(InteractionHand.OFF_HAND, freshLyre);
                GenshinInstrumentTestHelper.openItem(bard, InteractionHand.OFF_HAND);
                CombatMemory.of(bard).close(ACTIVE_WINDOW_KEY);
                GenshinInstrumentTestHelper.postNote(bard, lyreId);
                expect(!BardPerformance.active(bard, now),
                        "broken open offhand lyre must not activate BardPerformance");
                bard.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            }
            GenshinInstrumentTestHelper.close(bard);
        } finally {
            wolf.discard();
            TestPlayers.logOut(bard);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void immersiveMelodiesSheetDrivesBardPerformance(GameTestHelper helper) {
        if (!ModList.get().isLoaded("immersive_melodies")) {
            helper.succeed();
            return;
        }
        ServerPlayer bard = onlineBard(helper, "bard_im_sheet");
        Wolf wolf = tamedAlly(helper, bard);
        boolean effective = ModList.get().isLoaded("effectiveinstruments");
        ItemStack lute = stackOf("immersive_melodies:lute");

        helper.startSequence()
                .thenExecute(() -> {
                    bard.setItemInHand(InteractionHand.MAIN_HAND, lute);
                    long now = helper.getLevel().getGameTime();
                    prepareOutOfCombat(bard, now);
                    bard.setHealth(10.0f);

                    // Idle or muted/paused sheet must not count.
                    dispatchPeriodicTick(bard);
                    expect(!BardPerformance.active(bard, now), "idle lute must not activate BardPerformance");

                    ImmersiveMelodiesTestHelper.startSheetPlayback(bard, lute);
                    ImmersiveMelodiesTestHelper.setEnabledTracks(lute);
                    dispatchPeriodicTick(bard);
                    expect(!BardPerformance.active(bard, now), "muted lute (no enabled tracks) must not activate BardPerformance");

                    ImmersiveMelodiesTestHelper.setEnabledTracks(lute, 0);
                    ImmersiveMelodiesTestHelper.pauseSheet(bard, lute);
                    dispatchPeriodicTick(bard);
                    expect(!BardPerformance.active(bard, now), "paused lute must not activate BardPerformance");

                    // Active sheet playback activates performance, Opening Verse, Battle Hymn, and Crescendo.
                    ImmersiveMelodiesTestHelper.startSheetPlayback(bard, lute);
                    dispatchPeriodicTick(bard);
                    expect(BardPerformance.active(bard, now), "active IM sheet playback activates BardPerformance");
                    expect(bard.hasEffect(MobEffects.MOVEMENT_SPEED) && wolf.hasEffect(MobEffects.MOVEMENT_SPEED),
                            "IM sheet playback triggers Opening Verse");
                    expect(bard.hasEffect(RCEffects.BATTLE_HYMN.get()) && wolf.hasEffect(RCEffects.BATTLE_HYMN.get()),
                            "IM sheet playback grants Battle Hymn");

                    for (int i = 0; i < 9; i++) {
                        CombatMemory.of(bard).markOn(CRESCENDO_BEAT_KEY, bard, now - 20);
                        dispatchPeriodicTick(bard);
                    }
                    expect(bard.getHealth() > 10.0f && wolf.getHealth() > 4.0f,
                            "sustained IM sheet playback heals via Crescendo");
                })
                // Let at least one EI 20-tick mobile aura pulse run on real server ticks.
                .thenIdle(22)
                .thenExecute(() -> {
                    if (effective) {
                        expect(EffectiveInstrumentsTestHelper.hasMobileState(bard),
                                "EI activates mobile aura state during IM sheet playback");
                        ImmersiveMelodiesTestHelper.pauseSheet(bard, lute);
                        EffectiveInstrumentsTestHelper.setDurability(lute, 0);
                        CombatMemory.of(bard).close(ACTIVE_WINDOW_KEY);
                        ImmersiveMelodiesTestHelper.startSheetPlayback(bard, lute);
                        dispatchPeriodicTick(bard);
                        expect(!BardPerformance.active(bard, helper.getLevel().getGameTime()),
                                "broken IM instrument must not drive sheet BardPerformance");
                        expect(!EffectiveInstrumentsTestHelper.hasMobileState(bard),
                                "broken IM instrument clears EI mobile aura state");
                    }
                    wolf.discard();
                    TestPlayers.logOut(bard);
                })
                .thenSucceed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void immersiveMelodiesFreePlayDrivesBardPerformance(GameTestHelper helper) {
        if (!ModList.get().isLoaded("immersive_melodies")) {
            helper.succeed();
            return;
        }
        ServerPlayer bard = onlineBard(helper, "bard_im_free");
        Wolf wolf = tamedAlly(helper, bard);
        boolean effective = ModList.get().isLoaded("effectiveinstruments");
        ItemStack freshLute = stackOf("immersive_melodies:lute");

        helper.startSequence()
                .thenExecute(() -> {
                    long now = helper.getLevel().getGameTime();
                    prepareOutOfCombat(bard, now);

                    bard.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    ImmersiveMelodiesTestHelper.sendFreePlayNote(bard, 60, 100);
                    expect(!BardPerformance.active(bard, now), "free-play without a held IM instrument must be ignored");

                    bard.setItemInHand(InteractionHand.MAIN_HAND, freshLute);
                    ImmersiveMelodiesTestHelper.sendFreePlayNote(bard, -1, 100);
                    ImmersiveMelodiesTestHelper.sendFreePlayNote(bard, 128, 100);
                    ImmersiveMelodiesTestHelper.sendFreePlayNote(bard, 60, 0);
                    expect(!BardPerformance.active(bard, now), "out-of-range free-play packets must be ignored");

                    int beforeDurability = effective ? EffectiveInstrumentsTestHelper.durability(freshLute) : 0;
                    ImmersiveMelodiesTestHelper.sendFreePlayNote(bard, 60, 100);
                    expect(BardPerformance.active(bard, now),
                            "valid IM NoteBroadcastRequest must activate BardPerformance via mixin");
                    expect(bard.hasEffect(MobEffects.MOVEMENT_SPEED) && wolf.hasEffect(MobEffects.MOVEMENT_SPEED),
                            "IM free-play triggers Opening Verse");
                    dispatchPeriodicTick(bard);
                    expect(bard.hasEffect(RCEffects.BATTLE_HYMN.get()) && wolf.hasEffect(RCEffects.BATTLE_HYMN.get()),
                            "IM free-play activates Battle Hymn");
                    if (effective) {
                        int afterDurability = EffectiveInstrumentsTestHelper.durability(freshLute);
                        expect(afterDurability < beforeDurability && beforeDurability - afterDurability <= 4,
                                "EI charges durability once per IM free-play note (" + beforeDurability + " -> " + afterDurability + ")");
                    }
                })
                .thenIdle(22)
                .thenExecute(() -> {
                    if (effective) {
                        expect(EffectiveInstrumentsTestHelper.hasMobileState(bard),
                                "EI mobile aura activates from IM free-play notes");
                        ItemStack held = bard.getMainHandItem();
                        EffectiveInstrumentsTestHelper.setDurability(held, 0);
                        CombatMemory.of(bard).close(ACTIVE_WINDOW_KEY);
                        ImmersiveMelodiesTestHelper.sendFreePlayNote(bard, 62, 100);
                        expect(!BardPerformance.active(bard, helper.getLevel().getGameTime()),
                                "broken IM lute must reject free-play BardPerformance");
                    }
                    wolf.discard();
                    TestPlayers.logOut(bard);
                })
                .thenSucceed();
    }

    @GameTest(template = EMPTY)
    public static void bardStarterInstrumentMatchesProfileAndIsUsable(GameTestHelper helper) {
        ServerPlayer bard = TestPlayers.fresh(helper, "bard_kit_instrument");
        TestPlayers.completeOtherLayers(bard);
        TestPlayers.choose(bard, "bard");
        StarterKits.openClassBags(bard);

        String expectedId = ModList.get().isLoaded("immersive_melodies")
                ? "immersive_melodies:lute"
                : ModList.get().isLoaded("genshinstrument")
                ? "genshinstrument:windsong_lyre"
                : "minecraft:goat_horn";
        ItemStack instrument = StarterKits.everything(bard).stream()
                .filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(expectedId))
                .findFirst().orElse(ItemStack.EMPTY);
        expect(!instrument.isEmpty(), "expected starter instrument " + expectedId + " in Bard kit");
        if ("minecraft:goat_horn".equals(expectedId)) {
            expect(instrument.getTag() != null && "minecraft:ponder_goat_horn".equals(instrument.getTag().getString("instrument")),
                    "vanilla fallback horn must carry minecraft:ponder_goat_horn");
        }
        expect(EquipmentEligibility.allows(bard, instrument, com.otectus.runicclasses.host.GateAction.USE),
                "fresh Bard must be allowed to USE " + expectedId);
        helper.succeed();
    }
}
