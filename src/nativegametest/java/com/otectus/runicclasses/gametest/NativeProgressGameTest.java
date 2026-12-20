package com.otectus.runicclasses.gametest;

import com.mojang.authlib.GameProfile;
import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.host.Hosts;
import com.otectus.runicclasses.host.NativeProgressionHost;
import com.otectus.runicclasses.host.NativeSelectionHost;
import com.otectus.runicclasses.host.ProgressionHost;
import com.otectus.runicclasses.kit.AllyPolicy;
import com.otectus.runicclasses.kit.PerkAttributes;
import com.otectus.runicclasses.kit.Perks;
import com.otectus.runicclasses.kit.Powers;
import com.otectus.runicclasses.service.ClassHelper;
import com.otectus.runicclasses.service.ClassReconciler;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static com.otectus.runicclasses.gametest.NativeBootstrapGameTest.expect;

/**
 * Host-independent GameTests verifying standalone Forge native class selection, single-track
 * progression, XP discounts, Mark/Seal/Crown ladder, class swap cleanup, cooldown persistence,
 * and AllyPolicy consent rules (zero Origins or Runic Skills imports).
 */
@GameTestHolder(ClassIds.MOD_ID)
@PrefixGameTestTemplate(false)
public class NativeProgressGameTest {

    private static final String EMPTY = "empty";

