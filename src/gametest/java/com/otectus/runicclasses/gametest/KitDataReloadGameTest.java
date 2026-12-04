package com.otectus.runicclasses.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinitionValidator;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.service.StarterBagService;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootDataId;
import net.minecraft.world.level.storage.loot.LootDataManager;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

import static com.otectus.runicclasses.gametest.ClassGrantGameTest.expect;
import static com.otectus.runicclasses.gametest.StarterKits.held;

/**
 * Starter data broken and fixed by a real datapack and {@code /reload} (its own batch: a reload must
 * not overlap other tests). One sequence:
 * <ol>
 * <li>A Ranger member exists. A pack replaces the Ranger bag table with one Minecraft rejects, gives
 *     the Ranger five Perks (class data rejected) and the Wizard a malformed loadout (loadouts
 *     rejected); with Treasure Bags it also empties {@code treasurebags:starting_inventory}.</li>
 * <li>A new player who confirms Ranger is owed the kit: nothing is handed out or recorded, one log
 *     line and one message, and further checks, a re-pick and the operator command change nothing.
 *     Another player still gets the shipped Wizard kit; the member keeps everything.</li>
 * <li>The pack is corrected (and now gives the Ranger 24 spectral arrows instead of 16 arrows) and
 *     reloaded: the owed Ranger kit, with the new arrows, arrives exactly once by the post-reload
 *     check alone, though the player has meanwhile become a Fighter. New Rangers get the new arrows
 *     through the live route, and as loose items when the bag type is unavailable.</li>
 * <li>The pack is removed and reloaded: the shipped Ranger kit is back.</li>
 * </ol>
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class KitDataReloadGameTest {

    private static final String EMPTY = "empty";
    private static final ResourceLocation RANGER_TABLE = ClassIds.id("bags/ranger");
    private static final String BROKEN_TABLE = "{\"type\":\"minecraft:gift\",\"pools\":[{\"rolls\":1,\"entries\":"
            + "[{\"type\":\"minecraft:item\",\"name\":\"runicclasses:no_such_item\"}]}]}";
    private static final String EMPTY_STARTING_INVENTORY = "{\"type\":\"minecraft:gift\",\"pools\":[]}";

    /** State carried between the steps of the sequence. */
    private static final class Run {
        CompletableFuture<Void> reload;
        LootDataManager lootBefore;
        int classRevision;
        int loadoutRevision;
        int failedBefore;
        final List<ServerPlayer> online = new ArrayList<>();
        ServerPlayer member;
        ServerPlayer owed;
        ServerPlayer other;
        Map<String, Integer> memberKit;
        Map<String, Integer> otherKit;
        Map<String, Integer> owedBefore;
    }

    @GameTest(template = EMPTY, batch = "kit_data_reload", timeoutTicks = 6000)
    public static void brokenKitDataIsOwedThenDeliveredExactlyOnceAfterTheFix(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Run run = new Run();
        helper.startSequence()
                .thenExecute(guard(server, run, () -> breakTheData(helper, server, run)))
                .thenWaitUntil(() -> reloaded(run))
                .thenExecute(guard(server, run, () -> checkOwedThenFix(helper, server, run)))
                .thenWaitUntil(() -> reloaded(run))
                .thenIdle(3)
                .thenExecute(guard(server, run, () -> checkDeliveredThenRestore(helper, server, run)))
                .thenWaitUntil(() -> reloaded(run))
                .thenIdle(3)
                .thenExecute(guard(server, run, () -> checkRestored(helper, run)))
                .thenSucceed();
    }

    private static void breakTheData(GameTestHelper helper, MinecraftServer server, Run run) {
        DatapackFixture.remove(server);
        run.member = online(helper, run, "rl_member");
        Map<String, Integer> before = held(run.member);
        TestPlayers.completeOtherLayers(run.member);
        TestPlayers.chooseViaOrigins(run.member, "ranger");
        TestPlayers.periodicPass(run.member);
        List<String> failures = new ArrayList<>();
        StarterKits.compare("ranger", StarterBagGameTest.receive(run.member, before, "ranger", failures), failures);
        expect(failures.isEmpty(), String.join("\n", failures));
        run.memberKit = held(run.member);

        Map<String, String> files = new LinkedHashMap<>();
        files.put("data/runicclasses/loot_tables/bags/ranger.json", BROKEN_TABLE);
        files.put("data/runicclasses/classes/ranger.json", rangerWithFivePerks());
        files.put("data/runicclasses/starter_loadouts/wizard.json", "{\"schema_version\":1,\"class\":\"runicclasses:wizard\",\"slots\":\"broken\"}");
        if (StarterKits.treasureBags()) files.put("data/treasurebags/loot_tables/starting_inventory.json", EMPTY_STARTING_INVENTORY);
        mark(server, run);
        DatapackFixture.write(server, files);
        run.reload = DatapackFixture.reload(server);
    }

    private static void checkOwedThenFix(GameTestHelper helper, MinecraftServer server, Run run) {
        applied(server, run, "the broken pack");
        expect(server.getLootData().getElement(new LootDataId<>(LootDataType.TABLE, RANGER_TABLE)) == null,
                "Minecraft must have rejected the broken Ranger table");
        expect(ClassDataManager.server().revision() == run.classRevision, "a five-Perk Ranger must be rejected; the last set stays live");
        expect(ClassDataManager.lastProblems().stream().anyMatch(p -> p.severity() == ClassDefinitionValidator.Severity.ERROR
                && p.message().contains("runicclasses:ranger") && p.message().contains("exactly 6 perks")), "the rejection names the Ranger: " + ClassDataManager.lastProblems());
        expect(LoadoutManager.snapshot().lastReloadRejected() && LoadoutManager.snapshot().revision() == run.loadoutRevision,
                "a malformed loadout must keep the last valid set live");
        expect(held(run.member).equals(run.memberKit) && RCCapabilities.get(run.member).hasAppliedClass(), "the member keeps everything");

        run.owed = online(helper, run, "rl_owed");
        if (StarterKits.treasureBags()) {
            expect(run.owed.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).contains("silentlib.SpawnItemsGiven"),
                    "Silent Lib's login handler ran");
            expect(!StarterBagService.silentLibFlag(run.owed), "an empty starting_inventory gives nothing, so Silent Lib records nothing");
        }
        Map<String, Integer> before = held(run.owed);
        run.owedBefore = before;
        TestPlayers.completeOtherLayers(run.owed);
        int failed = StarterBagService.failedAttempts();
        TestPlayers.chooseViaOrigins(run.owed, "ranger");
        TestPlayers.periodicPass(run.owed);
        ClassState state = RCCapabilities.get(run.owed);
        expect(!state.starterBagGranted && "runicclasses:ranger".equals(state.pendingBagClass), "the kit is owed, not recorded");
        expect(StarterBagService.failedAttempts() == failed + 1, "exactly one attempt");
        expect(held(run.owed).equals(before), "nothing is handed out: " + StarterKits.gained(held(run.owed), before));
        expect(TestPlayers.chatWith(run.owed, "message.runicclasses.kit.pending") == 1, "the player is told once");
        String problem = StarterBagService.lastProblem(run.owed.getUUID());
        expect(problem != null && problem.contains("runicclasses:bags/ranger"), "the problem names the table: " + problem);

        int sent = TestPlayers.sent(run.owed);
        for (int i = 0; i < 20; i++) TestPlayers.periodicPass(run.owed);
        expect(StarterBagService.failedAttempts() == failed + 1 && TestPlayers.sent(run.owed) == sent
                && TestPlayers.chatWith(run.owed, "message.runicclasses.kit.pending") == 1,
                "while the data is broken a check rolls, logs, messages and syncs nothing");
        TestPlayers.clearClass(run.owed);
        TestPlayers.chooseViaOrigins(run.owed, "fighter");
        TestPlayers.periodicPass(run.owed);
        expect("runicclasses:ranger".equals(state.pendingBagClass) && !state.starterBagGranted && StarterBagService.failedAttempts() == failed + 1,
                "a re-pick keeps the owed class and does not retry unchanged data");

        run.other = online(helper, run, "rl_other");
        Map<String, Integer> otherBefore = held(run.other);
        TestPlayers.completeOtherLayers(run.other);
        TestPlayers.chooseViaOrigins(run.other, "wizard");
        TestPlayers.periodicPass(run.other);
        List<String> failures = new ArrayList<>();
        StarterKits.compare("wizard", StarterBagGameTest.receive(run.other, otherBefore, "wizard", failures), failures);
        expect(failures.isEmpty(), "another player still gets the shipped Wizard kit: " + String.join("\n", failures));
        run.otherKit = held(run.other);

        StarterKits.Ran give = StarterKits.run(server, "runicclasses bag give rl_owed");
        expect(give.result() == 0 && give.keys().contains("commands.runicclasses.bag.nothing") && !state.starterBagGranted,
                "the operator path reports the same problem and records nothing: " + give);
        StarterKits.Ran info = StarterKits.run(server, "runicclasses info rl_owed");
        expect(info.keys().contains("commands.runicclasses.info.bag.owed"), "info shows the owed kit: " + info);

        Map<String, String> files = new LinkedHashMap<>();
        files.put("data/runicclasses/starter_loadouts/ranger.json", rangerWithSpectralArrows());
        if (StarterKits.treasureBags()) files.put("data/treasurebags/loot_tables/starting_inventory.json", EMPTY_STARTING_INVENTORY);
        mark(server, run);
        run.failedBefore = StarterBagService.failedAttempts();
        DatapackFixture.write(server, files);
        run.reload = DatapackFixture.reload(server);
    }

    private static void checkDeliveredThenRestore(GameTestHelper helper, MinecraftServer server, Run run) {
        applied(server, run, "the corrected pack");
        expect(server.getLootData().getElement(new LootDataId<>(LootDataType.TABLE, RANGER_TABLE)) != null, "the shipped Ranger table is back");
        expect(ClassDataManager.server().revision() > run.classRevision, "the corrected class data commits");
        expect(!LoadoutManager.snapshot().lastReloadRejected(), "the corrected loadouts commit");

        // No check was run for this player: the reconcile after the reload delivered the owed kit.
        ClassState state = RCCapabilities.get(run.owed);
        expect(state.starterBagGranted && "runicclasses:ranger".equals(state.starterBagClass) && state.pendingBagClass.isEmpty(),
                "the owed Ranger kit arrives after the fix, got granted=" + state.starterBagGranted + " " + state.starterBagClass
                        + " owed=" + state.pendingBagClass + " problem=" + StarterBagService.lastProblem(run.owed.getUUID()));
        expect("runicclasses:fighter".equals(state.appliedClass), "the player is still a Fighter");
        expect(StarterBagService.failedAttempts() == run.failedBefore, "the delivery after the fix needed no failed attempt");
        long told = TestPlayers.chatWith(run.owed, "message.runicclasses.bag.granted") + TestPlayers.chatWith(run.owed, "message.runicclasses.kit.granted");
        expect(told == 1, "the player is told once, was told " + told + " time(s)");
        Map<String, Integer> want = spectral(StarterKits.kit("ranger"));
        Map<String, Integer> got = openedSince(run.owed, run.owedBefore);
        expect(got.equals(want), "the owed kit uses the corrected data: got " + got + ", expected " + want);
        Map<String, Integer> kept = held(run.owed);
        for (int i = 0; i < 5; i++) TestPlayers.periodicPass(run.owed);
        expect(held(run.owed).equals(kept), "exactly one delivery");
        expect(held(run.member).equals(run.memberKit) && held(run.other).equals(run.otherKit), "the other players received nothing more");

        ServerPlayer fresh = online(helper, run, "rl_new");
        Map<String, Integer> freshBefore = held(fresh);
        TestPlayers.completeOtherLayers(fresh);
        TestPlayers.chooseViaOrigins(fresh, "ranger");
        TestPlayers.periodicPass(fresh);
        Map<String, Integer> freshGot = openedSince(fresh, freshBefore);
        expect(freshGot.equals(want), "a new Ranger gets the datapack's arrows (" + (StarterKits.bagRoute("ranger") ? "bag" : "items") + "): " + freshGot);
        if (StarterKits.treasureBags()) {
            ServerPlayer loose = StarterBagGameTest.member(helper, "rl_loose", "ranger");
            var def = StarterKits.def("ranger");
            StarterBagService.Delivery delivery = StarterBagService.deliver(loose,
                    StarterBagGameTest.withBag(def, def.starterBag().lootTable(), ClassIds.id("no_such_kit")));
            expect(delivery.route() == StarterBagService.Route.ITEMS && held(loose).equals(want),
                    "loose items carry the datapack's arrows too: " + held(loose));
        }
        mark(server, run);
        DatapackFixture.remove(server);
        run.reload = DatapackFixture.reload(server);
    }

    private static void checkRestored(GameTestHelper helper, Run run) {
        MinecraftServer server = helper.getLevel().getServer();
        applied(server, run, "the restore");
        expect(!DatapackFixture.selected(server), "the fixture is gone");
        ServerPlayer after = TestPlayers.fresh(helper, "rl_after");
        TestPlayers.completeOtherLayers(after);
        TestPlayers.chooseViaOrigins(after, "ranger");
        TestPlayers.periodicPass(after);
        List<String> failures = new ArrayList<>();
        StarterKits.compare("ranger", StarterBagGameTest.receive(after, Map.of(), "ranger", failures), failures);
        expect(failures.isEmpty(), "the shipped Ranger kit is back: " + String.join("\n", failures));
        for (ServerPlayer player : run.online) TestPlayers.logOut(player);
        run.online.clear();
    }

    // -------------------------------------------------------------------------------- helpers

    private static ServerPlayer online(GameTestHelper helper, Run run, String name) {
        ServerPlayer player = TestPlayers.online(helper, name);
        run.online.add(player);
        return player;
    }

    private static void mark(MinecraftServer server, Run run) {
        run.lootBefore = server.getLootData();
        run.classRevision = ClassDataManager.server().revision();
        run.loadoutRevision = LoadoutManager.snapshot().revision();
    }

    private static void reloaded(Run run) {
        expect(run.reload != null && run.reload.isDone(), "waiting for the reload");
    }

    private static void applied(MinecraftServer server, Run run, String what) {
        if (run.reload.isCompletedExceptionally()) {
            try {
                run.reload.join();
            } catch (RuntimeException e) {
                throw new GameTestAssertException("the reload of " + what + " failed: " + e);
            }
        }
        expect(server.getLootData() != run.lootBefore, "the reload of " + what + " did not replace the loot data");
    }

    /** What the player gained since {@code before}, once any class bag they hold is opened. */
    private static Map<String, Integer> openedSince(ServerPlayer player, Map<String, Integer> before) {
        StarterKits.openClassBags(player);
        return StarterKits.gained(held(player), before);
    }

    /** The shipped Ranger class with its last Perk removed: six are required, so the whole set is rejected. */
    private static String rangerWithFivePerks() {
        JsonObject json = JsonParser.parseString(ClassDataManager.server().rawJson().get(ClassIds.id("ranger"))).getAsJsonObject();
        JsonArray perks = json.getAsJsonArray("perks");
        perks.remove(perks.size() - 1);
        return json.toString();
    }

    /** The shipped Ranger loadout with 24 spectral arrows in place of its 16 arrows. */
    private static String rangerWithSpectralArrows() {
        JsonObject json = LoadoutManager.bundledJson(ClassIds.id("ranger")).getAsJsonObject().deepCopy();
        boolean changed = false;
        for (JsonElement bundle : json.getAsJsonArray("bundles")) {
            for (JsonElement slot : bundle.getAsJsonObject().getAsJsonArray("slots")) {
                JsonObject s = slot.getAsJsonObject();
                if (!"ammunition".equals(s.get("id").getAsString())) continue;
                s.addProperty("count", 24);
                JsonArray candidates = new JsonArray();
                JsonObject spectral = new JsonObject();
                spectral.addProperty("item", "minecraft:spectral_arrow");
                candidates.add(spectral);
                s.add("candidates", candidates);
                changed = true;
            }
        }
        if (!changed) throw new GameTestAssertException("the shipped Ranger loadout has no ammunition slot");
        return json.toString();
    }

    private static Map<String, Integer> spectral(Map<String, Integer> kit) {
        Map<String, Integer> out = new TreeMap<>(kit);
        out.remove("minecraft:arrow");
        out.put("minecraft:spectral_arrow", 24);
        return out;
    }

    /** Runs a step; on failure, logs the players out and puts the shipped data back before rethrowing. */
    private static Runnable guard(MinecraftServer server, Run run, Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                for (ServerPlayer player : run.online) TestPlayers.logOut(player);
                run.online.clear();
                if (Files.exists(DatapackFixture.dir(server)) || DatapackFixture.selected(server)) {
                    DatapackFixture.remove(server);
                    DatapackFixture.reload(server);
                }
                throw e;
            }
        };
    }
}
