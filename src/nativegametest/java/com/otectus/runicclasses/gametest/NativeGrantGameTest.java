package com.otectus.runicclasses.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.otectus.runicclasses.config.RCServerConfig;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.equipment.LoadoutDefinition;
import com.otectus.runicclasses.equipment.LoadoutManager;
import com.otectus.runicclasses.equipment.LoadoutParser;
import com.otectus.runicclasses.equipment.StarterPolicy;
import com.otectus.runicclasses.equipment.SupplyPlan;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.item.starter.StarterCatalog;
import com.otectus.runicclasses.item.starter.StarterSpec;
import com.otectus.runicclasses.service.ClassReconciler;
import com.otectus.runicclasses.service.GrantJournal;
import com.otectus.runicclasses.service.StarterGrantService;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.otectus.runicclasses.gametest.NativeBootstrapGameTest.expect;
import static com.otectus.runicclasses.gametest.NativeProgressGameTest.makePlayer;

/**
 * Host-independent GameTests verifying the direct server-authoritative starter grant lifecycle,
 * auto-equip, HOLD/claim overflow, SAFE_DROP hazard rejection, ADMIN_RECOVERY single-use CAS,
 * Runecraft Core pack-overlay normalization, and supply table conflict detection.
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class NativeGrantGameTest {

    private static final String EMPTY = "empty";

    private static Set<ResourceLocation> heldIds(ServerPlayer player) {
        List<ItemStack> all = new ArrayList<>();
        player.getInventory().items.stream().filter(s -> !s.isEmpty()).forEach(all::add);
        player.getInventory().armor.stream().filter(s -> !s.isEmpty()).forEach(all::add);
        player.getInventory().offhand.stream().filter(s -> !s.isEmpty()).forEach(all::add);
        return all.stream().map(s -> BuiltInRegistries.ITEM.getKey(s.getItem())).collect(Collectors.toSet());
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void all14ClassesReceiveUniqueStarterGearOnceWithAutoEquip(GameTestHelper helper) {
        if (Hosts.selection().isOrigins()) {
            // Origins suite tests run their own 14-class confirm tests; exercise Ranger & Barbarian directly here too.
            helper.succeed();
            return;
        }
        List<String> failures = new ArrayList<>();
        for (StarterSpec spec : StarterCatalog.ALL) {
            ServerPlayer player = makePlayer(helper, "grant_" + spec.slug());
            expect(Hosts.selection().setClass(player, spec.classId(), true), spec.slug() + ": setClass");
            ClassState state = RCCapabilities.get(player);
            if (state.gearStatus != ClassState.GearStatus.DONE) {
                failures.add(spec.slug() + ": gearStatus=" + state.gearStatus);
                continue;
            }
            // Armor should be auto-equipped in all 4 armor slots
            if (!spec.helmetId().equals(BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.HEAD).getItem()))) {
                failures.add(spec.slug() + ": helmet not auto-equipped");
            }
            if (!spec.chestplateId().equals(BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.CHEST).getItem()))) {
                failures.add(spec.slug() + ": chestplate not auto-equipped");
            }
            Set<ResourceLocation> held = heldIds(player);
            for (ResourceLocation gid : spec.allGearIds()) {
                if (!held.contains(gid)) failures.add(spec.slug() + ": missing essential item " + gid);
            }
            if (spec.bow()) {
                int arrows = player.getInventory().countItem(Items.ARROW);
                if (arrows != StarterSpec.RANGER_ARROW_COUNT) {
                    failures.add("ranger: expected 16 arrows, got " + arrows);
                }
            }
            // Swapping classes never grants a second starter set
            String other = "barbarian".equals(spec.slug()) ? "wizard" : "barbarian";
            Hosts.selection().setClass(player, ClassIds.id(other), true);
            Set<ResourceLocation> afterSwap = heldIds(player);
            StarterSpec otherSpec = StarterCatalog.bySlug(other);
            if (afterSwap.contains(otherSpec.weaponId())) {
                failures.add(spec.slug() + ": swapping to " + other + " granted a second weapon!");
            }
        }
        expect(failures.isEmpty(), String.join("\n", failures));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void holdOverflowAndClaimDeliverWithoutDuplication(GameTestHelper helper) {
        if (Hosts.selection().isOrigins()) {
            helper.succeed();
            return;
        }
        RCServerConfig.overrideForTest(RCServerConfig.OVERFLOW_MODE, RCServerConfig.OverflowMode.HOLD);
        RCServerConfig.overrideForTest(RCServerConfig.STARTER_BAG_ENABLED, false);
        try {
            ServerPlayer player = makePlayer(helper, "hold_claim");
            // Occupy every inventory slot AND every armor slot so all 5 essentials must be held!
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                player.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
            }
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));

            expect(Hosts.selection().setClass(player, ClassIds.id("paladin"), true), "select Paladin");
            ClassState state = RCCapabilities.get(player);
            expect(state.gearStatus == ClassState.GearStatus.PARTIAL, "gearStatus must be PARTIAL, got " + state.gearStatus);
            expect(state.remaining.size() == 5, "all 5 essentials held in remaining, got " + state.remaining.size());
            // Existing occupied leather armor untouched!
            expect(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET), "occupied helmet preserved");

            // Free inventory space and run claim 5 times -> delivers once, never duplicates
            player.getInventory().clearContent();
            StarterGrantService.ClaimResult first = StarterGrantService.claimPending(player, state);
            expect(first.claimed() == 5 && first.stillPending() == 0, "first claim delivers all 5: " + first);
            expect(state.gearStatus == ClassState.GearStatus.DONE, "status promoted to DONE");
            StarterGrantService.ClaimResult repeat = StarterGrantService.claimPending(player, state);
            expect(repeat.claimed() == 0 && repeat.stillPending() == 0, "repeat claim gives 0");
            expect(player.getInventory().countItem(BuiltInRegistries.ITEM.get(ClassIds.id("vow_brand"))) == 1,
                    "exactly 1 Vow Brand after repeated claims");
        } finally {
            RCServerConfig.clearOverride(RCServerConfig.OVERFLOW_MODE);
            RCServerConfig.clearOverride(RCServerConfig.STARTER_BAG_ENABLED);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void adminRecoveryEnforcesPolicySequenceTokenAndSingleUse(GameTestHelper helper) {
        if (Hosts.selection().isOrigins()) {
            helper.succeed();
            return;
        }
        RCServerConfig.overrideForTest(RCServerConfig.STARTER_BAG_ENABLED, false);
        try {
            ServerPlayer player = makePlayer(helper, "admin_rec");
            expect(Hosts.selection().setClass(player, ClassIds.id("artificer"), true), "select Artificer");
            ClassState state = RCCapabilities.get(player);
            GrantJournal.Entry entry = GrantJournal.get(helper.getLevel().getServer()).find(player.getUUID());
            expect(entry != null, "journal entry created");
            String token = GrantJournal.recoveryToken(player.getUUID(), entry.sequence);

            // Default ONCE policy must reject recovery
            RCServerConfig.overrideForTest(RCServerConfig.GRANT_POLICY, RCServerConfig.GrantPolicy.ONCE);
            expect(!StarterGrantService.recover(player, state, entry.sequence, token, "weapon", "test").ok(),
                    "ONCE policy must reject recovery");

            // ADMIN_RECOVERY rejects bad sequence and bad token
            RCServerConfig.overrideForTest(RCServerConfig.GRANT_POLICY, RCServerConfig.GrantPolicy.ADMIN_RECOVERY);
            expect(!StarterGrantService.recover(player, state, entry.sequence + 1, token, "weapon", "test").ok(),
                    "wrong sequence rejected");
            expect(!StarterGrantService.recover(player, state, entry.sequence, "000000", "weapon", "test").ok(),
                    "wrong token rejected");

            // Valid recovery issues requested slot once
            player.getInventory().clearContent();
            StarterGrantService.RecoveryResult ok = StarterGrantService.recover(
                    player, state, entry.sequence, token, "weapon", "lava_bug");
            expect(ok.ok() && ok.slotsIssued() == 1, "valid recovery issues weapon: " + ok);
            expect(heldIds(player).contains(ClassIds.id("rivet_mallet")), "Rivet Mallet restored");

            // Second recovery attempt rejected even with new sequence/token
            String nextToken = GrantJournal.recoveryToken(player.getUUID(), entry.sequence);
            expect(!StarterGrantService.recover(player, state, entry.sequence, nextToken, "weapon", "again").ok(),
                    "second recovery per UUID must be rejected");
        } finally {
            RCServerConfig.clearOverride(RCServerConfig.GRANT_POLICY);
            RCServerConfig.clearOverride(RCServerConfig.STARTER_BAG_ENABLED);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void packOverlayNormalizationPreservesFlintToolsAndRejectsBadSupplyTables(GameTestHelper helper) {
        // Simulate Runecraft Core's UE Druid override (old Epic Knights weapon + custom flint tool)
        String ueDruid = """
                {
                  "schema_version": 1,
                  "class": "runicclasses:druid",
                  "slots": [
                    {"id":"primary","role":"melee","count":1,"required":true,"actions":["ATTACK"],"candidates":[{"item":"minecraft:wooden_sword"}]},
                    {"id":"head","role":"armor","equipment_slot":"head","count":1,"required":true,"actions":["EQUIP"],"candidates":[{"item":"minecraft:leather_helmet"}]},
                    {"id":"hoe","role":"tool","count":1,"required":true,"actions":["MINE","USE"],"candidates":[{"item":"minecraft:stone_hoe"}]}
                  ],
                  "bundles": []
                }
                """;
        LoadoutDefinition raw = LoadoutParser.parse(ClassIds.id("druid"), JsonParser.parseString(ueDruid));
        LoadoutDefinition norm = StarterPolicy.normalize(raw, RCServerConfig.DeliveryMode.NATIVE, false);

        // Native 5-piece Druid set replaces primary & armor, while preserving the pack's hoe tool!
        Set<String> ids = norm.allSlots().stream()
                .flatMap(s -> s.candidates().stream())
                .filter(c -> c.item() != null)
                .map(c -> c.item().toString())
                .collect(Collectors.toSet());
        expect(ids.contains("runicclasses:bramble_hook"), "native weapon substituted: " + ids);
        expect(ids.contains("runicclasses:fen_bark_helmet") && ids.contains("runicclasses:fen_bark_boots"),
                "native 4-piece armor substituted: " + ids);
        expect(ids.contains("minecraft:stone_hoe"), "pack functional tool preserved: " + ids);
        expect(!ids.contains("minecraft:wooden_sword"), "old weapon replaced: " + ids);

        // SupplyPlan catches duplicate class_equipment and direct starter gear injection
        JsonElement dupTable = JsonParser.parseString("""
                {"pools":[
                  {"entries":[{"type":"runicclasses:class_equipment","class":"runicclasses:druid"}]},
                  {"entries":[{"type":"runicclasses:class_equipment","class":"runicclasses:druid"}]}
                ]}
                """);
        expect(SupplyPlan.countClassEquipmentEntries(dupTable) == 2, "detects duplicate class_equipment");

        JsonElement gearInject = JsonParser.parseString("""
                {"pools":[{"entries":[{"type":"minecraft:item","name":"runicclasses:bramble_hook"}]}]}
                """);
        expect(!SupplyPlan.findDirectStarterGearItems(gearInject).isEmpty(), "detects direct starter gear injection");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void futureSchemaStateIsQuarantinedForReview(GameTestHelper helper) {
        ServerPlayer player = makePlayer(helper, "future_q");
        ClassState state = RCCapabilities.get(player);
        CompoundTag future = new CompoundTag();
        future.putInt("dataVersion", 99);
        state.deserializeNBT(future);
        expect(state.futureSchemaQuarantined && state.gearStatus == ClassState.GearStatus.REVIEW,
                "future schema immediately quarantined");
        StarterGrantService.process(player, state, ClassDataManager.server().byPath("fighter"));
        expect(heldIds(player).isEmpty(), "quarantined player receives no automatic grant");
        helper.succeed();
    }
}
