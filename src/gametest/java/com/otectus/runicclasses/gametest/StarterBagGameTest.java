package com.otectus.runicclasses.gametest;

import com.mojang.authlib.GameProfile;
import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.integration.treasurebags.TreasureBagsBridge;
import com.otectus.runicclasses.registry.RCItems;
import com.otectus.runicclasses.service.ClassReconciler;
import com.otectus.runicclasses.service.StarterBagService;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.otectus.runicclasses.gametest.ClassGrantGameTest.expect;
import static com.otectus.runicclasses.gametest.StarterKits.held;

/**
 * The one-time starter kit end to end (docs/plan.md 2.9, docs/equipment.md), for every class, through
 * the route this server actually uses: one Treasure Bags bag that is then opened, or loose items.
 *
 * <p>Every comparison is the whole delivery, item id by item id and count by count (equipment and
 * supplies named apart in a failure), against the manifest generated for the installed extension set.
 * Players are fresh (random UUIDs) unless the test is about an earlier session. The first choice goes
 * through Origins' own server handler for the class screen's confirm; the grant comes from Runic
 * Classes' periodic check, as on a live server.
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class StarterBagGameTest {

    private static final String EMPTY = "empty";

    /** What the player gained since {@code before}, after opening the one class bag they should hold (bag route). */
    static Map<String, Integer> receive(ServerPlayer player, Map<String, Integer> before, String cid, List<String> failures) {
        boolean bag = StarterKits.bagRoute(cid);
        int bags = StarterKits.classBags(player);
        if (bag && bags != 1) failures.add(cid + ": expected exactly one Treasure Bags bag, found " + bags);
        if (!bag && bags != 0) failures.add(cid + ": expected loose items, found " + bags + " class bag(s)");
        StarterKits.openClassBags(player);
        return StarterKits.gained(held(player), before);
    }

    /** A {@code ClassState} exactly as Runic Classes 0.1.0 saved it (schema 1: no owed kit, no login audit). */
    static CompoundTag schemaOne(boolean granted, String bagClass) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("dataVersion", 1);
        tag.putString("appliedClass", "");
        tag.putString("appliedPrimary", "");
        tag.putString("appliedSecondary", "");
        tag.putString("firstClass", granted ? "runicclasses:paladin" : "");
        tag.putBoolean("starterBagGranted", granted);
        tag.putString("starterBagClass", bagClass);
        tag.putLong("lastRepickGameTime", Long.MIN_VALUE);
        return tag;
    }

    static void silentLibGave(Player player) {
        CompoundTag given = new CompoundTag();
        given.putBoolean("treasurebags.starting_inventory", true);
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put("silentlib.SpawnItemsGiven", given);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    // ----------------------------------------------------------------------- the first choice

    /**
     * All fourteen first choices: nothing before the choice, the whole kit at the first check after
     * Origins' confirm (one bag or loose items, per this server), and never a second one: idle checks
     * send nothing, and a re-pick, an emptied layer and the same class again give nothing.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void everyClassReceivesExactlyItsKitAtTheFirstOriginsConfirm(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        for (String cid : StarterKits.classIds()) {
            ServerPlayer player = TestPlayers.fresh(helper, "first_" + cid);
            TestPlayers.completeOtherLayers(player);
            ClassState state = RCCapabilities.get(player);
            int idle = TestPlayers.sent(player);
            TestPlayers.periodicPass(player);
            if (state.starterBagGranted || !held(player).isEmpty() || TestPlayers.sent(player) != idle) {
                failures.add(cid + ": a player who has not chosen a class yet received or was sent something");
                continue;
            }
            TestPlayers.chooseViaOrigins(player, cid);
            TestPlayers.periodicPass(player);
            if (!state.starterBagGranted || !ClassIds.id(cid).toString().equals(state.starterBagClass) || !state.pendingBagClass.isEmpty()) {
                failures.add(cid + ": the first check after the confirm must record the kit; granted=" + state.starterBagGranted
                        + " class=" + state.starterBagClass + " owed=" + state.pendingBagClass + " problem=" + StarterBagService.lastProblem(player.getUUID()));
                continue;
            }
            StarterKits.compare(cid, receive(player, Map.of(), cid, failures), failures);

            Map<String, Integer> kept = held(player);
            int sent = TestPlayers.sent(player);
            for (int i = 0; i < 5; i++) TestPlayers.periodicPass(player);
            if (TestPlayers.sent(player) != sent) failures.add(cid + ": idle checks sent " + (TestPlayers.sent(player) - sent) + " packet(s)");
            TestPlayers.choose(player, "classless".equals(cid) ? "wizard" : "classless");
            TestPlayers.clearClass(player);
            TestPlayers.chooseViaOrigins(player, cid);
            TestPlayers.periodicPass(player);
            if (!held(player).equals(kept)) failures.add(cid + ": a re-pick changed the inventory by " + StarterKits.gained(held(player), kept));
            if (!ClassIds.id(cid).toString().equals(state.starterBagClass)) failures.add(cid + ": a re-pick changed the record to " + state.starterBagClass);
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /** {@code classlessGetsUniversalBag = true} (the default): Classless gets the universal kit and uses the grant up. */
    @GameTest(template = EMPTY)
    public static void classlessWithTheUniversalBagUsesUpTheGrant(GameTestHelper helper) {
        RCServerConfig.overrideForTest(RCServerConfig.CLASSLESS_GETS_UNIVERSAL_BAG, true);
        try {
            List<String> failures = new ArrayList<>();
            ServerPlayer player = TestPlayers.fresh(helper, "cl_universal");
            TestPlayers.completeOtherLayers(player);
            TestPlayers.chooseViaOrigins(player, "classless");
            TestPlayers.periodicPass(player);
            ClassState state = RCCapabilities.get(player);
            expect(state.starterBagGranted && "runicclasses:classless".equals(state.starterBagClass),
                    "Classless must receive the universal kit and use up the grant, got " + state.starterBagClass);
            StarterKits.compare("classless", receive(player, Map.of(), "classless", failures), failures);
            Map<String, Integer> kept = held(player);
            TestPlayers.clearClass(player);
            TestPlayers.chooseViaOrigins(player, "wizard");
            TestPlayers.periodicPass(player);
            expect(held(player).equals(kept), "a class chosen after Classless gives nothing: " + StarterKits.gained(held(player), kept));
            expect("runicclasses:classless".equals(state.starterBagClass) && "runicclasses:classless".equals(state.firstClass),
                    "the record keeps the Classless grant");
            expect(failures.isEmpty(), String.join("\n", failures));
        } finally {
            RCServerConfig.clearOverride(RCServerConfig.CLASSLESS_GETS_UNIVERSAL_BAG);
        }
        helper.succeed();
    }

    /**
     * {@code classlessGetsUniversalBag = false}: Classless gets nothing and keeps the grant; waiting as
     * Classless costs no sync and no attempt; the first named class gets its own kit, once.
     */
    @GameTest(template = EMPTY)
    public static void classlessWithoutTheUniversalBagWaitsQuietlyForTheFirstClass(GameTestHelper helper) {
        RCServerConfig.overrideForTest(RCServerConfig.CLASSLESS_GETS_UNIVERSAL_BAG, false);
        try {
            List<String> failures = new ArrayList<>();
            ServerPlayer player = TestPlayers.fresh(helper, "cl_deferred");
            TestPlayers.completeOtherLayers(player);
            TestPlayers.chooseViaOrigins(player, "classless");
            TestPlayers.periodicPass(player);
            ClassState state = RCCapabilities.get(player);
            expect(!state.starterBagGranted && state.pendingBagClass.isEmpty() && held(player).isEmpty(),
                    "Classless must neither receive a kit nor use the grant");
            expect("runicclasses:classless".equals(state.firstClass), "the first confirmation is still recorded");

            int sent = TestPlayers.sent(player);
            int failed = StarterBagService.failedAttempts();
            int given = StarterBagService.delivered();
            for (int i = 0; i < 20; i++) TestPlayers.periodicPass(player);
            for (int i = 0; i < 5; i++) expect(!ClassReconciler.reconcile(player), "waiting as Classless must change nothing");
            expect(TestPlayers.sent(player) == sent, "waiting as Classless sent " + (TestPlayers.sent(player) - sent) + " packet(s)");
            expect(StarterBagService.failedAttempts() == failed && StarterBagService.delivered() == given, "waiting as Classless attempted a grant");
            expect(held(player).isEmpty(), "waiting as Classless gave something");

            TestPlayers.clearClass(player);
            TestPlayers.chooseViaOrigins(player, "wizard");
            TestPlayers.periodicPass(player);
            expect(state.starterBagGranted && "runicclasses:wizard".equals(state.starterBagClass),
                    "the first named class gets its kit, got " + state.starterBagClass);
            expect("runicclasses:classless".equals(state.firstClass), "firstClass still names the first confirmation");
            StarterKits.compare("wizard", receive(player, Map.of(), "wizard", failures), failures);
            Map<String, Integer> kept = held(player);
            TestPlayers.clearClass(player);
            TestPlayers.chooseViaOrigins(player, "classless");
            TestPlayers.periodicPass(player);
            expect(held(player).equals(kept), "Classless after the grant gives nothing");
            expect(failures.isEmpty(), String.join("\n", failures));
        } finally {
            RCServerConfig.clearOverride(RCServerConfig.CLASSLESS_GETS_UNIVERSAL_BAG);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------------------- operator path

    /**
     * {@code /runicclasses bag give}: it delivers and records the one-time grant exactly as the first
     * choice does, refuses a second kit, and {@code force} hands out an extra kit without touching the
     * record. A 0.1.0 legacy record is kept, and {@code force} is its targeted recovery.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void theOperatorPathGivesOnceAndForceGivesAnExtraKit(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = TestPlayers.online(helper, "op_path");
        ServerPlayer legacy = null;
        try {
            List<String> failures = new ArrayList<>();
            Map<String, Integer> before = held(player);
            TestPlayers.completeOtherLayers(player);
            // Before any class: optional focus candidates resolve against this opener's actual Aptitudes.
            StarterKits.Ran give = StarterKits.run(server, "runicclasses bag give op_path wizard");
            expect(give.result() == 1 && give.keys().contains("commands.runicclasses.bag.success"), "bag give: " + give);
            ClassState state = RCCapabilities.get(player);
            expect(state.starterBagGranted && "runicclasses:wizard".equals(state.starterBagClass) && state.pendingBagClass.isEmpty(),
                    "the command records the grant like a first choice");
            StarterKits.compareForPlayer("wizard", player, receive(player, before, "wizard", failures), failures);

            Map<String, Integer> afterGive = held(player);
            TestPlayers.chooseViaOrigins(player, "ranger");
            TestPlayers.periodicPass(player);
            expect(held(player).equals(afterGive), "the grant is used: choosing a class afterwards gives nothing");
            StarterKits.Ran again = StarterKits.run(server, "runicclasses bag give op_path");
            expect(again.result() == 0 && again.keys().contains("commands.runicclasses.bag.already") && held(player).equals(afterGive),
                    "a second kit without force is refused: " + again);
            StarterKits.Ran force = StarterKits.run(server, "runicclasses bag give op_path ranger force");
            expect(force.result() == 1 && force.keys().contains("commands.runicclasses.bag.extra"), "force: " + force);
            expect("runicclasses:wizard".equals(state.starterBagClass), "force leaves the record as it was");
            StarterKits.compareSuppliesAndExtrasForPlayer("ranger", player, receive(player, afterGive, "ranger", failures), failures);
            StarterKits.Ran info = StarterKits.run(server, "runicclasses info op_path");
            expect(info.keys().contains("commands.runicclasses.info.bag.granted"), "info: " + info);

            legacy = TestPlayers.online(helper, "op_legacy");
            Map<String, Integer> legacyBefore = held(legacy);
            ClassState old = RCCapabilities.get(legacy);
            old.deserializeNBT(schemaOne(true, StarterBagService.LEGACY));
            TestPlayers.completeOtherLayers(legacy);
            TestPlayers.chooseViaOrigins(legacy, "cleric");
            TestPlayers.periodicPass(legacy);
            expect(held(legacy).equals(legacyBefore) && StarterBagService.LEGACY.equals(old.starterBagClass),
                    "a 0.1.0 legacy record is kept: no kit");
            StarterKits.Ran refused = StarterKits.run(server, "runicclasses bag give op_legacy cleric");
            expect(refused.result() == 0 && refused.keys().contains("commands.runicclasses.bag.already"), "legacy without force: " + refused);
            StarterKits.Ran recovered = StarterKits.run(server, "runicclasses bag give op_legacy cleric force");
            expect(recovered.result() == 1, "the targeted recovery: " + recovered);
            expect(old.starterBagGranted && StarterBagService.LEGACY.equals(old.starterBagClass), "recovery keeps the legacy record");
            StarterKits.compareSuppliesAndExtrasForPlayer("cleric", legacy, receive(legacy, legacyBefore, "cleric", failures), failures);
            expect(failures.isEmpty(), String.join("\n", failures));
        } finally {
            TestPlayers.logOut(player);
            TestPlayers.logOut(legacy);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------------------------- legacy

    /** Silent Lib gave this player the universal bag in an earlier session: the login audit sees it and no class kit follows. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void aPriorRecipientKeepsTheirOneTimeHistory(GameTestHelper helper) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "prior_gift");
        ServerPlayer player = TestPlayers.online(helper, profile, StarterBagGameTest::silentLibGave);
        try {
            ClassState state = RCCapabilities.get(player);
            expect(state.legacyAudited && state.legacyRecipient, "the login audit must see the earlier universal bag");
            Map<String, Integer> before = held(player);
            TestPlayers.completeOtherLayers(player);
            TestPlayers.chooseViaOrigins(player, "paladin");
            TestPlayers.periodicPass(player);
            expect(state.starterBagGranted && StarterBagService.LEGACY.equals(state.starterBagClass), "recorded as legacy, got " + state.starterBagClass);
            expect(held(player).equals(before), "no class kit for a prior recipient: " + StarterKits.gained(held(player), before));
            TestPlayers.logOut(player);
            player = TestPlayers.online(helper, profile, null);
            ClassState again = RCCapabilities.get(player);
            expect(again.starterBagGranted && StarterBagService.LEGACY.equals(again.starterBagClass) && again.legacyRecipient,
                    "the legacy record survives a relog");
        } finally {
            TestPlayers.logOut(player);
        }
        helper.succeed();
    }

    /**
     * A first login. With Treasure Bags' default {@code starting_inventory}, Silent Lib gives its own
     * spawn bag and records it during this very login, before any class exists, which 0.1.0 read as a
     * pre-Runic Classes player. The audit ran first, so the class kit still arrives.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void aFreshPlayerIsNotMistakenForALegacyRecipient(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.online(helper, "fresh_login");
        try {
            List<String> failures = new ArrayList<>();
            ClassState state = RCCapabilities.get(player);
            expect(state.legacyAudited && !state.legacyRecipient, "a first login is audited before Silent Lib grants anything");
            if (StarterKits.treasureBags()) {
                expect(StarterBagService.silentLibFlag(player), "with the default starting_inventory, Silent Lib recorded its bag at this login");
            }
            Map<String, Integer> before = held(player);
            TestPlayers.completeOtherLayers(player);
            TestPlayers.chooseViaOrigins(player, "ranger");
            TestPlayers.periodicPass(player);
            expect(state.starterBagGranted && "runicclasses:ranger".equals(state.starterBagClass),
                    "a fresh player gets the class kit, got " + state.starterBagClass);
            StarterKits.compare("ranger", receive(player, before, "ranger", failures), failures);
            expect(failures.isEmpty(), String.join("\n", failures));
        } finally {
            TestPlayers.logOut(player);
        }
        helper.succeed();
    }

    /** Schema 1 saves (0.1.0) were never audited: their records stand, and 0.1.0's rule (the flag as it is) decides the rest. */
    @GameTest(template = EMPTY)
    public static void schemaOneSavesKeepTheirRecords(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        ServerPlayer granted = TestPlayers.fresh(helper, "v1_granted");
        RCCapabilities.get(granted).deserializeNBT(schemaOne(true, StarterBagService.LEGACY));
        TestPlayers.completeOtherLayers(granted);
        TestPlayers.chooseViaOrigins(granted, "cleric");
        TestPlayers.periodicPass(granted);
        expect(held(granted).isEmpty() && StarterBagService.LEGACY.equals(RCCapabilities.get(granted).starterBagClass),
                "a granted 0.1.0 record stays granted");

        ServerPlayer flagged = TestPlayers.fresh(helper, "v1_flagged");
        silentLibGave(flagged);
        RCCapabilities.get(flagged).deserializeNBT(schemaOne(false, ""));
        TestPlayers.completeOtherLayers(flagged);
        TestPlayers.chooseViaOrigins(flagged, "wizard");
        TestPlayers.periodicPass(flagged);
        expect(held(flagged).isEmpty() && StarterBagService.LEGACY.equals(RCCapabilities.get(flagged).starterBagClass),
                "an unaudited 0.1.0 player with the Silent Lib flag is legacy, as in 0.1.0");

        ServerPlayer clean = TestPlayers.fresh(helper, "v1_clean");
        RCCapabilities.get(clean).deserializeNBT(schemaOne(false, ""));
        TestPlayers.completeOtherLayers(clean);
        TestPlayers.chooseViaOrigins(clean, "wizard");
        TestPlayers.periodicPass(clean);
        StarterKits.compare("wizard", receive(clean, Map.of(), "wizard", failures), failures);
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    // ------------------------------------------------------------------------------ inventories

    /**
     * A full and a partly full inventory: nothing is lost (the overflow is dropped for this player only
     * and never despawns), a partial stack is topped up first, and later checks add nothing.
     */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void fullAndPartlyFullInventoriesLoseNothing(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();

        ServerPlayer full = TestPlayers.fresh(helper, "inv_full");
        for (int i = 0; i < full.getInventory().items.size(); i++) full.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
        Map<String, Integer> fullBefore = held(full);
        TestPlayers.completeOtherLayers(full);
        TestPlayers.chooseViaOrigins(full, "ranger");
        TestPlayers.periodicPass(full);
        List<ItemEntity> drops = StarterKits.ownedDrops(helper, full);
        for (ItemEntity drop : drops) {
            if (!StarterKits.keptFor(drop, full)) failures.add("full: a dropped kit item is not kept for the player alone: " + drop.getItem());
        }
        Map<String, Integer> fullGot = StarterKits.plus(StarterKits.gained(held(full), fullBefore), StarterKits.dropped(drops));
        if (StarterKits.bagRoute("ranger")) {
            ItemEntity bagDrop = drops.stream().filter(d -> StarterKits.isBag(d.getItem())).findFirst().orElse(null);
            expect(bagDrop != null, "full: the supplies bag is dropped for the player: " + fullGot);
            ItemStack bag = bagDrop.getItem().copy();
            Map<String, Integer> directDrops = StarterKits.dropped(drops.stream().filter(d -> !StarterKits.isBag(d.getItem())).toList());
            drops.forEach(ItemEntity::discard);
            Map<String, Integer> autoEquipped = StarterKits.gained(held(full), fullBefore);
            full.getInventory().clearContent();
            StarterKits.open(full, bag);
            Map<String, Integer> combined = StarterKits.plus(StarterKits.plus(autoEquipped, directDrops), held(full));
            StarterKits.compare("ranger", combined, failures);
        } else {
            StarterKits.compare("ranger", fullGot, failures);
            drops.forEach(ItemEntity::discard);
        }
        Map<String, Integer> fullKept = held(full);
        for (int i = 0; i < 3; i++) TestPlayers.periodicPass(full);
        expect(held(full).equals(fullKept) && StarterKits.ownedDrops(helper, full).isEmpty(), "full: later checks give nothing");

        ServerPlayer part = TestPlayers.fresh(helper, "inv_part");
        for (int i = 0; i < 33; i++) part.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
        part.getInventory().items.set(33, new ItemStack(Items.BREAD, 60));
        Map<String, Integer> partBefore = held(part);
        TestPlayers.completeOtherLayers(part);
        TestPlayers.chooseViaOrigins(part, "fighter");
        TestPlayers.periodicPass(part);
        StarterKits.openClassBags(part);
        Map<String, Integer> partGot = StarterKits.plus(StarterKits.gained(held(part), partBefore),
                StarterKits.dropped(StarterKits.ownedDrops(helper, part)));
        StarterKits.compare("fighter", partGot, failures);
        expect(part.getInventory().items.get(33).getCount() == 64, "part: the partial bread stack is topped up first");
        expect(RCCapabilities.get(part).starterBagGranted, "part: the grant is recorded");
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    // ------------------------------------------------------------------------ continuity of state

    /** Death and the End's return clone the player: the record moves with them and no second kit follows. A kit owed while dead waits for the respawn. */
    @GameTest(template = EMPTY)
    public static void deathAndTheEndReturnKeepTheGrant(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        ServerPlayer player = TestPlayers.fresh(helper, "clone_p");
        TestPlayers.completeOtherLayers(player);
        TestPlayers.chooseViaOrigins(player, "barbarian");
        TestPlayers.periodicPass(player);
        expect(RCCapabilities.get(player).starterBagGranted, "granted before death");

        ServerPlayer respawned = respawn(helper, player, true);
        ClassState after = RCCapabilities.get(respawned);
        expect(after.starterBagGranted && "runicclasses:barbarian".equals(after.starterBagClass) && after.hasAppliedClass(),
                "death keeps the record and the class, got granted=" + after.starterBagGranted + " " + after.starterBagClass);
        expect(after.grantPrimary == 7 && after.grantSecondary == 7, "death keeps the free-level record, got "
                + after.grantPrimary + "+" + after.grantSecondary);
        TestPlayers.periodicPass(respawned);
        expect(held(respawned).isEmpty(), "no second kit after death: " + held(respawned));

        ServerPlayer returned = respawn(helper, respawned, false);
        TestPlayers.periodicPass(returned);
        expect(RCCapabilities.get(returned).starterBagGranted && held(returned).isEmpty(), "the End's return keeps the record and gives nothing");

        ServerPlayer owed = TestPlayers.fresh(helper, "clone_owed");
        TestPlayers.completeOtherLayers(owed);
        ClassState owedState = RCCapabilities.get(owed);
        owedState.firstClass = "runicclasses:monk";
        owedState.pendingBagClass = "runicclasses:monk";
        owed.setHealth(0.0f);
        TestPlayers.periodicPass(owed);
        expect(!owedState.starterBagGranted && held(owed).isEmpty(), "nothing goes into a dead player's inventory");
        ServerPlayer reborn = respawn(helper, owed, true);
        ClassState rebornState = RCCapabilities.get(reborn);
        expect(rebornState.starterBagGranted && "runicclasses:monk".equals(rebornState.starterBagClass), "the owed kit arrives at the respawn");
        StarterKits.compare("monk", receive(reborn, Map.of(), "monk", failures), failures);
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /**
     * What {@code PlayerList.respawn} does: the old body is removed first (which invalidates its
     * capabilities), then a new entity is built and {@code PlayerEvent.Clone} copies every mod's data
     * across, then the respawn event fires.
     */
    static ServerPlayer respawn(GameTestHelper helper, ServerPlayer old, boolean death) {
        ServerPlayer fresh = TestPlayers.connected(helper, old.getGameProfile());
        fresh.moveTo(old.position());
        old.remove(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(fresh, old, death));
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(fresh, !death));
        return fresh;
    }

    /** A relog writes the player to the world's playerdata and reads them back (the restart path): nothing lost, nothing repeated. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void aRelogThroughPlayerDataKeepsTheKitAndTheRecord(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.online(helper, "relog_p");
        GameProfile profile = player.getGameProfile();
        try {
            List<String> failures = new ArrayList<>();
            Map<String, Integer> before = held(player);
            TestPlayers.completeOtherLayers(player);
            TestPlayers.chooseViaOrigins(player, "ranger");
            TestPlayers.periodicPass(player);
            StarterKits.compare("ranger", receive(player, before, "ranger", failures), failures);
            Map<String, Integer> kept = held(player);
            TestPlayers.logOut(player);
            player = TestPlayers.online(helper, profile, null);
            ClassState state = RCCapabilities.get(player);
            expect(state.starterBagGranted && "runicclasses:ranger".equals(state.starterBagClass) && state.legacyAudited
                    && !state.legacyRecipient && "runicclasses:ranger".equals(state.appliedClass), "the record survives the relog");
            TestPlayers.periodicPass(player);
            expect(held(player).equals(kept), "a relog neither loses nor repeats the kit: " + StarterKits.gained(held(player), kept));
            expect(failures.isEmpty(), String.join("\n", failures));
        } finally {
            TestPlayers.logOut(player);
        }
        helper.succeed();
    }

    /** Two players at once each get their own kit; one player's undeliverable kit touches no one else. */
    @GameTest(template = EMPTY)
    public static void playersKeepSeparateKitState(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        ServerPlayer a = TestPlayers.fresh(helper, "pair_a");
        ServerPlayer b = TestPlayers.fresh(helper, "pair_b");
        TestPlayers.completeOtherLayers(a);
        TestPlayers.completeOtherLayers(b);
        TestPlayers.chooseViaOrigins(a, "rogue");
        TestPlayers.chooseViaOrigins(b, "druid");
        TestPlayers.periodicPass(b);
        TestPlayers.periodicPass(a);
        StarterKits.compare("rogue", receive(a, Map.of(), "rogue", failures), failures);
        StarterKits.compare("druid", receive(b, Map.of(), "druid", failures), failures);

        ServerPlayer stuck = TestPlayers.fresh(helper, "pair_stuck");
        TestPlayers.completeOtherLayers(stuck);
        RCCapabilities.get(stuck).pendingBagClass = "runicclasses:no_such_class";
        RCCapabilities.get(stuck).owedClass = "runicclasses:no_such_class";
        TestPlayers.periodicPass(stuck);
        expect(!RCCapabilities.get(stuck).starterBagGranted && held(stuck).isEmpty(),
                "an owed class without a definition grants nothing");
        ServerPlayer next = TestPlayers.fresh(helper, "pair_next");
        TestPlayers.completeOtherLayers(next);
        TestPlayers.completeOtherLayers(next);
        TestPlayers.chooseViaOrigins(next, "bard");
        TestPlayers.periodicPass(next);
        StarterKits.compare("bard", receive(next, Map.of(), "bard", failures), failures);
        expect(StarterBagService.lastProblem(next.getUUID()) == null, "another player's failure is not this player's");
        TestPlayers.periodicPass(stuck);
        expect(!RCCapabilities.get(stuck).starterBagGranted && held(stuck).isEmpty(),
                "the failed kit remains ungranted while data is unchanged");
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /** An operator reset and a Class Orb re-pick both leave the one-time grant used. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void resetAndTheClassOrbNeverGrantAgain(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = TestPlayers.online(helper, "reset_p");
        try {
            List<String> failures = new ArrayList<>();
            Map<String, Integer> before = held(player);
            TestPlayers.completeOtherLayers(player);
            TestPlayers.chooseViaOrigins(player, "cleric");
            TestPlayers.periodicPass(player);
            StarterKits.compare("cleric", receive(player, before, "cleric", failures), failures);
            Map<String, Integer> kept = held(player);
            StarterKits.Ran reset = StarterKits.run(server, "runicclasses reset reset_p");
            expect(reset.result() == 1 && !RCCapabilities.get(player).hasAppliedClass(), "reset: " + reset);
            TestPlayers.chooseViaOrigins(player, "cleric");
            TestPlayers.periodicPass(player);
            expect(held(player).equals(kept), "the same class after a reset gives nothing");

            player.setGameMode(GameType.SURVIVAL);
            ItemStack hand = player.getMainHandItem().copy();
            ItemStack orb = new ItemStack(RCItems.CLASS_ORB.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, orb);
            orb.use(player.level(), player, InteractionHand.MAIN_HAND);
            expect(player.getMainHandItem().isEmpty(), "the orb is used up");
            player.setItemInHand(InteractionHand.MAIN_HAND, hand);
            TestPlayers.chooseViaOrigins(player, "monk");
            TestPlayers.periodicPass(player);
            expect(held(player).equals(kept), "a Class Orb re-pick gives nothing: " + StarterKits.gained(held(player), kept));
            expect("runicclasses:cleric".equals(RCCapabilities.get(player).starterBagClass), "the record names the first kit");
            expect(failures.isEmpty(), String.join("\n", failures));
        } finally {
            TestPlayers.logOut(player);
        }
        helper.succeed();
    }

    // -------------------------------------------------------------------------- Treasure Bags

    /**
     * Treasure Bags installed but the bag unusable (its type missing, or a type that opens a different
     * table): the class table's items arrive loose, whole, and the reason is reported. Skipped without
     * Treasure Bags, where loose items are the only route and every other test covers it.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void anUnusableBagFallsBackToTheLooseKit(GameTestHelper helper) {
        if (!StarterKits.treasureBags()) {
            helper.succeed();
            return;
        }
        List<String> failures = new ArrayList<>();
        for (String cid : StarterKits.classIds()) {
            ServerPlayer player = member(helper, "nb_" + cid, cid);
            ClassDefinition def = StarterKits.def(cid);
            StarterBagService.Delivery delivery = StarterBagService.deliver(player, withBag(def, def.starterBag().lootTable(), ClassIds.id("no_such_kit")));
            if (delivery.route() != StarterBagService.Route.ITEMS || delivery.problem() == null || !delivery.problem().contains("not loaded")) {
                failures.add(cid + ": a missing bag type must give loose items with a reason, got " + delivery);
            }
            StarterKits.compareSuppliesAndExtrasForPlayer(cid, player, held(player), failures);
            if (!StarterKits.bagRoute(cid)) {
                TreasureBagsBridge.BagCheck live = TreasureBagsBridge.usableBag(def.starterBag().bagType(), def.starterBag().lootTable());
                if (live.reason() == null || !live.reason().contains("not loaded")) failures.add(cid + ": the live type is unusable for another reason: " + live.reason());
            }
        }
        ServerPlayer crossed = member(helper, "nb_crossed", "fighter");
        ClassDefinition fighter = StarterKits.def("fighter");
        StarterBagService.Delivery crossedDelivery = StarterBagService.deliver(crossed,
                withBag(fighter, fighter.starterBag().lootTable(), ClassIds.id("ranger_kit")));
        if (StarterKits.bagRoute("ranger")) {
            expect(crossedDelivery.route() == StarterBagService.Route.ITEMS && crossedDelivery.problem().contains("not the class table"),
                    "a bag type that opens another table is not used: " + crossedDelivery);
            StarterKits.compareSuppliesAndExtrasForPlayer("fighter", crossed, held(crossed), failures);
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    /** A fresh member of {@code cid} whose one-time grant is marked used, so only what the test delivers arrives. */
    static ServerPlayer member(GameTestHelper helper, String name, String cid) {
        ServerPlayer player = TestPlayers.fresh(helper, name);
        TestPlayers.completeOtherLayers(player);
        RCCapabilities.get(player).starterBagGranted = true;
        TestPlayers.choose(player, cid);
        return player;
    }

    static ClassDefinition withBag(ClassDefinition def, net.minecraft.resources.ResourceLocation table, net.minecraft.resources.ResourceLocation type) {
        return new ClassDefinition(def.id(), def.origin(), def.iconItem(), def.color(), def.primary(), def.secondary(), def.startLevel(),
                def.capBonus(), def.perks(), def.powers(), new ClassDefinition.StarterBag(table, type));
    }
}