    static ServerPlayer makePlayer(GameTestHelper helper, String name) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        player.connection = new ServerGamePacketListenerImpl(server, conn, player);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        return player;
    }

    @GameTest(template = EMPTY)
    public static void nativeSelectionAndSingleTrackProgressionWorkEndToEnd(GameTestHelper helper) {
        if (Hosts.selection().isOrigins() || Hosts.progression().isRunicSkills()) {
            // Standalone native mode test only applies when Origins and Runic Skills are absent.
            helper.succeed();
            return;
        }
        expect(Hosts.selection() instanceof NativeSelectionHost, "native selection host active");
        expect(Hosts.progression() instanceof NativeProgressionHost, "native progression host active");

        NativeSelectionHost sel = (NativeSelectionHost) Hosts.selection();
        NativeProgressionHost prog = (NativeProgressionHost) Hosts.progression();

        ServerPlayer player = makePlayer(helper, "native_prog");
        ClassState state = RCCapabilities.get(player);
        expect(state != null, "ClassState attached");
        state.gearStatus = ClassState.GearStatus.SKIPPED;
        state.suppliesStatus = ClassState.SuppliesStatus.SKIPPED;
        state.starterBagGranted = true;

        // 1. Open chooser and confirm with valid nonce; stale nonce must be rejected
        sel.openChooser(player, NativeSelectionHost.Mode.INITIAL, null);
        long nonce = sel.pendingNonce(player.getUUID());
        expect(nonce != 0L, "server issued nonzero selection nonce");
        expect(sel.confirmFromClient(player, ClassIds.id("wizard"), nonce + 1, ClassDataManager.server().revision()) != null,
                "wrong nonce must be rejected");
        // Reopen cleanly because wrong nonce invalidated pending
        sel.openChooser(player, NativeSelectionHost.Mode.INITIAL, null);
        nonce = sel.pendingNonce(player.getUUID());
        expect(sel.confirmFromClient(player, ClassIds.id("wizard"), nonce, ClassDataManager.server().revision()) == null,
                "valid nonce confirms Wizard");
        expect(sel.confirmFromClient(player, ClassIds.id("fighter"), nonce, ClassDataManager.server().revision()) != null,
                "reused nonce must be rejected");
        expect("wizard".equals(ClassHelper.appliedClass(player)), "Wizard applied");

        // 2. Starting state: effective rank 8, 2 starting perks enabled, Mark locked until Lv 13
        ProgressionHost.ProgressView v0 = prog.describe(player, state);
        expect(v0.earnedRank() == 1 && v0.effectiveRank() == 8 && v0.maxRank() == 36,
                "initial native ranks 1/8/36, got " + v0.earnedRank() + "/" + v0.effectiveRank());
        expect(Perks.on(player, "cls_wizard_scholars_eye") && Perks.on(player, "cls_wizard_arcane_focus"),
                "both Wizard starting perks enabled");
        expect(!Perks.on(player, "cls_wizard_spell_economy"), "Lv 16 perk not unlocked yet");
        expect(prog.togglePower(player, "cls_wizard_studied_strike") != null, "Mark locked before Lv 13");

        // 3. Promote to rank 13 (5 promotions x 2 XP levels = 10 levels)
        player.giveExperienceLevels(60);
        for (int i = 0; i < 5; i++) {
            expect(prog.promote(player) == null, "promotion " + (i + 1) + " should succeed");
        }
        ProgressionHost.ProgressView v13 = prog.describe(player, state);
        expect(v13.effectiveRank() == 13, "effective rank 13, got " + v13.effectiveRank());
        expect(prog.togglePower(player, "cls_wizard_studied_strike") == null, "Mark equips at Lv 13");
        expect(Powers.ready(player, "cls_wizard_studied_strike"), "Mark is active");
        expect(prog.togglePower(player, "cls_wizard_recitation") != null, "Seal locked before Lv 21");

        // 4. Start a power cooldown and swap to Barbarian -> earned rank persists, Wizard power unequipped,
        //    Barbarian Thick Hide adds +2 max HP, and swapping back preserves unexpired Wizard cooldown debt!
        long now = helper.getLevel().getGameTime();
        expect(Powers.startCooldown(player, "cls_wizard_studied_strike", now), "start Studied Strike cooldown");
        expect(Hosts.selection().setClass(player, ClassIds.id("barbarian"), true), "swap to Barbarian");
        expect("barbarian".equals(ClassHelper.appliedClass(player)), "Barbarian applied");
        expect(player.getAttributeValue(Attributes.MAX_HEALTH) >= 22.0D, "Barbarian Thick Hide adds +2 max HP");
        expect(prog.describe(player, state).effectiveRank() == 13, "earned native rank persists across class swap");

        // Swap to Classless -> Thick Hide +2 max HP removed cleanly & HP clamped safely
        expect(Hosts.selection().setClass(player, ClassIds.CLASSLESS, true), "swap to Classless");
        expect(Math.abs(player.getAttributeValue(Attributes.MAX_HEALTH) - 20.0D) < 1e-6, "Classless removes Thick Hide HP");
        expect(state.cooldownDeadline("cls_wizard_studied_strike") > now, "live cooldown deadline persisted across swap");

        // Swap back to Wizard -> cannot bypass live cooldown debt
        expect(Hosts.selection().setClass(player, ClassIds.id("wizard"), true), "swap back to Wizard");
        expect(prog.togglePower(player, "cls_wizard_studied_strike") == null, "re-equip Mark");
        expect(!Powers.startCooldown(player, "cls_wizard_studied_strike", now + 1), "cooldown debt blocks immediate re-trigger");

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void allyPolicyRequiresConsentAndRespectsTeams(GameTestHelper helper) {
        ServerPlayer a = makePlayer(helper, "ally_a");
        ServerPlayer b = makePlayer(helper, "ally_b");
        expect(AllyPolicy.isAlly(a, a), "self is always an ally");
        expect(!AllyPolicy.isAlly(a, b), "unteamed strangers are not allies by default");
        AllyPolicy.addPartyConsent(a.getUUID(), b.getUUID());
        expect(AllyPolicy.isAlly(a, b), "mutual explicit party consent makes unteamed players allies");
        AllyPolicy.removePartyConsent(a.getUUID(), b.getUUID());
        expect(!AllyPolicy.isAlly(a, b), "revoking party consent ends ally status");

        var sb = helper.getLevel().getScoreboard();
        PlayerTeam team = sb.addPlayerTeam("rc_test_party");
        try {
            sb.addPlayerToTeam(a.getScoreboardName(), team);
            sb.addPlayerToTeam(b.getScoreboardName(), team);
            expect(AllyPolicy.isAlly(a, b), "same vanilla scoreboard team members are allies");
        } finally {
            AllyPolicy.forget(b.getUUID());
            sb.removePlayerTeam(team);
        }
        helper.succeed();
    }
}
